package com.julesmeister.tipid.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
fun TipidListFilterBar(
    options: List<String>,
    selected: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    counts: Map<String, Int> = emptyMap()
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { option ->
            TipidListFilterPill(
                label = option,
                count = counts[option],
                selected = option == selected,
                onClick = { onSelect(option) }
            )
        }
    }
}

@Composable
private fun TipidListFilterPill(
    label: String,
    count: Int?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (selected) colors.onBackground else colors.surfaceContainer,
        animationSpec = tween(180),
        label = "tipidFilterPillContainer"
    )
    val ink by animateColorAsState(
        targetValue = if (selected) colors.background else colors.onSurface,
        animationSpec = tween(180),
        label = "tipidFilterPillInk"
    )

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1)
        if (count != null) {
            Text(text = count.toString(), style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.7f))
        }
    }
}

/** Segmented control that lets a screen switch between list, compact, grid, and card views. */
@Composable
fun TipidListViewSwitcher(
    selected: TipidListViewMode,
    onSelect: (TipidListViewMode) -> Unit,
    modifier: Modifier = Modifier,
    modes: List<TipidListViewMode> = TipidListViewMode.entries
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(colors.surfaceContainer)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        modes.forEach { mode ->
            val active = mode == selected
            val container by animateColorAsState(
                targetValue = if (active) colors.onBackground else Color.Transparent,
                animationSpec = tween(180),
                label = "tipidViewSwitchContainer"
            )
            val ink by animateColorAsState(
                targetValue = if (active) colors.background else colors.onSurfaceVariant,
                animationSpec = tween(180),
                label = "tipidViewSwitchInk"
            )
            Text(
                text = mode.label,
                style = MaterialTheme.typography.labelMedium,
                color = ink,
                maxLines = 1,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(container)
                    .clickable(role = Role.Tab) { onSelect(mode) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}
