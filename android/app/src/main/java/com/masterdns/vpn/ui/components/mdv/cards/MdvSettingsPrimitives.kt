package com.masterdns.vpn.ui.components.mdv.cards

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import com.masterdns.vpn.R
import com.masterdns.vpn.ui.theme.MdvColor
import com.masterdns.vpn.ui.theme.MdvSpace

@Composable
fun MdvSectionCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val expandedState = stringResource(if (expanded) R.string.a11y_expanded else R.string.a11y_collapsed)
    Card(
        onClick = onToggle,
        modifier = modifier
            .fillMaxWidth()
            .semantics { stateDescription = expandedState },
        colors = CardDefaults.cardColors(containerColor = MdvColor.SurfaceHigh)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MdvSpace.S3, vertical = MdvSpace.S2),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MdvColor.PrimaryContainer,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            Text(
                text = if (expanded) {
                    stringResource(R.string.action_hide)
                } else {
                    stringResource(R.string.action_show)
                },
                color = MdvColor.Primary,
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
    }
}

@Composable
fun MdvSettingFieldCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MdvColor.SurfaceHigh)
    ) {
        Column(modifier = Modifier.padding(MdvSpace.S3)) {
            content()
            HorizontalDivider(
                modifier = Modifier.padding(top = MdvSpace.S2),
                color = MdvColor.OutlineVariant.copy(alpha = 0.3f)
            )
        }
    }
}
