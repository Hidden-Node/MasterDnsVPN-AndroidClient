package com.masterdns.vpn.util

import android.content.Context
import android.content.Intent
import android.net.TrafficStats
import androidx.core.content.ContextCompat
import com.masterdns.vpn.R
import com.masterdns.vpn.data.local.ProfileEntity
import com.masterdns.vpn.service.MasterDnsVpnService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.ArrayDeque
import kotlin.jvm.Volatile
import mobile.Mobile

/**
 * Singleton bridge between Kotlin UI and Go core.
 * Manages VPN lifecycle and connection state.
 */
object VpnManager {

    enum class VpnState {
        DISCONNECTED, CONNECTING, CONNECTED, DISCONNECTING, ERROR
    }
    enum class LogSource {
        CORE, ANDROID
    }
    data class LogEntry(
        val seq: Long,
        val line: String,
        val source: LogSource
    )
    data class LogCounters(
        val total: Long = 0,
        val errors: Long = 0,
        val warnings: Long = 0
    )

    private val _state = MutableStateFlow(VpnState.DISCONNECTED)
    val state: StateFlow<VpnState> = _state.asStateFlow()

    private val _logEntries = MutableStateFlow<List<LogEntry>>(emptyList())
    val logEntries: StateFlow<List<LogEntry>> = _logEntries.asStateFlow()
    private val _logCounters = MutableStateFlow(LogCounters())
    val logCounters: StateFlow<LogCounters> = _logCounters.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _connectionWarning = MutableStateFlow<String?>(null)
    val connectionWarning: StateFlow<String?> = _connectionWarning.asStateFlow()

    private val _activeResolvers = MutableStateFlow<List<String>>(emptyList())
    val activeResolvers: StateFlow<List<String>> = _activeResolvers.asStateFlow()

    private val _runtimeSnapshot = MutableStateFlow(RuntimeSnapshot())
    val runtimeSnapshot: StateFlow<RuntimeSnapshot> = _runtimeSnapshot.asStateFlow()

    private val _uploadSpeedBps = MutableStateFlow(0L)
    val uploadSpeedBps: StateFlow<Long> = _uploadSpeedBps.asStateFlow()
    private val _downloadSpeedBps = MutableStateFlow(0L)
    val downloadSpeedBps: StateFlow<Long> = _downloadSpeedBps.asStateFlow()
    private val _uploadTotalBytes = MutableStateFlow(0L)
    val uploadTotalBytes: StateFlow<Long> = _uploadTotalBytes.asStateFlow()
    private val _downloadTotalBytes = MutableStateFlow(0L)
    val downloadTotalBytes: StateFlow<Long> = _downloadTotalBytes.asStateFlow()
    private val _connectedDurationSeconds = MutableStateFlow(0L)
    val connectedDurationSeconds: StateFlow<Long> = _connectedDurationSeconds.asStateFlow()

    data class ScanStatus(
        val scanning: Boolean = false,
        val lastResolver: String = "",
        val lastDecision: String = "",
        val validCount: Int = 0,
        val rejectedCount: Int = 0,
        val scanTotalFromCore: Int = 0,
        val activeResolvers: Int = 0,
        val syncedUploadMtu: Int = 0,
        val syncedDownloadMtu: Int = 0
    )

    private val _scanStatus = MutableStateFlow(ScanStatus())
    val scanStatus: StateFlow<ScanStatus> = _scanStatus.asStateFlow()

    private const val MAX_LOG_LINES = 500
    private const val LOG_EMIT_DELAY_MS = 150L
    private val monitorScope = CoroutineScope(Dispatchers.Default)
    private var trafficMonitorJob: Job? = null
    private var runtimeStatsPollJob: Job? = null
    private var logEmitJob: Job? = null
    private val logBufferLock = Any()
    private val logBuffer = ArrayDeque<LogEntry>(MAX_LOG_LINES)
    private var logBufferVersion = 0L
    @Volatile private var lastEmittedLogVersion = -1L

    private val TIMESTAMP_CANDIDATES = listOf(
        TimestampCandidate(
            Regex("^(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}Z)(.*)$"),
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd HH:mm:ss.SSS"
        ),
        TimestampCandidate(
            Regex("^(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z)(.*)$"),
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd HH:mm:ss"
        ),
        TimestampCandidate(
            Regex("^(\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2})\\s+UTC(.*)$"),
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss"
        ),
        TimestampCandidate(
            Regex("^(\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2})\\s(.*)$"),
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss"
        ),
        TimestampCandidate(
            Regex("^(\\d{4}/\\d{2}/\\d{2} \\d{2}:\\d{2}:\\d{2})(.*)$"),
            "yyyy/MM/dd HH:mm:ss",
            "yyyy/MM/dd HH:mm:ss"
        )
    )

