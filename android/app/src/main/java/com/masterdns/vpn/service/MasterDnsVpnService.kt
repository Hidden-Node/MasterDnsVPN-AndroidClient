package com.masterdns.vpn.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.VpnService
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.gson.Gson
import com.masterdns.vpn.App
import com.masterdns.vpn.MainActivity
import com.masterdns.vpn.R
import com.masterdns.vpn.data.repository.ProfileRepository
import com.masterdns.vpn.util.ConfigGenerator
import com.masterdns.vpn.util.GlobalSettingsStore
import com.masterdns.vpn.util.TrafficFormatters
import com.masterdns.vpn.util.VpnManager
import com.masterdns.vpn.util.parseAdvancedJson
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import javax.inject.Inject
import kotlin.coroutines.coroutineContext

@AndroidEntryPoint
class MasterDnsVpnService : VpnService() {

    companion object {
        const val ACTION_CONNECT = "com.masterdns.vpn.CONNECT"
        const val ACTION_DISCONNECT = "com.masterdns.vpn.DISCONNECT"
        const val EXTRA_PROFILE_ID = "profile_id"
        private const val TAG = "MasterDnsVPN"
        private const val NOTIFICATION_ID = 1
        private const val DEFAULT_SOCKS_PORT = 18000
        private const val SOCKS_STARTUP_TIMEOUT_MS = 30 * 60 * 1000L
        private const val SOCKS_POLL_INTERVAL_MS = 500L
        private const val WAKE_LOCK_TIMEOUT_MS = SOCKS_STARTUP_TIMEOUT_MS + 5 * 60 * 1000L

        // Base companions many apps need for network functionality.
        private val BASE_COMPANION_PACKAGES = setOf(
            "com.google.android.webview",
            "com.android.webview",
            "com.google.android.gms",
            "com.google.android.gsf",
            "com.google.android.captiveportallogin"
        )

        // Browser-specific companions.
        private val BROWSER_COMPANION_PACKAGES = setOf(
            "com.android.chrome" // system Chrome on some OEMs
        )

        /**
         * Core SOCKS5 creds for the sharing tunnel, mirroring ConfigGenerator.cfg()
         * (ConfigGenerator.kt:28-31): missing/blank (after trim) falls back to
         * "master_dns_vpn" for both USER and PASS (ConfigGenerator.kt:53-54).
         * Returns (null, null) unless SOCKS5_AUTH equals "true" (ignoreCase).
         */
        internal fun coreTunnelCreds(advanced: Map<String, String>): Pair<String?, String?> {
            if (!advanced["SOCKS5_AUTH"].equals("true", ignoreCase = true)) return null to null
            val user = advanced["SOCKS5_USER"]?.trim().takeIf { !it.isNullOrEmpty() } ?: "master_dns_vpn"
            val pass = advanced["SOCKS5_PASS"]?.trim().takeIf { !it.isNullOrEmpty() } ?: "master_dns_vpn"
            return user to pass
        }
    }

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var connectJob: Job? = null
    private var stopJob: Job? = null
    private var vpnInterface: ParcelFileDescriptor? = null
    private var goClientJob: Job? = null
    private var sharingHttpJob: Job? = null
    private var sharingSocksJob: Job? = null
    private var sharingSocksServer: java.net.ServerSocket? = null
    private var sharingHttpServer: java.net.ServerSocket? = null
    private val sharingConnections = java.util.Collections.synchronizedSet(mutableSetOf<java.net.Socket>())
    private val sharingStartStopMutex = kotlinx.coroutines.sync.Mutex()
    private val sharingGeneration = java.util.concurrent.atomic.AtomicInteger(0)
    private var logTailJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var mtuExportTargetUri: String? = null
    private var mtuConfigDir: File? = null
    @Volatile
    private var isStopping = false

    // Incremented by every connect; lets a finishing stopVpn detect that a
    // newer session started during its teardown window.
    private val sessionGeneration = java.util.concurrent.atomic.AtomicInteger(0)
    @Volatile
    private var socksAuthWarningShown = false
    @Volatile
    private var sessionBusyWarningShown = false
    @Volatile
    private var activeLocalSocksPort: Int = DEFAULT_SOCKS_PORT
    private var notificationJob: Job? = null
    @Volatile
    private var activeProfileName: String = ""
    @Volatile
    private var activeStatusText: String = ""
    @Volatile
    private var notificationSpeedEnabled: Boolean = true
    @Volatile
    private var screenStateReceiver: BroadcastReceiver? = null

