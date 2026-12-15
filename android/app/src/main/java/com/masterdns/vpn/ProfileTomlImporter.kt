package com.masterdns.vpn

import com.google.gson.Gson
import com.masterdns.vpn.data.local.ProfileEntity
import com.masterdns.vpn.ui.settings.normalizeResolverBalancingStrategy

internal data class ParsedProfileToml(
    val profile: ProfileEntity,
    val domainList: List<String>,
    val importedExtraSettingsCount: Int
)

internal object ProfileTomlImporter {
    private val gson = Gson()

    /**
     * Maximum allowed length per imported TOML value. Tuned to accommodate
     * realistic ENCRYPTION_KEY + DOMAINS lists while bounding the cost of
     * a malicious import.
     */
    internal const val MAX_VALUE_LENGTH = 4096

    internal val ADVANCED_SETTING_KEYS: Set<String> = setOf(
        "LISTEN_IP",
        "SOCKS5_AUTH",
        "SOCKS5_USER",
        "SOCKS5_PASS",
        "LOCAL_DNS_ENABLED",
        "LOCAL_DNS_IP",
        "LOCAL_DNS_PORT",
        "LOCAL_DNS_CACHE_MAX_RECORDS",
        "LOCAL_DNS_CACHE_TTL_SECONDS",
        "LOCAL_DNS_PENDING_TIMEOUT_SECONDS",
        "DNS_RESPONSE_FRAGMENT_TIMEOUT_SECONDS",
        "LOCAL_DNS_CACHE_PERSIST_TO_FILE",
        "LOCAL_DNS_CACHE_FLUSH_INTERVAL_SECONDS",
        "STREAM_RESOLVER_FAILOVER_RESEND_THRESHOLD",
        "STREAM_RESOLVER_FAILOVER_COOLDOWN",
        "RECHECK_INACTIVE_SERVERS_ENABLED",
        "AUTO_SAVE_RANKED_RESOLVERS",
        "AUTO_DISABLE_TIMEOUT_SERVERS",
        "AUTO_DISABLE_TIMEOUT_WINDOW_SECONDS",
        "BASE_ENCODE_DATA",
        "COMPRESSION_MIN_SIZE",
        "AUTO_REMOVE_LOW_MTU_SERVERS",
        "MIN_UPLOAD_MTU",
        "MIN_DOWNLOAD_MTU",
        "MAX_UPLOAD_MTU",
        "MAX_DOWNLOAD_MTU",
        "MTU_TEST_RETRIES",
        "MTU_TEST_TIMEOUT",
        "MTU_TEST_PARALLELISM",
        "SAVE_MTU_SERVERS_TO_FILE",
        "MTU_SERVERS_FILE_NAME",
        "MTU_SERVERS_FILE_FORMAT",
        "MTU_USING_SECTION_SEPARATOR_TEXT",
        "MTU_REMOVED_SERVER_LOG_FORMAT",
        "MTU_ADDED_SERVER_LOG_FORMAT",
        "MTU_REACTIVE_ADDED_SERVER_LOG_FORMAT",
        "MTU_EXPORT_URI",
        "MICRO_BURST_TEST_ENABLED",
        "MICRO_BURST_PACKET_COUNT",
        "MICRO_BURST_PARALLELISM",
        "MAX_ACTIVE_RESOLVERS",
        "MAX_BURST_LOSS_RATIO",
        "MIN_BURST_THROUGHPUT_KBPS",
        "RECHECK_BURST_TEST_ENABLED",
        "RECHECK_BURST_PACKET_COUNT",
        "RUNTIME_STATS_INTERVAL_SECONDS",
        "RX_TX_WORKERS",
        "TUNNEL_PROCESS_WORKERS",
        "TUNNEL_PACKET_TIMEOUT_SECONDS",
        "RX_CHANNEL_SIZE",
        "DISPATCHER_IDLE_POLL_INTERVAL_SECONDS",
        "SOCKS_UDP_ASSOCIATE_READ_TIMEOUT_SECONDS",
        "CLIENT_TERMINAL_STREAM_RETENTION_SECONDS",
        "CLIENT_CANCELLED_SETUP_RETENTION_SECONDS",
        "SESSION_INIT_RETRY_BASE_SECONDS",
        "SESSION_INIT_RETRY_STEP_SECONDS",
        "SESSION_INIT_RETRY_LINEAR_AFTER",
        "SESSION_INIT_RETRY_MAX_SECONDS",
        "SESSION_INIT_BUSY_RETRY_INTERVAL_SECONDS",
        "SESSION_INIT_RACING_COUNT",
        "PING_AGGRESSIVE_INTERVAL_SECONDS",
        "PING_LAZY_INTERVAL_SECONDS",
        "PING_COOLDOWN_INTERVAL_SECONDS",
        "PING_COLD_INTERVAL_SECONDS",
        "PING_WARM_THRESHOLD_SECONDS",
        "PING_COOL_THRESHOLD_SECONDS",
        "PING_COLD_THRESHOLD_SECONDS",
        "MAX_PACKETS_PER_BATCH",
        "ARQ_WINDOW_SIZE",
        "ARQ_INITIAL_RTO_SECONDS",
        "ARQ_MAX_RTO_SECONDS",
        "ARQ_CONTROL_INITIAL_RTO_SECONDS",
        "ARQ_CONTROL_MAX_RTO_SECONDS",
        "ARQ_MAX_CONTROL_RETRIES",
        "ARQ_MAX_DATA_RETRIES",
        "ARQ_DATA_PACKET_TTL_SECONDS",
        "ARQ_CONTROL_PACKET_TTL_SECONDS",
        "ARQ_DATA_NACK_MAX_GAP",
        "ARQ_DATA_NACK_INITIAL_DELAY_SECONDS",
        "ARQ_DATA_NACK_REPEAT_SECONDS",
        "ARQ_INACTIVITY_TIMEOUT_SECONDS",
        "ARQ_TERMINAL_DRAIN_TIMEOUT_SECONDS",
        "ARQ_TERMINAL_ACK_WAIT_TIMEOUT_SECONDS"
    )

