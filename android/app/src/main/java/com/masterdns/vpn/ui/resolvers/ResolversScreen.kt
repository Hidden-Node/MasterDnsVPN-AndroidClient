package com.masterdns.vpn.ui.resolvers

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.masterdns.vpn.R
import com.masterdns.vpn.ui.components.mdv.cards.MdvCardLow
import com.masterdns.vpn.ui.components.mdv.controls.MdvFilterChip
import com.masterdns.vpn.ui.components.mdv.controls.MdvTopAppBar
import com.masterdns.vpn.ui.theme.MdvColor
import com.masterdns.vpn.ui.theme.MdvRadius
import com.masterdns.vpn.ui.theme.MdvSpace
import com.masterdns.vpn.util.ResolverRuntimeItem
import com.masterdns.vpn.util.ResolverStatus
import com.masterdns.vpn.util.RuntimeSnapshot
import com.masterdns.vpn.util.RuntimeStatsParser
import com.masterdns.vpn.util.VpnManager

private enum class ResolverFilter {
    ACTIVE,
    STANDBY,
    ALL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResolversScreen() {
    val snapshot by VpnManager.runtimeSnapshot.collectAsState()
    val context = LocalContext.current
    var selectedFilter by rememberSaveable { mutableStateOf(ResolverFilter.ACTIVE) }

    val filteredItems = remember(snapshot.resolvers, selectedFilter) {
        when (selectedFilter) {
            ResolverFilter.ACTIVE -> snapshot.resolvers.filter { it.status == ResolverStatus.ACTIVE }
            ResolverFilter.STANDBY -> snapshot.resolvers.filter { it.status == ResolverStatus.STANDBY }
            ResolverFilter.ALL -> snapshot.resolvers
        }
    }

    val exportEndpoints = remember(filteredItems) {
        filteredItems.map { it.resolver }.distinct()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MdvColor.Background)
    ) {
        MdvTopAppBar(
            title = stringResource(R.string.title_resolvers),
            actions = {
                IconButton(onClick = {
                    val textToCopy = exportEndpoints.joinToString("\n")
                    if (textToCopy.isNotBlank()) {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText(context.getString(R.string.title_resolvers), textToCopy)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(
                            context,
                            context.getString(R.string.resolvers_copied, exportEndpoints.size),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(context, context.getString(R.string.resolvers_none), Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Icon(
                        Icons.Filled.ContentCopy,
                        contentDescription = stringResource(R.string.resolvers_copy_desc),
                        tint = MdvColor.PrimaryContainer
                    )
                }
                IconButton(onClick = {
                    val textToShare = exportEndpoints.joinToString("\n")
                    if (textToShare.isNotBlank()) {
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, textToShare)
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                    } else {
                        Toast.makeText(context, context.getString(R.string.resolvers_none_to_share), Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = stringResource(R.string.resolvers_share_desc),
                        tint = MdvColor.PrimaryContainer
                    )
                }
            }
        )

        if (snapshot.resolvers.isNotEmpty() || snapshot.running) {
            ResolversSummaryCard(
                snapshot = snapshot,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MdvSpace.S4)
            )
            Spacer(modifier = Modifier.height(MdvSpace.S2))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = MdvSpace.S4),
                horizontalArrangement = Arrangement.spacedBy(MdvSpace.S2)
            ) {
                MdvFilterChip(
                    selected = selectedFilter == ResolverFilter.ACTIVE,
                    label = stringResource(R.string.resolvers_filter_active, snapshot.activeCount),
                    onClick = { selectedFilter = ResolverFilter.ACTIVE }
                )
                MdvFilterChip(
                    selected = selectedFilter == ResolverFilter.STANDBY,
                    label = stringResource(R.string.resolvers_filter_standby, snapshot.standbyCount),
                    onClick = { selectedFilter = ResolverFilter.STANDBY }
                )
                MdvFilterChip(
                    selected = selectedFilter == ResolverFilter.ALL,
                    label = stringResource(R.string.resolvers_filter_all, snapshot.resolvers.size),
                    onClick = { selectedFilter = ResolverFilter.ALL }
                )
            }
            Spacer(modifier = Modifier.height(MdvSpace.S2))
        }

        if (filteredItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (selectedFilter == ResolverFilter.STANDBY && snapshot.activeCount > 0) {
                        stringResource(R.string.resolvers_empty_standby)
                    } else {
                        stringResource(R.string.resolvers_empty)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MdvColor.OnSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = MdvSpace.S4),
                contentPadding = PaddingValues(bottom = MdvSpace.S6),
                verticalArrangement = Arrangement.spacedBy(MdvSpace.S2)
            ) {
                items(filteredItems, key = { it.key }, contentType = { "resolver_runtime" }) { item ->
                    ResolverRuntimeCard(item)
                }
            }
        }
    }
}

@Composable
private fun ResolversSummaryCard(
    snapshot: RuntimeSnapshot,
    modifier: Modifier = Modifier
) {
    MdvCardLow(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MdvSpace.S3, vertical = MdvSpace.S3),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SummaryStatCell(
                label = stringResource(R.string.resolvers_summary_active),
                value = snapshot.activeCount.toString(),
                valueColor = MdvColor.PrimaryContainer,
                modifier = Modifier.weight(1f)
            )
            SummaryStatCell(
                label = stringResource(R.string.resolvers_summary_standby),
                value = snapshot.standbyCount.toString(),
                valueColor = MdvColor.LogWarn,
                modifier = Modifier.weight(1f)
            )
            SummaryStatCell(
                label = stringResource(R.string.resolvers_summary_streams),
                value = snapshot.activeStreams.toString(),
                valueColor = MdvColor.OnSurface,
                modifier = Modifier.weight(1f)
            )
            SummaryStatCell(
                label = stringResource(R.string.resolvers_summary_loss),
                value = RuntimeStatsParser.formatLossPercent(snapshot.overallLossPct),
                valueColor = lossColor(snapshot.overallLossPct),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryStatCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MdvColor.OnSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
            color = valueColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun ResolverRuntimeCard(item: ResolverRuntimeItem) {
    val tierColors = tierBadgeColors(item.status, item.tier)
    val statusLabel = if (item.status == ResolverStatus.ACTIVE) {
        stringResource(R.string.resolvers_status_active)
    } else {
        stringResource(R.string.resolvers_status_standby)
    }
    val badgeText = "$statusLabel · ${item.tier}"

    MdvCardLow(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MdvSpace.S3)
        ) {
            // Header: Resolver endpoint + Domain + Status/Tier badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(tierColors.foreground, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(MdvSpace.S2))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.resolver,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                            color = MdvColor.OnSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.domain.isNotBlank()) {
                            Text(
                                text = item.domain,
                                style = MaterialTheme.typography.labelMedium,
                                color = MdvColor.OnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(MdvSpace.S2))
                Surface(
                    shape = RoundedCornerShape(MdvRadius.Sm),
                    color = tierColors.container,
                    border = BorderStroke(1.dp, tierColors.foreground.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = tierColors.foreground,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = MdvSpace.S2, vertical = MdvSpace.S1)
                    )
                }
            }

            Spacer(modifier = Modifier.height(MdvSpace.S2))
            HorizontalDivider(color = MdvColor.OutlineVariant.copy(alpha = 0.35f))
            Spacer(modifier = Modifier.height(MdvSpace.S2))

            // Row 1: Speed, Score, Avg RTT
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MdvSpace.S2)
            ) {
                MetricCell(
                    label = stringResource(R.string.resolvers_metric_speed),
                    value = RuntimeStatsParser.formatSpeed(item),
                    valueColor = MdvColor.PrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    label = stringResource(R.string.resolvers_metric_score),
                    value = RuntimeStatsParser.formatScore(item),
                    valueColor = tierColors.foreground,
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    label = stringResource(R.string.resolvers_metric_rtt),
                    value = RuntimeStatsParser.formatRtt(item.avgRttMs),
                    valueColor = MdvColor.OnSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(MdvSpace.S2))

            // Row 2: Loss %, Sent / Ack, Streams
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MdvSpace.S2)
            ) {
                MetricCell(
                    label = stringResource(R.string.resolvers_metric_loss),
                    value = RuntimeStatsParser.formatLossPercent(item.lossPercent),
                    valueColor = lossColor(item.lossPercent),
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    label = stringResource(R.string.resolvers_metric_packets),
                    value = "${item.sent} / ${item.acked}",
                    valueColor = MdvColor.OnSurface,
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    label = stringResource(R.string.resolvers_metric_streams),
                    value = item.activeStreams.toString(),
                    valueColor = MdvColor.Secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(MdvRadius.Sm),
        color = MdvColor.SurfaceHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = MdvSpace.S2, vertical = 6.dp)
                .semantics(mergeDescendants = true) {}
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MdvColor.OnSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = valueColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class TierBadgeColors(
    val foreground: Color,
    val container: Color
)

private fun tierBadgeColors(status: ResolverStatus, tier: String): TierBadgeColors {
    if (status == ResolverStatus.STANDBY) {
        return TierBadgeColors(
            foreground = MdvColor.LogWarn,
            container = MdvColor.LogWarnContainer.copy(alpha = 0.55f)
        )
    }
    return when (tier.lowercase()) {
        "excellent" -> TierBadgeColors(
            foreground = MdvColor.LogInfo,
            container = MdvColor.LogInfoContainer
        )
        "good" -> TierBadgeColors(
            foreground = MdvColor.PrimaryContainer,
            container = MdvColor.PrimaryContainer.copy(alpha = 0.16f)
        )
        "fair" -> TierBadgeColors(
            foreground = MdvColor.LogWarn,
            container = MdvColor.LogWarnContainer.copy(alpha = 0.6f)
        )
        else -> TierBadgeColors(
            foreground = MdvColor.Error,
            container = MdvColor.ErrorContainer.copy(alpha = 0.65f)
        )
    }
}

private fun lossColor(lossPercent: Double): Color = when {
    lossPercent >= 15.0 -> MdvColor.Error
    lossPercent >= 5.0 -> MdvColor.LogWarn
    else -> MdvColor.LogInfo
}