    private val contentPendingIntent by lazy {
        PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private val disconnectPendingIntent by lazy {
        PendingIntent.getService(
            this,
            1,
            Intent(this, MasterDnsVpnService::class.java).apply {
                action = ACTION_DISCONNECT
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    @Inject
    lateinit var profileRepository: ProfileRepository

    /**
     * Close any ParcelFileDescriptor left from a previous session before we
     * attempt establish() again. The fd must be closed AFTER the Go core
     * stops (see MasterDnsVpnService.kt:457's comment) to avoid EBADF in
     * the gVisor bridge goroutines that are mid-read on the fd.
     *
     * Plan 013: called at the top of startVpn() so connect-after-disconnect
     * racy reconnects don't leak an fd when ensureGoCoreStopped() reports
     * "Go core may still be running" and we proceed anyway.
     */
    private fun closeStaleVpnInterface() {
        val stale = vpnInterface ?: return
        VpnManager.appendLog("Closing stale TUN interface from previous session (fd=${stale.fd})")
        vpnInterface = null
        runCatching { stale.close() }
    }

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "VPN Service created")
    }

    private var networkCallback: android.net.ConnectivityManager.NetworkCallback? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CONNECT -> {
                startForeground(NOTIFICATION_ID, buildConnectingNotification())
                val profileId = intent.getLongExtra(EXTRA_PROFILE_ID, -1)
                if (profileId > 0) {
                    startVpn(profileId)
                } else {
                    val msg = "Invalid profile id: $profileId"
                    VpnManager.appendLog(msg)
                    VpnManager.setError(msg)
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                            stopForeground(STOP_FOREGROUND_REMOVE)
                        } else {
                            @Suppress("DEPRECATION")
                            stopForeground(true)
                        }
                    }
                    runCatching { stopSelf() }
                }
            }
            ACTION_DISCONNECT -> {
                stopNotificationUpdates()
                VpnManager.updateState(VpnManager.VpnState.DISCONNECTING)
                VpnManager.stopTrafficMonitor()
                stopVpn()
            }
        }
        return START_STICKY
    }

    private data class ConnectInputs(
        val profile: com.masterdns.vpn.data.local.ProfileEntity,
        val socksPort: Int,
        val globalSettings: com.masterdns.vpn.util.GlobalSettings,
        val proxyMode: Boolean
    )

    private data class ConfigPaths(
        val configFile: java.io.File,
        val resolversFile: java.io.File,
        val logFile: java.io.File
    )

    private fun startVpn(profileId: Long) {
        sessionGeneration.incrementAndGet()
        connectJob?.cancel()
        stopNotificationUpdates()
        connectJob = serviceScope.launch {
            try {
                VpnManager.updateState(VpnManager.VpnState.CONNECTING)
                VpnManager.clearError()
                socksAuthWarningShown = false
                sessionBusyWarningShown = false

                acquireWakeLock()

                val inputs = loadProfileAndSettings(profileId)
                VpnManager.appendLog("Loading profile: ${inputs.profile.name}")
                ensureGoCoreStopped()
                closeStaleVpnInterface()
                ensureSocksPortAvailable(inputs.socksPort)

                val configPaths = prepareConfigFiles(inputs)
                VpnManager.appendLog("Config written to: ${configPaths.configFile.absolutePath}")
                VpnManager.appendLog("Starting Go core...")

                launchGoCoreAndWait(configPaths)

                if (inputs.globalSettings.internetSharingEnabled) {
                    // The Go core demands SOCKS5 user/pass auth on its local
                    // listener when the profile sets SOCKS5_AUTH=true: thread
                    // those creds to the sharing tunnel or it can't dial out.
                    val coreAdvanced = parseAdvancedJson(inputs.profile.advancedJson)
                    val (coreSocksUser, coreSocksPass) = coreTunnelCreds(coreAdvanced)
                    startInternetSharing(
                        inputs.globalSettings.internetSharingSocksPort,
                        inputs.globalSettings.internetSharingHttpPort,
                        inputs.socksPort,
                        inputs.globalSettings.internetSharingUser,
                        inputs.globalSettings.internetSharingPass,
                        coreSocksUser,
                        coreSocksPass
                    )
                }

                if (inputs.proxyMode) {
                    VpnManager.appendLog("Proxy mode active: skipping Android VpnService TUN setup")
                    VpnManager.updateState(VpnManager.VpnState.CONNECTED)
                    releaseWakeLock()
                    VpnManager.startTrafficMonitor(isProxyMode = true)
                    showConnectedNotification(
                        profileName = inputs.profile.name,
                        statusText = getString(R.string.notification_proxy_active, inputs.socksPort),
                        speedEnabled = inputs.globalSettings.notificationSpeedEnabled
                    )
                    return@launch
                }

                establishVpnInterface(inputs, configPaths)
                registerNetworkCallback()

                VpnManager.updateState(VpnManager.VpnState.CONNECTED)
                releaseWakeLock()
                VpnManager.startTrafficMonitor(isProxyMode = false)
                VpnManager.appendLog("VPN connected successfully!")

                showConnectedNotification(
                    profileName = inputs.profile.name,
                    statusText = getString(R.string.notification_connected),
                    speedEnabled = inputs.globalSettings.notificationSpeedEnabled
                )
            } catch (e: CancellationException) {
                VpnManager.appendLog("Connection canceled")
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start VPN", e)
                VpnManager.appendLog("Error: ${e.message}")
                VpnManager.setError(e.message ?: getString(R.string.common_unknown_error))
                stopVpn()
            }
        }
    }

    private suspend fun loadProfileAndSettings(profileId: Long): ConnectInputs {
        val profile = profileRepository.getProfileById(profileId)
            ?: throw IllegalStateException("Profile not found")
        val socksPort = profile.listenPort.takeIf { it in 1..65535 } ?: DEFAULT_SOCKS_PORT
        activeLocalSocksPort = socksPort
        val globalSettings = GlobalSettingsStore.load(this)
        val proxyMode = globalSettings.connectionMode.equals("PROXY", ignoreCase = true)
        return ConnectInputs(profile, socksPort, globalSettings, proxyMode)
    }

    private suspend fun prepareConfigFiles(inputs: ConnectInputs): ConfigPaths {
        val configDir = File(File(filesDir, "config"), "profile_${inputs.profile.id}")
        configDir.mkdirs()

        val configFile = File(configDir, "client_config.toml")
        val resolversFile = File(configDir, "client_resolvers.txt")
        mtuExportTargetUri = null
        mtuConfigDir = null
        val advanced = parseAdvancedJson(inputs.profile.advancedJson)
        val saveMtuToFile = advanced["SAVE_MTU_SERVERS_TO_FILE"].equals("true", ignoreCase = true)
        var runtimeProfile = inputs.profile
        if (saveMtuToFile) {
            val configuredPath = advanced["MTU_SERVERS_FILE_NAME"]
                ?.trim()
                ?.ifBlank { "masterdnsvpn_success_test_{time}.log" }
                ?: "masterdnsvpn_success_test_{time}.log"
            val exportUri = advanced["MTU_EXPORT_URI"]?.trim().orEmpty()
            if (exportUri.isNotBlank()) {
                val advancedMutable = advanced.toMutableMap()
                configDir.mkdirs()
                val targetPath = "masterdnsvpn_success_test_{time}.log"
                advancedMutable["MTU_SERVERS_FILE_NAME"] = targetPath
                runtimeProfile = inputs.profile.copy(advancedJson = Gson().toJson(advancedMutable))
                mtuExportTargetUri = exportUri
                mtuConfigDir = configDir
                VpnManager.appendLog("MTU results will be saved to config directory")
                VpnManager.appendLog("MTU export destination selected via file manager")
            } else {
                VpnManager.appendLog("MTU results target: $configuredPath")
            }
        }

        val advancedForDns = parseAdvancedJson(runtimeProfile.advancedJson)
        val localDnsEnabled = advancedForDns["LOCAL_DNS_ENABLED"].equals("true", ignoreCase = true)
        val localDnsPort = advancedForDns["LOCAL_DNS_PORT"]?.toIntOrNull() ?: 53
        val safeDnsPort: Int? = if (!inputs.proxyMode && localDnsEnabled && localDnsPort <= 1024) {
            VpnManager.appendLog(
                "WARNING: LOCAL_DNS_PORT=$localDnsPort requires root on Android. " +
                    "Automatically using port 5353 instead."
            )
            5353
        } else null
        val effectiveLocalDnsPort = safeDnsPort ?: localDnsPort
        if (!inputs.proxyMode && localDnsEnabled) {
            ensureLocalDnsPortAvailable(effectiveLocalDnsPort)
        }

        val protocolOverride = "SOCKS5"
        val listenIpOverride: String? = null
        configFile.writeText(
            ConfigGenerator.generateConfig(
                profile = runtimeProfile,
                listenPort = inputs.socksPort,
                listenIpOverride = listenIpOverride,
                protocolOverride = protocolOverride,
                localDnsEnabledOverride = if (inputs.proxyMode) false else null,
                localDnsPortOverride = if (inputs.proxyMode) null else safeDnsPort
            )
        )
        val resolversWritten = ConfigGenerator.syncResolversFile(configDir, runtimeProfile)
        if (!resolversWritten) {
            VpnManager.appendLog("Preserving existing client_resolvers.txt for FastStart (profile ${runtimeProfile.id})")
        }

        val logFile = File(cacheDir, "vpn.log")
        if (!logFile.exists()) {
            logFile.createNewFile()
        } else {
            logFile.writeText("")
        }

        logTailJob?.cancel()
        logTailJob = serviceScope.launch(Dispatchers.IO) {
            tailLogFile(logFile)
        }

        return ConfigPaths(configFile, resolversFile, logFile)
    }

    private suspend fun launchGoCoreAndWait(configPaths: ConfigPaths) {
        goClientJob = serviceScope.launch(Dispatchers.IO) {
            try {
                mobile.Mobile.startClient(
                    configPaths.configFile.absolutePath,
                    configPaths.logFile.absolutePath
                )
            } catch (_: CancellationException) {
                VpnManager.appendLog("Go core stopped (coroutine cancelled)")
            } catch (e: Exception) {
                val msg = e.message ?: ""
                if (!msg.contains("context canceled", ignoreCase = true)) {
                    Log.e(TAG, "Go core error", e)
                    VpnManager.appendLog("Go core error: $msg")
                    runCatching {
                        VpnManager.setError(getString(R.string.vpn_go_core_error, msg))
                    }
                }
            }
        }

        waitForSocksProxyReady(
            host = "127.0.0.1",
            port = activeLocalSocksPort,
            timeoutMs = SOCKS_STARTUP_TIMEOUT_MS
        )
        VpnManager.appendLog("SOCKS5 proxy is ready on 127.0.0.1:$activeLocalSocksPort")
    }

    /**
     * Per session the gVisor TUN engine starts. Teardown is Go-side by
     * StopClient() — so Kotlin never stops the engine directly.
     */
    private fun establishVpnInterface(inputs: ConnectInputs, configPaths: ConfigPaths) {
        val vpnDnsServers = listOf("172.19.0.2")
        VpnManager.appendLog("Using TUN bridge DNS: 172.19.0.2")

        val builder = Builder()
            .setSession(getString(R.string.app_name))
            .setMtu(1400)
            .addAddress("172.19.0.1", 30)
            .addRoute("0.0.0.0", 0)
            .setBlocking(true)

        // Dual-stack TUN so IPv6 does not bypass the VPN and leak DNS to the
        // carrier (carrier IPv6 DNS returns poisoned 10.10.34.x answers).
        // Best-effort: some OEM ROMs throw on addAddress/addRoute for v6.
        // Log per-outcome (review finding): a single unconditional "ready"
        // line would lie on ROMs where both calls threw, so each outcome logs
        // for itself and no combined success line exists.
        runCatching { builder.addAddress("fd00::1", 128) }
            .onSuccess { VpnManager.appendLog("IPv6 TUN address added (fd00::1/128)") }
            .onFailure { VpnManager.appendLog("IPv6 TUN address skipped: ${it.message}") }
        runCatching { builder.addRoute("::", 0) }
            .onSuccess { VpnManager.appendLog("IPv6 default route added (::/0)") }
            .onFailure { VpnManager.appendLog("IPv6 route skipped: ${it.message}") }

        vpnDnsServers.forEach { builder.addDnsServer(it) }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val splitEnabled = inputs.globalSettings.splitTunnelingEnabled &&
                inputs.globalSettings.splitPackagesCsv.isNotBlank()
            if (splitEnabled) {
                val userSelected = inputs.globalSettings.splitPackagesCsv
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()

                if (inputs.globalSettings.splitTunnelMode == com.masterdns.vpn.util.SplitTunnelMode.INCLUDE) {
                    val pm = packageManager
                    val appCompanions = mutableSetOf<String>()

                    (BASE_COMPANION_PACKAGES + BROWSER_COMPANION_PACKAGES).forEach { pkg ->
                        if (runCatching { pm.getApplicationInfo(pkg, 0) }.isSuccess) {
                            appCompanions.add(pkg)
                        }
                    }

                    val finalAllowed = userSelected + appCompanions

                    VpnManager.appendLog(
                        "Split tunnel (Include): ${userSelected.size} apps, " +
                        "${appCompanions.size} companions"
                    )

                    finalAllowed.forEach { pkg ->
                        try {
                            builder.addAllowedApplication(pkg)
                        } catch (e: Exception) {
                            VpnManager.appendLog("Split tunnel skip '$pkg': ${e.message}")
                        }
                    }
                } else {
                    VpnManager.appendLog("Split tunnel (Exclude): Bypassing ${userSelected.size} apps")
                    try { builder.addDisallowedApplication(packageName) } catch (e: Exception) {}
                    userSelected.forEach { pkg ->
                        try {
                            builder.addDisallowedApplication(pkg)
                        } catch (e: Exception) {
                            VpnManager.appendLog("Split tunnel skip '$pkg': ${e.message}")
                        }
                    }
                }
            } else {
                builder.addDisallowedApplication(packageName)
            }
        }

        vpnInterface = builder.establish()
            ?: throw IllegalStateException("VPN interface could not be established. Check VPN permission.")

        VpnManager.appendLog("TUN interface established (fd=${vpnInterface!!.fd})")

        VpnManager.appendLog("Starting gVisor TUN bridge...")
        runCatching {
            val (socksUser, socksPass) = coreTunnelCreds(parseAdvancedJson(inputs.profile.advancedJson))
            mobile.Mobile.startTunGvisor(
                vpnInterface!!.fd.toLong(),
                1400L,
                "127.0.0.1:${inputs.socksPort}",
                socksUser ?: "",
                socksPass ?: "",
                configPaths.logFile.absolutePath
            )
        }.onSuccess {
            VpnManager.appendLog("gVisor TUN bridge started")
        }.onFailure { e ->
            VpnManager.appendLog("gVisor TUN bridge failed: ${e.message}")
            throw IllegalStateException("gVisor TUN bridge start failed: ${e.message}", e)
        }
    }

    private fun registerNetworkCallback() {
        val cm = getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        networkCallback?.let { cm.unregisterNetworkCallback(it) }
        networkCallback = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) {
                val caps = cm.getNetworkCapabilities(network)
                if (caps == null || caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN)) return
                if (isStopping) return

                VpnManager.appendLog("Underlying network changed, updating VPN underlying network...")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                    setUnderlyingNetworks(arrayOf(network))
                }
            }

            override fun onLost(network: android.net.Network) {
                if (isStopping) return
                VpnManager.appendLog("Underlying network lost, resetting VPN underlying network...")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                    setUnderlyingNetworks(null)
                }
            }
        }
        try {
            val request = android.net.NetworkRequest.Builder()
                .addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, networkCallback!!)
        } catch (e: Exception) {
            VpnManager.appendLog("Failed to register network callback: ${e.message}")
        }
    }

    private fun stopVpn() {
        val genAtStop = sessionGeneration.get()
        if (isStopping) return
        isStopping = true
        stopNotificationUpdates()

        // plan 014: retain the cleanup Job in stopJob so a process pause/resume
        // can't GC it mid-teardown; onDestroy() joins it before cancelling scope.
        if (stopJob?.isActive == true) return
        stopJob = serviceScope.launch {
            try {
                connectJob?.cancel()
                VpnManager.appendLog("VPN stop requested")

                // Stop everything in Go layer via a single stopClient() call.
                // StopTunGvisor is idempotent (no-op before start / on repeat),
                // so this is safe.
                val stopCompleted = withTimeoutOrNull(5000L) {
                    withContext(Dispatchers.IO) {
                        VpnManager.appendLog("Stopping Go core...")
                        runCatching {
                            mobile.Mobile.stopClient()
                        }.onFailure { e ->
                            VpnManager.appendLog("Go core stop error: ${e.message}")
                        }
                    }
                }
                if (stopCompleted == null) {
                    VpnManager.appendLog("Go core stop timed out, proceeding anyway")
                } else {
                    VpnManager.appendLog("Go core stopped successfully")
                }

                // Close TUN fd AFTER Go core stops to avoid EBADF in goroutines.
                VpnManager.appendLog("Closing TUN interface...")
                val iface = vpnInterface
                vpnInterface = null
                runCatching { iface?.close() }

                // Cancel coroutines
                VpnManager.appendLog("Stopping Android session jobs...")
                goClientJob?.cancel()
                logTailJob?.cancel()

                stopSharingServers()

                networkCallback?.let {
                    runCatching {
                        val cm = getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
                        cm.unregisterNetworkCallback(it)
                    }
                    networkCallback = null
                }

                VpnManager.appendLog("Android session jobs stopped")

                VpnManager.updateState(VpnManager.VpnState.DISCONNECTED)
                VpnManager.stopTrafficMonitor()
                VpnManager.appendLog("VPN disconnected")
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    exportMtuResultsIfNeeded()
                }
                releaseWakeLock()

                stopNotificationUpdates()
                unregisterScreenStateReceiver()

                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                    } else {
                        @Suppress("DEPRECATION")
                        stopForeground(true)
                    }
                    VpnManager.appendLog("Foreground notification stopped")
                }.onFailure {
                    Log.w(TAG, "Failed to stop foreground cleanly", it)
                    VpnManager.appendLog("Foreground notification stop failed: ${it.message}")
                }

                // Delay to allow UI to update before stopping service
                delay(500L)
                // If a new connect arrived during this teardown window, the
                // service belongs to the newer session now — do not stop it.
                if (sessionGeneration.get() == genAtStop) {
                    runCatching { stopSelf() }
                } else {
                    VpnManager.appendLog("New session started during teardown; deferring service stop")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in stopVpn", e)
                // Ensure state is updated even on error so UI doesn't stay stuck
                VpnManager.updateState(VpnManager.VpnState.DISCONNECTED)
                VpnManager.stopTrafficMonitor()
                if (sessionGeneration.get() == genAtStop) runCatching { stopSelf() }
            } finally {
                // plan 014: reset synchronously so connect() doesn't race stopSelf()
                isStopping = false
            }
        }
    }

    private fun registerScreenStateReceiver() {
        if (screenStateReceiver != null) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        // Suspend ticker while screen is off to permit deep sleep / Doze
                        stopNotificationUpdates()
                    }
                    Intent.ACTION_SCREEN_ON -> {
                        // Resume ticker if VPN is still active, not stopping, and user enabled speed notifications
                        if (!isStopping && VpnManager.state.value == VpnManager.VpnState.CONNECTED && notificationSpeedEnabled) {
                            startNotificationUpdates(activeProfileName, activeStatusText)
                        }
                    }
                }
            }
        }
        runCatching {
            registerReceiver(receiver, filter)
            screenStateReceiver = receiver
        }
    }

    private fun unregisterScreenStateReceiver() {
        screenStateReceiver?.let {
            runCatching { unregisterReceiver(it) }
            screenStateReceiver = null
        }
    }

    private fun buildConnectingNotification(): Notification {
        return NotificationCompat.Builder(this, App.CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_connecting))
            .setSmallIcon(R.drawable.ic_vpn_key)
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(
                R.drawable.ic_vpn_key,
                getString(R.string.notification_action_disconnect),
                disconnectPendingIntent
            )
            .build()
    }

    private fun buildConnectedNotification(
        profileName: String,
        statusText: String,
        upBps: Long,
        downBps: Long,
        upTotal: Long,
        downTotal: Long,
        duration: Long
    ): Notification {
        val title = profileName.ifBlank { getString(R.string.app_name) }
        val speedText = getString(
            R.string.notification_speed_summary,
            TrafficFormatters.formatSpeed(upBps),
            TrafficFormatters.formatSpeed(downBps)
        )

        val expandedText = buildString {
            append(statusText).append("\n")
            append(speedText).append("\n")
            append(getString(
                R.string.notification_detail_traffic,
                TrafficFormatters.formatBytes(upTotal),
                TrafficFormatters.formatBytes(downTotal)
            )).append("\n")
            append(getString(
                R.string.notification_detail_duration,
                TrafficFormatters.formatDuration(duration)
            ))
        }

        return NotificationCompat.Builder(this, App.CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(speedText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedText))
            .setSmallIcon(R.drawable.ic_vpn_key)
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(
                R.drawable.ic_vpn_key,
                getString(R.string.notification_action_disconnect),
                disconnectPendingIntent
            )
            .build()
    }

    private fun showConnectedNotification(profileName: String, statusText: String, speedEnabled: Boolean) {
        if (isStopping) return
        activeProfileName = profileName
        activeStatusText = statusText
        notificationSpeedEnabled = speedEnabled
        if (speedEnabled) {
            registerScreenStateReceiver()
            val isInteractive = (getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive ?: true
            if (isInteractive) {
                startNotificationUpdates(profileName, statusText)
            } else {
                // Screen is already off: post initial snapshot without starting ticker loop until screen turns on
                val notification = buildConnectedNotification(
                    profileName = profileName,
                    statusText = statusText,
                    upBps = VpnManager.uploadSpeedBps.value,
                    downBps = VpnManager.downloadSpeedBps.value,
                    upTotal = VpnManager.uploadTotalBytes.value,
                    downTotal = VpnManager.downloadTotalBytes.value,
                    duration = VpnManager.connectedDurationSeconds.value
                )
                val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                runCatching { manager.notify(NOTIFICATION_ID, notification) }
            }
        } else {
            unregisterScreenStateReceiver()
            stopNotificationUpdates()
            val notification = buildStaticConnectedNotification(profileName, statusText)
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            runCatching { manager.notify(NOTIFICATION_ID, notification) }
        }
    }

    private fun buildStaticConnectedNotification(profileName: String, statusText: String): Notification {
        return NotificationCompat.Builder(this, App.CHANNEL_ID)
            .setContentTitle(profileName.ifBlank { getString(R.string.app_name) })
            .setContentText(statusText)
            .setSmallIcon(R.drawable.ic_vpn_key)
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(
                R.drawable.ic_vpn_key,
                getString(R.string.notification_action_disconnect),
                disconnectPendingIntent
            )
            .build()
    }

    @Synchronized
    private fun startNotificationUpdates(profileName: String, statusText: String) {
        if (isStopping) return
        stopNotificationUpdates()
        notificationJob = serviceScope.launch {
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            var lastZeroSpeed = false
            var lastDurationMinute = -1L
            while (isActive && !isStopping) {
                val up = VpnManager.uploadSpeedBps.value
                val down = VpnManager.downloadSpeedBps.value
                val upTotal = VpnManager.uploadTotalBytes.value
                val downTotal = VpnManager.downloadTotalBytes.value
                val duration = VpnManager.connectedDurationSeconds.value
                val currentMinute = duration / 60L

                val isZeroSpeed = (up == 0L && down == 0L)
                val minuteChanged = (currentMinute != lastDurationMinute)

                // Update if traffic is flowing, if transitioning to/from zero, or once per minute when idle
                if (!isZeroSpeed || !lastZeroSpeed || minuteChanged) {
                    val notification = buildConnectedNotification(
                        profileName = profileName,
                        statusText = statusText,
                        upBps = up,
                        downBps = down,
                        upTotal = upTotal,
                        downTotal = downTotal,
                        duration = duration
                    )
                    runCatching { manager.notify(NOTIFICATION_ID, notification) }
                }
                lastZeroSpeed = isZeroSpeed
                lastDurationMinute = currentMinute
                delay(2500L)
            }
        }
    }

    @Synchronized
    private fun stopNotificationUpdates() {
        notificationJob?.cancel()
        notificationJob = null
    }

    override fun onDestroy() {
        stopNotificationUpdates()
        unregisterScreenStateReceiver()
        // plan 014: let any in-flight stopVpn() finish before cancelling serviceScope.
        val inFlightStop = stopJob
        if (inFlightStop != null && inFlightStop.isActive) {
            kotlinx.coroutines.runBlocking { inFlightStop.join() }
        }

        // Normal path: stopVpn() already ran — Go layer guards make re-calls no-ops.
        // Force-kill path: stopVpn() was never called, so do full cleanup.
        if (!isStopping) {
            // stopClient() internally handles StopTunGvisor + cancel (both
            // idempotent).
            try { mobile.Mobile.stopClient() } catch (_: Exception) {}
            try {
                vpnInterface?.close()
            } catch (_: Exception) {}
            vpnInterface = null
        }
        networkCallback?.let {
            runCatching {
                val cm = getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
                cm.unregisterNetworkCallback(it)
            }
            networkCallback = null
        }
        releaseWakeLock()
        isStopping = false
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }

    private suspend fun waitForSocksProxyReady(host: String, port: Int, timeoutMs: Long) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            coroutineContext.ensureActive()

            val clientJob = goClientJob
            if (clientJob != null && clientJob.isCompleted && !mobile.Mobile.isRunning()) {
                throw IllegalStateException("Go core stopped before SOCKS5 became ready")
            }

            if (canConnect(host, port)) {
                return
            }
            delay(SOCKS_POLL_INTERVAL_MS)
        }
        throw IllegalStateException("Timed out waiting for SOCKS5 listener on $host:$port")
    }

    private fun canConnect(host: String, port: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 300)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun exportMtuResultsIfNeeded() {
        val target = mtuExportTargetUri?.takeIf { it.isNotBlank() } ?: return
        val dir = mtuConfigDir ?: return
        val sourceFile = findMtuResultsFile(dir)
        if (sourceFile == null) {
            VpnManager.appendLog("MTU export skipped: no results generated")
            return
        }
        runCatching {
            val uri = Uri.parse(target)
            runCatching {
                grantUriPermission(
                    packageName,
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            contentResolver.openOutputStream(uri, "wt")?.use { out ->
                FileInputStream(sourceFile).use { input -> input.copyTo(out) }
            } ?: error("Cannot open selected destination")
        }.onSuccess {
            VpnManager.appendLog("MTU results exported to selected destination")
            VpnManager.appendLog("Exported file: ${sourceFile.absolutePath}")
        }.onFailure {
            VpnManager.appendLog("MTU export failed: ${it.message}")
        }
    }

    private suspend fun ensureSocksPortAvailable(port: Int) {
        if (!isLocalPortInUse(port)) return
        VpnManager.appendLog("SOCKS5 port $port is busy, attempting to free it...")

        runCatching {
            if (mobile.Mobile.isRunning()) {
                mobile.Mobile.stopClient()
            }
        }

        repeat(15) {
            delay(300L)
            if (!isLocalPortInUse(port)) {
                VpnManager.appendLog("SOCKS5 port $port released successfully")
                return
            }
            VpnManager.appendLog("SOCKS5 port $port still busy, retrying...")
        }

        throw IllegalStateException("SOCKS5 port $port is already in use. Change LISTEN_PORT or close the app using it.")
    }

    private suspend fun ensureLocalDnsPortAvailable(port: Int) {
        if (!isLocalUdpPortInUse(port)) return
        VpnManager.appendLog("Local DNS UDP port $port is busy, attempting to free it...")

        runCatching {
            if (mobile.Mobile.isRunning()) {
                mobile.Mobile.stopClient()
            }
        }

        repeat(15) {
            delay(300L)
            if (!isLocalUdpPortInUse(port)) {
                VpnManager.appendLog("Local DNS UDP port $port released successfully")
                return
            }
            VpnManager.appendLog("Local DNS UDP port $port still busy, retrying...")
        }

        throw IllegalStateException(
            "Local DNS UDP port $port is already in use. Change LOCAL_DNS_PORT or close the app using it."
        )
    }

    private suspend fun ensureGoCoreStopped() {
        if (!mobile.Mobile.isRunning()) return
        VpnManager.appendLog("Go core is still running, stopping it first...")
        runCatching { mobile.Mobile.stopClient() }

        repeat(20) {
            delay(200L)
            if (!mobile.Mobile.isRunning()) {
                VpnManager.appendLog("Go core stopped successfully")
                return
            }
        }
        // Plan 013: previously this logged and continued, leaking the prior
        // vpnInterface fd if the Go core hung. Now we throw so the catch-all
        // at startVpn()'s bottom sets ERROR state and runs stopVpn(). The
        // user sees a "Go core did not stop cleanly" error instead of a
        // silent CONNECTING-forever or cascading fd leaks.
        throw IllegalStateException("Go core did not stop cleanly within 4 seconds")
    }

    private fun isLocalPortInUse(port: Int): Boolean {
        return runCatching {
            ServerSocket().use { server ->
                server.reuseAddress = true
                server.bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), port))
            }
            false
        }.getOrElse { true }
    }

    private fun isLocalUdpPortInUse(port: Int): Boolean {
        return runCatching {
            DatagramSocket(null).use { socket ->
                socket.reuseAddress = true
                socket.bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), port))
            }
            false
        }.getOrElse { true }
    }

    private suspend fun tailLogFile(logFile: File) {
        // Continuously mirrors Go log file into Compose logs so Android UI shows real MTU/session progress.
        RandomAccessFile(logFile, "r").use { raf ->
            var pointer = 0L
            while (coroutineContext.isActive) {
                val length = raf.length()
                if (length < pointer) {
                    pointer = 0L
                }

                if (length > pointer) {
                    raf.seek(pointer)
                    while (true) {
                        val rawLine = raf.readLine() ?: break
                        // RandomAccessFile.readLine() decodes as ISO-8859-1; convert back to UTF-8
                        // so emojis/symbols from Go core logs are preserved in the UI logs tab.
                        val line = String(rawLine.toByteArray(Charsets.ISO_8859_1), Charsets.UTF_8)
                        if (line.isNotBlank()) {
                            VpnManager.appendCoreLog(line)
                            maybeReportSocksAuthIssue(line)
                            maybeReportSessionBusyIssue(line)
                        }
                    }
                    pointer = raf.filePointer
                }

                delay(250L)
            }
        }
    }

    private fun maybeReportSocksAuthIssue(line: String) {
        if (socksAuthWarningShown) return
        val normalized = line.uppercase()
        val authRelatedFailure = normalized.contains("SOCKS5_AUTH_FAILED") ||
            (normalized.contains("SOCKS5") &&
                normalized.contains("AUTH") &&
                normalized.contains("FAIL"))
        if (!authRelatedFailure) return

        socksAuthWarningShown = true
        val message = "SOCKS5 authentication failed. Check SOCKS5_AUTH, SOCKS5_USER, and SOCKS5_PASS in profile settings."
        VpnManager.appendLog(message)
        VpnManager.setError(message)
    }

    private fun maybeReportSessionBusyIssue(line: String) {
        if (sessionBusyWarningShown) return
        val normalized = line.uppercase()
        val isSessionBusy = normalized.contains("SESSION RESTART REQUESTED: SESSION BUSY RECEIVED")
        if (!isSessionBusy) return

        sessionBusyWarningShown = true
        val message = "Server is busy and cannot accept new sessions at the moment."
        VpnManager.appendLog(message)
        VpnManager.setError(message)
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(POWER_SERVICE) as? PowerManager ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "$TAG:runtime").apply {
            setReferenceCounted(false)
            acquire(WAKE_LOCK_TIMEOUT_MS)
        }
    }

    private fun releaseWakeLock() {
        val lock = wakeLock ?: return
        if (lock.isHeld) {
            runCatching { lock.release() }
        }
        wakeLock = null
    }

    private suspend fun startInternetSharing(
        socksPort: Int,
        httpPort: Int,
        coreSocksPort: Int,
        username: String,
        password: String,
        coreSocksUser: String? = null,
        coreSocksPass: String? = null
    ) {
        sharingStartStopMutex.withLock {
            stopSharingServers()

            // ponytail: both-or-neither — half-blank creds are rejected instead of falling back to
            // an open or locked proxy. UI flags this too; this is the trust-boundary enforcement.
            val userBlank = username.isBlank()
            val passBlank = password.isBlank()
            if (userBlank != passBlank) {
                throw IllegalStateException(
                    "Internet Sharing requires both username and password, or neither. Set both in Settings."
                )
            }
            val authEnabled = !userBlank && !passBlank
            if (socksPort == httpPort) {
                throw IllegalStateException(
                    "SOCKS5 and HTTP sharing ports must differ. Change one in Settings."
                )
            }
            ensureSharingPortFree(socksPort, coreSocksPort)
            ensureSharingPortFree(httpPort, coreSocksPort)

            val myGeneration = sharingGeneration.get()

            val socksServer = java.net.ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), socksPort), 50)
            }
            val httpServer = try {
                java.net.ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), httpPort), 50)
                }
            } catch (e: Exception) {
                runCatching { socksServer.close() }
                throw e
            }
            // A stop raced the synchronous binds: bail with both closed.
            if (sharingGeneration.get() != myGeneration) {
                runCatching { socksServer.close() }
                runCatching { httpServer.close() }
                return
            }
            sharingSocksServer = socksServer
            sharingHttpServer = httpServer
            VpnManager.appendLog(
                "Sharing SOCKS5 proxy ready on 0.0.0.0:$socksPort" +
                    if (authEnabled) " (auth enabled)" else " (open, no auth)"
            )
            VpnManager.appendLog(
                "HTTP proxy ready on 0.0.0.0:$httpPort" +
                    if (authEnabled) " (auth enabled)" else " (open, no auth)"
            )

            sharingSocksJob = serviceScope.launch {
                try {
                    while (isActive) {
                        val client = socksServer.accept()
                        if (!isActive) { runCatching { client.close() }; break }
                        launch(Dispatchers.IO) {
                            sharingConnections.add(client)
                            try {
                                SharingServer.handleSocksClient(client, coreSocksPort, username, password, coreSocksUser, coreSocksPass)
                            } finally {
                                sharingConnections.remove(client)
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Sharing SOCKS5 accept error", e)
                    VpnManager.appendLog("Sharing SOCKS5 accept error: ${e.message}")
                }
            }

            sharingHttpJob = serviceScope.launch {
                try {
                    while (isActive) {
                        val client = httpServer.accept()
                        if (!isActive) { runCatching { client.close() }; break }
                        launch(Dispatchers.IO) {
                            sharingConnections.add(client)
                            try {
                                SharingServer.handleHttpClient(client, coreSocksPort, username, password, coreSocksUser, coreSocksPass)
                            } finally {
                                sharingConnections.remove(client)
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Sharing HTTP accept error", e)
                    VpnManager.appendLog("Sharing HTTP accept error: ${e.message}")
                }
            }
        }
    }

    private fun stopSharingServers() {
        sharingGeneration.incrementAndGet()
        sharingSocksJob?.cancel()
        sharingHttpJob?.cancel()
        runCatching { sharingSocksServer?.close() }
        runCatching { sharingHttpServer?.close() }
        sharingSocksServer = null
        sharingHttpServer = null
        val open = synchronized(sharingConnections) { sharingConnections.toList().also { sharingConnections.clear() } }
        open.forEach { c -> runCatching { c.close() } }
    }

    private suspend fun ensureSharingPortFree(port: Int, coreSocksPort: Int) {
        if (!isLocalPortInUse(port)) return
        VpnManager.appendLog("Sharing port $port is busy; freeing our own resources...")
        // Cancel our sharing jobs and close our servers; never touch the Go core.
        stopSharingServers()
        repeat(15) {
            delay(200L)
            if (!isLocalPortInUse(port)) {
                VpnManager.appendLog("Sharing port $port is now free")
                return
            }
        }
        if (port == coreSocksPort) {
            throw IllegalStateException(
                "Sharing port $port is the VPN's internal SOCKS5 port. Pick a different sharing port in Settings."
            )
        }
        throw IllegalStateException(
            "Sharing port $port is in use by another app. Change it in Settings."
        )
    }

}

internal suspend fun findMtuResultsFile(dir: java.io.File): java.io.File? {
    repeat(5) {
        val sourceFile = dir.listFiles()
            ?.asSequence()
            ?.filter { it.isFile && it.name.startsWith("masterdnsvpn_success_test") && it.length() > 0L }
            ?.maxByOrNull { it.lastModified() }
        if (sourceFile != null) {
            return sourceFile
        }
        delay(200L)
    }
    return null
}