    private data class TimestampCandidate(
        val regex: Regex,
        val inputPattern: String,
        val outputPattern: String
    )

    private val formatterCacheLock = Any()
    private val formatterCache = mutableMapOf<String, ThreadLocal<SimpleDateFormat>>()

    private fun cachedFormatter(pattern: String): SimpleDateFormat {
        val holder: ThreadLocal<SimpleDateFormat> = synchronized(formatterCacheLock) {
            formatterCache.getOrPut(pattern) {
                object : ThreadLocal<SimpleDateFormat>() {
                    override fun initialValue(): SimpleDateFormat {
                        return SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
                    }
                }
            }
        }
        return holder.get()!!
    }

    fun updateState(newState: VpnState) {
        _state.value = newState
        if (newState == VpnState.CONNECTING) {
            _connectedDurationSeconds.value = 0L
            _uploadTotalBytes.value = 0L
            _downloadTotalBytes.value = 0L
            _connectionWarning.value = null
            startRuntimeStatsPolling()
        }
        if (newState == VpnState.CONNECTED || newState == VpnState.DISCONNECTED || newState == VpnState.ERROR) {
            _connectionWarning.value = null
        }
        if (newState == VpnState.CONNECTED) {
            _scanStatus.value = _scanStatus.value.copy(
                lastResolver = "",
                lastDecision = "",
                scanning = false
            )
            startRuntimeStatsPolling()
        }
        if (newState == VpnState.DISCONNECTED || newState == VpnState.ERROR) {
            stopRuntimeStatsPolling()
            _runtimeSnapshot.value = RuntimeSnapshot()
            _activeResolvers.value = emptyList()
        }
    }

    private fun startRuntimeStatsPolling() {
        if (runtimeStatsPollJob?.isActive == true) return
        runtimeStatsPollJob = monitorScope.launch {
            while (isActive) {
                val rawJson = runCatching { Mobile.getRuntimeStatsJSON() }.getOrNull()
                val snapshot = RuntimeStatsParser.parse(rawJson)
                if (snapshot != null && isActive) {
                    applyRuntimeSnapshot(snapshot)
                }
                delay(1000L)
            }
        }
    }

    private fun stopRuntimeStatsPolling() {
        runtimeStatsPollJob?.cancel()
        runtimeStatsPollJob = null
    }

    internal fun applyRuntimeSnapshot(snapshot: RuntimeSnapshot) {
        if (_runtimeSnapshot.value != snapshot) {
            _runtimeSnapshot.value = snapshot
        }
        val activeEndpoints = snapshot.resolvers
            .asSequence()
            .filter { it.status == ResolverStatus.ACTIVE }
            .map { it.resolver }
            .distinct()
            .toList()
        if (_activeResolvers.value != activeEndpoints) {
            _activeResolvers.value = activeEndpoints
        }
        val prevScan = _scanStatus.value
        val nextScan = prevScan.copy(
            activeResolvers = snapshot.activeCount,
            syncedUploadMtu = if (snapshot.syncedUploadMtu > 0) snapshot.syncedUploadMtu else prevScan.syncedUploadMtu,
            syncedDownloadMtu = if (snapshot.syncedDownloadMtu > 0) snapshot.syncedDownloadMtu else prevScan.syncedDownloadMtu,
            scanTotalFromCore = if (snapshot.configuredPaths > 0) snapshot.configuredPaths else prevScan.scanTotalFromCore
        )
        if (nextScan != prevScan) {
            _scanStatus.value = nextScan
        }
    }