    private val TOP_LEVEL_EXTRA_KEYS: Set<String> = setOf(
        "DATA_ENCRYPTION_METHOD",
        "PROTOCOL_TYPE",
        "LISTEN_PORT",
        "RESOLVER_BALANCING_STRATEGY",
        "PACKET_DUPLICATION_COUNT",
        "SETUP_PACKET_DUPLICATION_COUNT",
        "UPLOAD_COMPRESSION_TYPE",
        "DOWNLOAD_COMPRESSION_TYPE",
        "LOG_LEVEL"
    )

    internal val TOML_IMPORT_KEYS: Set<String> =
        setOf("DOMAINS", "ENCRYPTION_KEY") + TOP_LEVEL_EXTRA_KEYS + ADVANCED_SETTING_KEYS

    /**
     * Parse TOML key=value lines into a flat map. Pure function.
     *
     * Behavior:
     *  - Inline comments via `#` outside quoted strings are stripped per line.
     *  - `DOMAINS = [...]` (single-line or multi-line array) parsed as comma-joined string.
     *  - Quoted strings `"..."` or `'...'` have surrounding quotes stripped.
     *  - Values containing control characters (\n, \r, or char code
     *    below 0x20) or exceeding MAX_VALUE_LENGTH are REJECTED —
     *    the entry is skipped (no key stored).
     */
    internal fun parseTomlValues(tomlContent: String): Map<String, String> {
        val values = mutableMapOf<String, String>()
        val lines = tomlContent.lines()
        var index = 0
        while (index < lines.size) {
            val line = stripTomlComment(lines[index]).trim()
            index++
            if (line.isEmpty() || "=" !in line) continue

            val key = line.substringBefore("=").trim()
            if (key.isEmpty()) continue
            var valueRaw = line.substringAfter("=").trim()

            // Support multi-line array values (e.g. DOMAINS = [\n "a.com",\n "b.com"\n]).
            if (valueRaw.startsWith("[") && !valueRaw.endsWith("]")) {
                val buffer = StringBuilder(valueRaw)
                while (index < lines.size && !buffer.toString().trimEnd().endsWith("]")) {
                    val nextLine = stripTomlComment(lines[index]).trim()
                    index++
                    if (nextLine.isNotEmpty()) {
                        buffer.append(' ').append(nextLine)
                    }
                }
                valueRaw = buffer.toString().trim()
            }

            val parsed = when {
                key == "DOMAINS" -> parseDomainsValue(valueRaw).joinToString(", ")
                else -> unquoteTomlString(valueRaw)
            }
            if (parsed.any { it == '\n' || it == '\r' || it.code < 0x20 }) continue
            if (parsed.length > MAX_VALUE_LENGTH) continue
            values[key] = parsed
        }
        return values
    }

