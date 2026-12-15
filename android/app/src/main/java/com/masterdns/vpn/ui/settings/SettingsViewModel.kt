package com.masterdns.vpn.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.masterdns.vpn.ProfileTomlImporter
import com.masterdns.vpn.data.local.ProfileEntity
import com.masterdns.vpn.data.repository.ProfileRepository
import com.masterdns.vpn.util.ConfigGenerator
import com.masterdns.vpn.util.ResolverAnalyzer
import com.masterdns.vpn.util.ResolverImportResult
import com.masterdns.vpn.util.parseAdvancedJson
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val gson = Gson()

    private val profileIdArg: Long? = savedStateHandle.get<String>("profileId")?.toLongOrNull()

    val selectedProfile: StateFlow<ProfileEntity?> = (
        if (profileIdArg != null) profileRepository.getProfileByIdFlow(profileIdArg)
        else profileRepository.getSelectedProfileFlow()
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun saveSettings(profile: ProfileEntity, values: Map<String, String>) {
        viewModelScope.launch {
            profileRepository.updateProfile(buildUpdatedProfile(profile, values))
        }
    }

    fun exportConfigToml(profile: ProfileEntity, values: Map<String, String>): String {
        val updated = buildUpdatedProfile(profile, values)
        return ConfigGenerator.generateConfig(
            profile = updated,
            listenPort = updated.listenPort
        )
    }

    fun importTomlValues(
        tomlContent: String,
        currentValues: Map<String, String>
    ): Map<String, String> {
        val result = currentValues.toMutableMap()
        val parsed = ProfileTomlImporter.parseTomlValues(tomlContent)
        parsed.forEach { (key, value) ->
            if (key in TOML_IMPORT_KEYS) {
                result[key] = value
            }
        }
        return result
    }

    fun importAndSaveToml(
        tomlContent: String,
        currentValues: Map<String, String>,
        onSaved: (Map<String, String>) -> Unit
    ) {
        val updated = importTomlValues(tomlContent, currentValues)
        viewModelScope.launch {
            val target = selectedProfile.value ?: selectedProfile.filterNotNull().first()
            profileRepository.updateProfile(buildUpdatedProfile(target, updated))
            onSaved(updated)
        }
    }

    fun importResolvers(profile: ProfileEntity, result: ResolverImportResult) {
        viewModelScope.launch {
            val updated = profile.copy(resolvers = result.normalizedText.trim())
            profileRepository.updateProfile(ResolverAnalyzer.withImportStats(updated, result.stats))
        }
    }

    private fun normalizeProtocol(value: String?, fallback: String): String {
        val normalized = value?.trim()?.uppercase()
        return when (normalized) {
            "SOCKS5", "TCP" -> normalized
            else -> fallback
        }
    }

    private fun buildUpdatedProfile(profile: ProfileEntity, values: Map<String, String>): ProfileEntity {
        val mergedAdvanced = parseAdvancedJson(profile.advancedJson).toMutableMap()
        values.forEach { (key, value) ->
            if (key in ADVANCED_SETTING_KEYS) {
                mergedAdvanced[key] = value.trim()
            }
        }

        return profile.copy(
            domains = domainsToJson(values["DOMAINS"], profile.domains),
            encryptionMethod = values["DATA_ENCRYPTION_METHOD"]?.toIntOrNull()
                ?: profile.encryptionMethod,
            encryptionKey = values["ENCRYPTION_KEY"] ?: profile.encryptionKey,
            protocolType = normalizeProtocol(values["PROTOCOL_TYPE"], profile.protocolType),
            listenPort = values["LISTEN_PORT"]?.toIntOrNull()
                ?.coerceIn(1025, 65535) ?: profile.listenPort,
            resolverBalancingStrategy = normalizeResolverBalancingStrategy(
                values["RESOLVER_BALANCING_STRATEGY"],
                profile.resolverBalancingStrategy
            ),
            packetDuplicationCount = values["PACKET_DUPLICATION_COUNT"]?.toIntOrNull()
                ?: profile.packetDuplicationCount,
            setupPacketDuplicationCount = values["SETUP_PACKET_DUPLICATION_COUNT"]?.toIntOrNull()
                ?: profile.setupPacketDuplicationCount,
            uploadCompression = values["UPLOAD_COMPRESSION_TYPE"]?.toIntOrNull()
                ?: profile.uploadCompression,
            downloadCompression = values["DOWNLOAD_COMPRESSION_TYPE"]?.toIntOrNull()
                ?: profile.downloadCompression,
            logLevel = values["LOG_LEVEL"]?.trim().takeUnless { it.isNullOrBlank() }
                ?: profile.logLevel,
            advancedJson = gson.toJson(mergedAdvanced)
        )
    }

    private fun domainsToJson(value: String?, fallbackJson: String): String {
        val domains = value
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()

        return if (domains.isEmpty()) fallbackJson else gson.toJson(domains)
    }

    companion object {
        val TOML_IMPORT_KEYS: Set<String> = ProfileTomlImporter.TOML_IMPORT_KEYS
        val ADVANCED_SETTING_KEYS: Set<String> = ProfileTomlImporter.ADVANCED_SETTING_KEYS
    }
}