    fun setError(message: String) {
        _errorMessage.value = message
        _state.value = VpnState.ERROR
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun appendLog(line: String) {
        appendLogInternal(line, LogSource.ANDROID)
    }

    fun appendCoreLog(line: String) {
        appendLogInternal(line, LogSource.CORE)
    }

    private fun appendLogInternal(line: String, source: LogSource) {
        val normalizedLine = normalizeLogTimestampToLocal(line)
        val isError = normalizedLine.contains("[ERROR]", ignoreCase = true) || normalizedLine.contains(" ERROR ", ignoreCase = true)
        val isWarn = normalizedLine.contains("[WARN]", ignoreCase = true) || normalizedLine.contains(" WARNING ", ignoreCase = true) || normalizedLine.contains(" WARN ", ignoreCase = true)
        _logCounters.value = _logCounters.value.copy(
            total = _logCounters.value.total + 1,
            errors = _logCounters.value.errors + if (isError) 1 else 0,
            warnings = _logCounters.value.warnings + if (isWarn) 1 else 0
        )
        synchronized(logBufferLock) {
            if (logBuffer.size == MAX_LOG_LINES) {
                logBuffer.removeFirst()
            }
            logBufferVersion++
            logBuffer.addLast(LogEntry(logBufferVersion, normalizedLine, source))
        }
        scheduleLogEmission()
        parseScanLine(normalizedLine)
    }

    fun clearLogs() {
        val clearedVersion = synchronized(logBufferLock) {
            logBuffer.clear()
            logBufferVersion++
            logBufferVersion
        }
        logEmitJob?.cancel()
        logEmitJob = null
        _logEntries.value = emptyList()
        lastEmittedLogVersion = clearedVersion
        _logCounters.value = LogCounters()
        _scanStatus.value = ScanStatus()
    }

    private fun scheduleLogEmission() {
        if (logEmitJob?.isActive == true) return
        logEmitJob = monitorScope.launch {
            while (isActive) {
                delay(LOG_EMIT_DELAY_MS)
                val emittedVersion = emitLogs()
                val currentVersion = synchronized(logBufferLock) {
                    logBufferVersion
                }
                if (currentVersion == emittedVersion) break
            }
        }
    }

    private fun emitLogs(): Long {
        val snapshot: List<LogEntry>
        val version: Long
        synchronized(logBufferLock) {
            snapshot = logBuffer.toList()
            version = logBufferVersion
        }
        if (version == lastEmittedLogVersion) return version
        _logEntries.value = snapshot
        lastEmittedLogVersion = version
        return version
    }

    internal fun computeTrafficDelta(current: Long, previous: Long): Long {
        if (current < 0L || previous < 0L) return 0L
        return (current - previous).coerceAtLeast(0L)
    }

    fun startTrafficMonitor(isProxyMode: Boolean = false) {
        trafficMonitorJob?.cancel()
        trafficMonitorJob = monitorScope.launch {
            val uid = android.os.Process.myUid()
            var prevTx: Long
            var prevRx: Long
            if (isProxyMode) {
                prevTx = TrafficStats.getUidTxBytes(uid)
                prevRx = TrafficStats.getUidRxBytes(uid)
            } else {
                val initialBw = Mobile.getGvisorBandwidth()
                prevTx = initialBw.up.coerceAtLeast(0L)
                prevRx = initialBw.down.coerceAtLeast(0L)
            }
            var prevTime = System.currentTimeMillis()
            val startedAt = prevTime
            _uploadTotalBytes.value = 0L
            _downloadTotalBytes.value = 0L
            _connectedDurationSeconds.value = 0L
            while (isActive) {
                delay(1000L)
                val now = System.currentTimeMillis()
                val tx: Long
                val rx: Long
                if (isProxyMode) {
                    tx = TrafficStats.getUidTxBytes(uid)
                    rx = TrafficStats.getUidRxBytes(uid)
                } else {
                    val bw = Mobile.getGvisorBandwidth()
                    tx = bw.up
                    rx = bw.down
                }
                val dt = (now - prevTime).coerceAtLeast(1L)
                val uploadDelta = computeTrafficDelta(current = tx, previous = prevTx)
                val downloadDelta = computeTrafficDelta(current = rx, previous = prevRx)
                val newUploadSpeed = (uploadDelta * 1000L) / dt
                val newDownloadSpeed = (downloadDelta * 1000L) / dt
                val newUploadTotal = _uploadTotalBytes.value + uploadDelta
                val newDownloadTotal = _downloadTotalBytes.value + downloadDelta
                val newDuration = ((now - startedAt) / 1000L).coerceAtLeast(0L)
                if (!isActive) break
                if (newUploadSpeed != _uploadSpeedBps.value) _uploadSpeedBps.value = newUploadSpeed
                if (newDownloadSpeed != _downloadSpeedBps.value) _downloadSpeedBps.value = newDownloadSpeed
                if (newUploadTotal != _uploadTotalBytes.value) _uploadTotalBytes.value = newUploadTotal
                if (newDownloadTotal != _downloadTotalBytes.value) _downloadTotalBytes.value = newDownloadTotal
                if (newDuration != _connectedDurationSeconds.value) _connectedDurationSeconds.value = newDuration
                if (tx >= 0L) prevTx = tx
                if (rx >= 0L) prevRx = rx
                prevTime = now
            }
        }
    }

    fun stopTrafficMonitor() {
        trafficMonitorJob?.cancel()
        trafficMonitorJob = null
        _uploadSpeedBps.value = 0L
        _downloadSpeedBps.value = 0L
    }

    internal fun isPrivateDnsStrictBypass(mode: String?): Boolean = mode == "hostname"

    /**
     * Start the VPN service.
     */
    fun connect(context: Context, profile: ProfileEntity) {
        if (_state.value == VpnState.CONNECTED ||
            _state.value == VpnState.CONNECTING ||
            _state.value == VpnState.DISCONNECTING) return

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            val mode = runCatching {
                android.provider.Settings.Global.getString(context.contentResolver, "private_dns_mode")
            }.getOrNull()
            if (isPrivateDnsStrictBypass(mode)) {
                val msg = context.getString(R.string.vpn_private_dns_warning)
                appendLog(msg)
                setError(msg)
                updateState(VpnState.ERROR)
                return
            }
        }

        updateState(VpnState.CONNECTING)
        clearError()
        _scanStatus.value = ScanStatus(scanning = true)
        _activeResolvers.value = emptyList()
        _runtimeSnapshot.value = RuntimeSnapshot()

        val intent = Intent(context, MasterDnsVpnService::class.java).apply {
            action = MasterDnsVpnService.ACTION_CONNECT
            putExtra(MasterDnsVpnService.EXTRA_PROFILE_ID, profile.id)
        }

        runCatching { ContextCompat.startForegroundService(context, intent) }
            .onFailure {
                val msg = context.getString(R.string.vpn_start_failed, it.message ?: context.getString(R.string.common_unknown_error))
                setError(msg)
                appendLog(msg)
                updateState(VpnState.ERROR)
            }
    }