    /**
     * Parse a full client TOML config into a [ParsedProfileToml] containing a
     * populated [ProfileEntity], parsed domain list, and the count of imported
     * settings beyond DOMAINS and ENCRYPTION_KEY.
     */
    internal fun parseProfile(
        fileName: String,
        tomlContent: String,
        defaultResolvers: String = ""
    ): ParsedProfileToml? {
        val values = parseTomlValues(tomlContent)
        val rawDomains = values["DOMAINS"]?.takeIf { it.isNotBlank() }
            ?: values["DOMAIN"]?.takeIf { it.isNotBlank() }
            ?: return null
        val parsedKey = values["ENCRYPTION_KEY"]?.takeIf { it.isNotBlank() } ?: return null
        val domainList = rawDomains.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (domainList.isEmpty()) return null

        val advanced = mutableMapOf<String, String>()
        ADVANCED_SETTING_KEYS.forEach { key ->
            values[key]?.let { advanced[key] = it.trim() }
        }

        val defaults = ProfileEntity(name = "", domains = "")
        val topLevelImportedCount = TOP_LEVEL_EXTRA_KEYS.count { values[it]?.isNotBlank() == true }
        val importedExtraCount = topLevelImportedCount + advanced.size

        val importedProfile = ProfileEntity(
            name = fileName,
            domains = gson.toJson(domainList),
            encryptionMethod = values["DATA_ENCRYPTION_METHOD"]?.toIntOrNull()
                ?: defaults.encryptionMethod,
            encryptionKey = parsedKey,
            protocolType = normalizeProtocol(values["PROTOCOL_TYPE"], defaults.protocolType),
            listenPort = values["LISTEN_PORT"]?.toIntOrNull()?.coerceIn(1025, 65535)
                ?: defaults.listenPort,
            resolverBalancingStrategy = normalizeResolverBalancingStrategy(
                values["RESOLVER_BALANCING_STRATEGY"],
                defaults.resolverBalancingStrategy
            ),
            packetDuplicationCount = values["PACKET_DUPLICATION_COUNT"]?.toIntOrNull()
                ?: defaults.packetDuplicationCount,
            setupPacketDuplicationCount = values["SETUP_PACKET_DUPLICATION_COUNT"]?.toIntOrNull()
                ?: defaults.setupPacketDuplicationCount,
            uploadCompression = values["UPLOAD_COMPRESSION_TYPE"]?.toIntOrNull()
                ?: defaults.uploadCompression,
            downloadCompression = values["DOWNLOAD_COMPRESSION_TYPE"]?.toIntOrNull()
                ?: defaults.downloadCompression,
            logLevel = values["LOG_LEVEL"]?.trim().takeUnless { it.isNullOrBlank() }
                ?: defaults.logLevel,
            resolvers = defaultResolvers,
            advancedJson = gson.toJson(advanced)
        )

        return ParsedProfileToml(
            profile = importedProfile,
            domainList = domainList,
            importedExtraSettingsCount = importedExtraCount
        )
    }

    private fun parseDomainsValue(valueRaw: String): List<String> {
        return valueRaw
            .removePrefix("[")
            .removeSuffix("]")
            .split(",")
            .map { unquoteTomlString(it.trim()) }
            .filter { it.isNotBlank() }
    }

    private fun unquoteTomlString(raw: String): String {
        return when {
            raw.length >= 2 && raw.startsWith("\"") && raw.endsWith("\"") ->
                raw.substring(1, raw.length - 1)
            raw.length >= 2 && raw.startsWith("'") && raw.endsWith("'") ->
                raw.substring(1, raw.length - 1)
            else -> raw
        }
    }

    private fun stripTomlComment(line: String): String {
        var inDoubleQuotes = false
        var inSingleQuotes = false
        var escaped = false
        for (i in line.indices) {
            val c = line[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (inDoubleQuotes) {
                if (c == '\\') {
                    escaped = true
                } else if (c == '"') {
                    inDoubleQuotes = false
                }
            } else if (inSingleQuotes) {
                if (c == '\'') {
                    inSingleQuotes = false
                }
            } else {
                when (c) {
                    '"' -> inDoubleQuotes = true
                    '\'' -> inSingleQuotes = true
                    '#' -> return line.substring(0, i)
                }
            }
        }
        return line
    }

    private fun normalizeProtocol(value: String?, fallback: String): String {
        return when (value?.trim()?.uppercase()) {
            "TCP" -> "TCP"
            "SOCKS5" -> "SOCKS5"
            else -> fallback
        }
    }
}
