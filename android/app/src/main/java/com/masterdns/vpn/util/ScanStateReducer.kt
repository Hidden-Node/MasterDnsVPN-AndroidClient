package com.masterdns.vpn.util

/**
 * Pure reducer that maps a (prev scan-state bundle, core log line) pair to a
 * new scan-state bundle for log-only signals (per-probe progress, fallback
 * synced MTU, and session-init retry backoff warnings).
 *
 * Authoritative active/standby resolver lists, counts, MTU, and discovery
 * coverage are polled directly from the Go bridge via Mobile.getRuntimeStatsJSON().
 */
internal data class ScanStateBundle(
    val scanStatus: VpnManager.ScanStatus = VpnManager.ScanStatus(),
    val connectionWarning: String? = null
)

internal object ScanStateReducer {

    private val INDEXED_PROGRESS_REGEX = Regex(
        "(?:scan|scanning|resolver|resolvers|mtu|accepted|rejected).{0,40}?(\\d+)\\s*/\\s*(\\d+)",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val SCAN_TOTALS_REGEX = Regex(
        "via\\s+([^\\s|]+)\\s*\\|.*totals:\\s*valid=(\\d+),\\s*rejected=(\\d+)",
        RegexOption.IGNORE_CASE
    )
    private val SYNCED_MTU_REGEX = Regex(
        "Selected Synced Upload MTU:\\s*(\\d+)\\s*\\|\\s*Selected Synced Download MTU:\\s*(\\d+)",
        RegexOption.IGNORE_CASE
    )
    private val SESSION_INIT_BACKOFF_REGEX = Regex(
        "Session init retry backoff:\\s*(.*)",
        RegexOption.IGNORE_CASE
    )

    private val SCAN_PREFILTER_NEEDLES = listOf(
        "accepted", "rejected", "totals:", "scan", "synced", "mtu",
        "testing mtu sizes", "mtu testing completed",
        "session initialized successfully", "backoff", "/"
    )

    internal fun reduce(prev: ScanStateBundle, line: String): ScanStateBundle {
        if (SCAN_PREFILTER_NEEDLES.none { line.contains(it, ignoreCase = true) }) return prev
        var scanStatus = prev.scanStatus
        var connectionWarning = prev.connectionWarning

        INDEXED_PROGRESS_REGEX.find(line)?.let { match ->
            val total = match.groupValues[2].toIntOrNull()
            if (total != null && total > 0) {
                scanStatus = scanStatus.copy(scanTotalFromCore = total)
            }
        }

        val scanMatch = SCAN_TOTALS_REGEX.find(line)
        val syncedMtuMatch = SYNCED_MTU_REGEX.find(line)
        val testingMtu = line.contains("Testing MTU sizes", ignoreCase = true)

        when {
            scanMatch != null -> {
                val resolver = scanMatch.groupValues[1]
                val valid = scanMatch.groupValues[2].toIntOrNull() ?: scanStatus.validCount
                val rejected = scanMatch.groupValues[3].toIntOrNull() ?: scanStatus.rejectedCount
                val decision = when {
                    line.contains("Accepted", ignoreCase = true) -> "Accepted"
                    line.contains("Rejected", ignoreCase = true) -> "Rejected"
                    else -> ""
                }
                scanStatus = scanStatus.copy(
                    scanning = true,
                    lastResolver = resolver,
                    lastDecision = decision,
                    validCount = valid,
                    rejectedCount = rejected
                )
            }
            syncedMtuMatch != null -> scanStatus = scanStatus.copy(
                syncedUploadMtu = syncedMtuMatch.groupValues[1].toIntOrNull() ?: 0,
                syncedDownloadMtu = syncedMtuMatch.groupValues[2].toIntOrNull() ?: 0
            )
            testingMtu -> scanStatus = scanStatus.copy(scanning = true)
        }

        if (scanMatch != null || syncedMtuMatch != null || testingMtu) {
            return ScanStateBundle(scanStatus, connectionWarning)
        }

        if (line.contains("MTU Testing Completed", ignoreCase = true) ||
            line.contains("Session Initialized Successfully", ignoreCase = true)
        ) {
            scanStatus = scanStatus.copy(scanning = false)
        }

        SESSION_INIT_BACKOFF_REGEX.find(line)?.let { match ->
            val backoff = match.groupValues[1].trim()
            connectionWarning = "Session init retry backoff: $backoff"
        }

        return ScanStateBundle(scanStatus, connectionWarning)
    }
}