    /**
     * Stop the VPN service.
     */
    fun disconnect(context: Context) {
        if (_state.value == VpnState.DISCONNECTED || _state.value == VpnState.DISCONNECTING) return

        updateState(VpnState.DISCONNECTING)
        stopTrafficMonitor()

        val intent = Intent(context, MasterDnsVpnService::class.java).apply {
            action = MasterDnsVpnService.ACTION_DISCONNECT
        }
        runCatching { context.startService(intent) }
            .onFailure {
                val msg = context.getString(R.string.vpn_stop_failed, it.message ?: context.getString(R.string.common_unknown_error))
                setError(msg)
                appendLog(msg)
                updateState(VpnState.ERROR)
            }
    }

    private fun parseScanLine(line: String) {
        val prev = ScanStateBundle(
            scanStatus = _scanStatus.value,
            connectionWarning = _connectionWarning.value
        )
        val next = ScanStateReducer.reduce(prev, line)
        if (next.scanStatus != prev.scanStatus) _scanStatus.value = next.scanStatus
        if (next.connectionWarning != prev.connectionWarning) _connectionWarning.value = next.connectionWarning
    }

    private fun normalizeLogTimestampToLocal(line: String): String {
        if (!startsWithTimestamp(line)) return line

        for ((index, candidate) in TIMESTAMP_CANDIDATES.withIndex()) {
            when (index) {
                0, 1 -> if (!line.contains('T')) continue
                2 -> if (!line.contains("UTC")) continue
                3 -> if (!line.contains('-')) continue
                4 -> if (!line.contains('/')) continue
            }
            val match = candidate.regex.find(line) ?: continue
            val utcStamp = match.groupValues[1]
            val suffix = match.groupValues[2]
            val localStamp = convertUtcToLocal(utcStamp, candidate.inputPattern, candidate.outputPattern) ?: continue
            return "$localStamp$suffix"
        }
        return line
    }

    private fun startsWithTimestamp(line: String): Boolean {
        if (line.length < 19) return false
        if (!line[0].isDigit() || !line[1].isDigit() || !line[2].isDigit() || !line[3].isDigit()) return false
        return (line[4] == '-' && line[7] == '-') || (line[4] == '/' && line[7] == '/')
    }

    private fun convertUtcToLocal(
        utcValue: String,
        inputPattern: String,
        outputPattern: String
    ): String? {
        return try {
            val input = cachedFormatter(inputPattern).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val parsed: Date = input.parse(utcValue) ?: return null
            val output = cachedFormatter(outputPattern).apply {
                timeZone = TimeZone.getDefault()
            }
            output.format(parsed)
        } catch (_: Exception) {
            null
        }
    }
}
