package com.masterdns.vpn

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.masterdns.vpn.data.local.ProfileEntity
import com.masterdns.vpn.data.repository.ProfileRepository
import com.masterdns.vpn.ui.navigation.AppNavigation
import com.masterdns.vpn.ui.theme.MasterDnsVPNTheme
import com.masterdns.vpn.util.ImportIntentGate
import com.masterdns.vpn.util.ProfileUrlCodec
import com.masterdns.vpn.util.readDisplayName
import com.masterdns.vpn.util.readTextFromUri
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject
    lateinit var profileRepository: ProfileRepository

    @Volatile
    private var lastHandledImportUri: String? = null

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op: user decision */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lastHandledImportUri =
            savedInstanceState?.getString(ImportIntentGate.KEY_LAST_HANDLED_URI)
        handleDeepLinkIntent(intent, isFirstCreation = savedInstanceState == null)
        if (savedInstanceState == null) {
            handleTomlImportIntent(intent, isFirstCreation = true)
            requestNotificationPermissionOnStartup()
        }
        enableEdgeToEdge()
        setContent {
            MasterDnsVPNTheme {
                AppNavigation()
            }
        }
    }

    private fun requestNotificationPermissionOnStartup() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(ImportIntentGate.KEY_LAST_HANDLED_URI, lastHandledImportUri)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent, isFirstCreation = true)
        handleTomlImportIntent(intent,
            isFirstCreation = true)
    }

    private fun handleDeepLinkIntent(intent: Intent?, isFirstCreation: Boolean) {
        val data = intent?.data ?: return
        if (intent.action != Intent.ACTION_VIEW || data.scheme != ProfileUrlCodec.SCHEME_MASTERDNS) return

        val uriToken = data.toString()
        if (!ImportIntentGate.shouldHandle(isFirstCreation, uriToken, lastHandledImportUri)) return

        lastHandledImportUri = uriToken
        intent.action = null
        intent.data = null
        setIntent(intent)

        val draft = runCatching { ProfileUrlCodec.decode(uriToken) }.getOrNull()
        if (draft == null) {
            Toast.makeText(this, getString(R.string.profiles_invalid_link_msg), Toast.LENGTH_LONG).show()
            lastHandledImportUri = null
            return
        }

        lifecycleScope.launch {
            withContext(NonCancellable + Dispatchers.IO) {
                val entity = draft.toProfileEntity()
                val id = profileRepository.insertProfile(entity)
                profileRepository.setSelectedProfile(id)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, getString(R.string.profiles_link_imported_msg), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun handleTomlImportIntent(intent: Intent?,
        isFirstCreation: Boolean) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_VIEW && action != Intent.ACTION_SEND) return

        val uri = when {
            intent.data != null -> intent.data
            intent.clipData != null && intent.clipData!!.itemCount > 0 -> intent.clipData!!.getItemAt(0).uri
            else -> null
        } ?: return

        val uriToken = uri.toString()
        if (!ImportIntentGate.shouldHandle(isFirstCreation, uriToken, lastHandledImportUri)) return
        if (!ImportIntentGate.isTomlLike(intent.type, uri.toString())) return

        lastHandledImportUri = uriToken
        intent.action = null
        intent.data = null
        intent.clipData = null
        intent.type = null
        setIntent(intent)

        runCatching {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        lifecycleScope.launch {
            withContext(NonCancellable) {
            val content = readTextFromUri(uri)
            if (content.isBlank()) {
                Toast.makeText(
                    this@MainActivity,
                    getString(R.string.profiles_invalid_toml_msg),
                    Toast.LENGTH_LONG
                ).show()
                lastHandledImportUri = null
                return@withContext
            }
            val imported = parseImportedProfile(uri, content)
            if (imported == null) {
                Toast.makeText(
                    this@MainActivity,
                    getString(R.string.profiles_invalid_toml_msg),
                    Toast.LENGTH_LONG
                ).show()
                lastHandledImportUri = null
                return@withContext
            }
            val id = profileRepository.insertProfile(imported)
            profileRepository.setSelectedProfile(id)
            Toast.makeText(
                this@MainActivity,
                getString(R.string.profiles_toml_imported_msg),
                Toast.LENGTH_SHORT
            ).show()
            }
        }
    }

    private fun parseImportedProfile(uri: Uri, tomlContent: String): ProfileEntity? {
        val fileName = readDisplayName(uri) ?: "Imported Profile"
        return ProfileTomlImporter.parseProfile(
            fileName = fileName,
            tomlContent = tomlContent,
            defaultResolvers = "8.8.8.8"
        )?.profile
    }
}
