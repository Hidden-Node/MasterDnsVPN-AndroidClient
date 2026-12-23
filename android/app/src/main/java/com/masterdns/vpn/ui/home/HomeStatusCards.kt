package com.masterdns.vpn.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.masterdns.vpn.R
import com.masterdns.vpn.ui.components.mdv.cards.MdvCardHigh
import com.masterdns.vpn.ui.components.mdv.cards.MdvCardLow
import com.masterdns.vpn.ui.theme.ConnectedGreen
import com.masterdns.vpn.ui.theme.ConnectingAmber
import com.masterdns.vpn.ui.theme.DisconnectedRed
import com.masterdns.vpn.ui.theme.MdvColor
import com.masterdns.vpn.ui.theme.MdvSpace
import com.masterdns.vpn.util.TrafficFormatters
import com.masterdns.vpn.util.VpnManager

@Composable
fun MdvConnectionTelemetryCard(
    vpnState: VpnManager.VpnState,
    proxyHost: String,
    proxyPort: Int,
    socksAuthEnabled: Boolean,
    socksUser: String,
    socksPass: String,
    isConnecting: Boolean,
    connectionWarning: String? = null
) {
    val scanStatus by VpnManager.scanStatus.collectAsState()
    val runtimeSnapshot by VpnManager.runtimeSnapshot.collectAsState()
    val upBps by VpnManager.uploadSpeedBps.collectAsState()
    val downBps by VpnManager.downloadSpeedBps.collectAsState()
    val uploadTotalBytes by VpnManager.uploadTotalBytes.collectAsState()
    val downloadTotalBytes by VpnManager.downloadTotalBytes.collectAsState()
    val connectedDurationSeconds by VpnManager.connectedDurationSeconds.collectAsState()
    val totalResolvers = scanStatus.scanTotalFromCore
    val scannedCount = scanStatus.validCount + scanStatus.rejectedCount
    val scanProgress = if (totalResolvers > 0) {
        (scannedCount.toFloat() / totalResolvers.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    MdvCardLow(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MdvSpace.S4)
        ) {
            // Header Row: Status and Duration
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_connection_status_title).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MdvColor.PrimaryDim,
                        fontWeight = FontWeight.Bold
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(2.dp))
                    val statusText = when (vpnState) {
                        VpnManager.VpnState.CONNECTED -> stringResource(R.string.home_connection_running)
                        VpnManager.VpnState.CONNECTING -> stringResource(R.string.home_connection_preparing)
                        VpnManager.VpnState.DISCONNECTING -> stringResource(R.string.home_state_disconnecting)
                        VpnManager.VpnState.ERROR -> stringResource(R.string.home_connection_error_check_logs)
                        else -> stringResource(R.string.home_state_disconnected)
                    }
                    val statusColor = when (vpnState) {
                        VpnManager.VpnState.CONNECTED -> ConnectedGreen
                        VpnManager.VpnState.ERROR -> DisconnectedRed
                        else -> MdvColor.OnSurface
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleMedium,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (vpnState == VpnManager.VpnState.CONNECTING) {
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.home_connection_tap_to_cancel),
                            style = MaterialTheme.typography.bodySmall,
                            color = MdvColor.OnSurfaceVariant
                        )
                    }
                }

                if (connectedDurationSeconds > 0 ||
                    vpnState == VpnManager.VpnState.CONNECTED ||
                    vpnState == VpnManager.VpnState.CONNECTING
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .semantics(mergeDescendants = true) {}
                    ) {
                        Text(
                            text = stringResource(R.string.home_status_session),
                            style = MaterialTheme.typography.labelSmall,
                            color = MdvColor.OnSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatDuration(connectedDurationSeconds),
                            style = MaterialTheme.typography.titleMedium,
                            color = MdvColor.OnSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Scanning Progress Section (only during CONNECTING)
            if (isConnecting) {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(MdvSpace.S3))
                androidx.compose.material3.Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    color = MdvColor.SurfaceHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(MdvSpace.S3)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {},
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.home_status_dns_scan),
                                style = MaterialTheme.typography.labelMedium,
                                color = MdvColor.OnSurfaceVariant
                            )
                            Text(
                                text = "$scannedCount / $totalResolvers",
                                style = MaterialTheme.typography.labelMedium,
                                color = MdvColor.PrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
                        val scanLabel = stringResource(R.string.home_status_dns_scan)
                        LinearProgressIndicator(
                            progress = { scanProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .semantics { contentDescription = scanLabel },
                            color = MdvColor.PrimaryContainer,
                            trackColor = MdvColor.SurfaceBright,
                            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                        if (scanStatus.validCount > 0 || scanStatus.rejectedCount > 0) {
                            val validLabel = stringResource(R.string.home_status_valid)
                            val rejectedLabel = stringResource(R.string.home_status_rejected)
                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics(mergeDescendants = true) {},
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        append(validLabel)
                                        append(" ")
                                        pushStyle(SpanStyle(color = ConnectedGreen, fontWeight = FontWeight.Bold))
                                        append(scanStatus.validCount.toString())
                                        pop()
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = buildAnnotatedString {
                                        append(rejectedLabel)
                                        append(" ")
                                        pushStyle(SpanStyle(color = DisconnectedRed, fontWeight = FontWeight.Bold))
                                        append(scanStatus.rejectedCount.toString())
                                        pop()
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        if (scanStatus.lastResolver.isNotBlank()) {
                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${scanStatus.lastResolver} • ${scanStatus.lastDecision}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MdvColor.OnSurfaceVariant,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Compact FastStart Background Scan bar while CONNECTED
            val showBackgroundScan = vpnState == VpnManager.VpnState.CONNECTED &&
                !runtimeSnapshot.firstPassComplete &&
                runtimeSnapshot.remainingUntested > 0 &&
                runtimeSnapshot.configuredPaths > 0
            if (showBackgroundScan) {
                val bgProgress = (runtimeSnapshot.completedAttempts.toFloat() /
                    runtimeSnapshot.configuredPaths.toFloat()).coerceIn(0f, 1f)
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(MdvSpace.S3))
                androidx.compose.material3.Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                    color = MdvColor.SurfaceHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = MdvSpace.S3, vertical = MdvSpace.S2)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {},
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.home_status_background_scan),
                                style = MaterialTheme.typography.labelSmall,
                                color = MdvColor.OnSurfaceVariant
                            )
                            Text(
                                text = "${runtimeSnapshot.completedAttempts} / ${runtimeSnapshot.configuredPaths}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MdvColor.PrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(6.dp))
                        val bgScanLabel = stringResource(R.string.home_status_background_scan)
                        LinearProgressIndicator(
                            progress = { bgProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .semantics { contentDescription = bgScanLabel },
                            color = MdvColor.PrimaryDim,
                            trackColor = MdvColor.SurfaceBright,
                            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    }
                }
            }

            // Connection Warning Section
            if (connectionWarning != null && vpnState == VpnManager.VpnState.CONNECTING) {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(MdvSpace.S3))
                androidx.compose.material3.Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    color = ConnectingAmber.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ConnectingAmber.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = MdvSpace.S3, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⚠",
                            style = MaterialTheme.typography.titleMedium,
                            color = ConnectingAmber,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clearAndSetSemantics {}
                        )
                        Text(
                            text = connectionWarning,
                            style = MaterialTheme.typography.bodySmall,
                            color = ConnectingAmber,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Network Traffic Grid
            if (vpnState == VpnManager.VpnState.CONNECTED || downloadTotalBytes > 0 || uploadTotalBytes > 0 || downBps > 0 || upBps > 0) {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(MdvSpace.S3))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MdvSpace.S3)
                ) {
                    // Download Column
                    androidx.compose.material3.Surface(
                        modifier = Modifier
                            .weight(1f)
                            .semantics(mergeDescendants = true) {},
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        color = MdvColor.SurfaceHigh
                    ) {
                        Column(
                            modifier = Modifier.padding(MdvSpace.S3),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.home_status_download),
                                style = MaterialTheme.typography.labelSmall,
                                color = ConnectedGreen,
                                fontWeight = FontWeight.Bold
                            )
                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatSpeed(downBps),
                                style = MaterialTheme.typography.titleMedium,
                                color = MdvColor.OnSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formatBytes(downloadTotalBytes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MdvColor.OnSurfaceVariant
                            )
                        }
                    }

                    // Upload Column
                    androidx.compose.material3.Surface(
                        modifier = Modifier
                            .weight(1f)
                            .semantics(mergeDescendants = true) {},
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        color = MdvColor.SurfaceHigh
                    ) {
                        Column(
                            modifier = Modifier.padding(MdvSpace.S3),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.home_status_upload),
                                style = MaterialTheme.typography.labelSmall,
                                color = MdvColor.PrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatSpeed(upBps),
                                style = MaterialTheme.typography.titleMedium,
                                color = MdvColor.OnSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formatBytes(uploadTotalBytes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MdvColor.OnSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Extra Info (MTU, Active Resolvers, SOCKS)
            if (vpnState == VpnManager.VpnState.CONNECTED) {
                androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(MdvSpace.S3))
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (scanStatus.activeResolvers > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {},
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.home_status_active_resolvers), style = MaterialTheme.typography.bodySmall, color = MdvColor.OnSurfaceVariant)
                            Text(scanStatus.activeResolvers.toString(), style = MaterialTheme.typography.bodySmall, color = MdvColor.OnSurface, fontWeight = FontWeight.Bold)
                        }
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp))
                    }
                    if (scanStatus.syncedUploadMtu > 0 || scanStatus.syncedDownloadMtu > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {},
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.home_status_synced_mtu), style = MaterialTheme.typography.bodySmall, color = MdvColor.OnSurfaceVariant)
                            Text("${scanStatus.syncedUploadMtu} / ${scanStatus.syncedDownloadMtu}", style = MaterialTheme.typography.bodySmall, color = MdvColor.OnSurface, fontWeight = FontWeight.Bold)
                        }
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {},
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(R.string.home_status_socks5_proxy), style = MaterialTheme.typography.bodySmall, color = MdvColor.OnSurfaceVariant)
                        Text("$proxyHost:$proxyPort", style = MaterialTheme.typography.bodySmall, color = MdvColor.OnSurface, fontWeight = FontWeight.Bold)
                    }
                    if (socksAuthEnabled && socksUser.isNotBlank()) {
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {},
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.home_status_socks5_auth), style = MaterialTheme.typography.bodySmall, color = MdvColor.OnSurfaceVariant)
                            Text(stringResource(R.string.home_status_enabled), style = MaterialTheme.typography.bodySmall, color = MdvColor.OnSurface, fontWeight = FontWeight.Bold)
                        }
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {},
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.home_status_credentials), style = MaterialTheme.typography.bodySmall, color = MdvColor.OnSurfaceVariant)
                            Text("$socksUser:$socksPass", style = MaterialTheme.typography.bodySmall, color = MdvColor.OnSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MdvProfileSelectorCard(
    profileName: String,
    onNavigateToProfiles: () -> Unit
) {
    MdvCardHigh(
        modifier = Modifier.fillMaxWidth(),
        onClick = onNavigateToProfiles
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MdvSpace.S4),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.home_profile_title),
                    style = MaterialTheme.typography.labelSmall,
                    color = MdvColor.OnSurfaceVariant
                )
                Text(
                    text = profileName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MdvColor.OnSurface
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MdvColor.PrimaryContainer
            )
        }
    }
}

@Composable
fun MdvErrorCard(msg: String) {
    MdvCardLow(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = msg,
            style = MaterialTheme.typography.bodyMedium,
            color = DisconnectedRed,
            modifier = Modifier
                .padding(MdvSpace.S3)
                .semantics { liveRegion = LiveRegionMode.Polite },
            textAlign = TextAlign.Center
        )
    }
}

private fun formatSpeed(bps: Long): String = TrafficFormatters.formatSpeed(bps)
private fun formatBytes(bytes: Long): String = TrafficFormatters.formatBytes(bytes)
private fun formatDuration(seconds: Long): String = TrafficFormatters.formatDuration(seconds)
