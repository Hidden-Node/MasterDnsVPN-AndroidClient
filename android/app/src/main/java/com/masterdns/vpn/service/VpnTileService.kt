package com.masterdns.vpn.service

import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import com.masterdns.vpn.MainActivity
import com.masterdns.vpn.R
import com.masterdns.vpn.data.repository.ProfileRepository
import com.masterdns.vpn.util.VpnManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
@RequiresApi(Build.VERSION_CODES.N)
class VpnTileService : TileService() {

    private val tileScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    @Inject
    lateinit var profileRepository: ProfileRepository

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        val state = VpnManager.state.value
        when (state) {
            VpnManager.VpnState.CONNECTED, VpnManager.VpnState.CONNECTING -> VpnManager.disconnect(this)
            VpnManager.VpnState.DISCONNECTED -> connectFromTileIfReady()
            else -> Unit
        }
        updateTile()
    }

    override fun onDestroy() {
        tileScope.cancel()
        super.onDestroy()
    }

    private fun connectFromTileIfReady() {
        val prepareIntent = VpnService.prepare(this)
        if (prepareIntent != null) {
            launchAndCollapse(prepareIntent, requestCode = 1)
            return
        }

        tileScope.launch(Dispatchers.IO) {
            val selectedProfile = profileRepository.getSelectedProfile()

            launch(Dispatchers.Main) {
                if (selectedProfile != null) {
                    VpnManager.connect(this@VpnTileService, selectedProfile)
                    updateTile()
                } else {
                    openApp()
                }
            }
        }
    }

    private fun launchAndCollapse(intent: Intent, requestCode: Int) {
        val targetIntent = intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                requestCode,
                targetIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(targetIntent)
        }
    }

    private fun openApp() {
        launchAndCollapse(Intent(this, MainActivity::class.java), requestCode = 0)
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val (tileState, subtitleRes) = when (VpnManager.state.value) {
            VpnManager.VpnState.CONNECTED -> Tile.STATE_ACTIVE to R.string.home_state_connected
            VpnManager.VpnState.CONNECTING -> Tile.STATE_ACTIVE to R.string.home_state_connecting
            else -> Tile.STATE_INACTIVE to R.string.home_state_disconnected
        }
        tile.state = tileState
        tile.label = getString(R.string.app_name)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(subtitleRes)
        }
        tile.updateTile()
    }
}
