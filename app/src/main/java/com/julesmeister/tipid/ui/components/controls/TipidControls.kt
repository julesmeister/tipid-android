package com.julesmeister.tipid.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Tipid shared controls: switch, segmented tabs, and compact chips.
 * One look everywhere, no reliance on Material defaults that can go
 * brown or lose the thumb in some theme and disabled states.
 */

/** Toggle with an always-visible thumb, a bordered off track, and a springy slide. */
@Composable
fun TipidSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: TipidListTone = TipidListTone.Neutral
) {
    val colors = MaterialTheme.colorScheme
    val accent = if (tone == TipidListTone.Neutral) colors.onBackground else tone.toneColor()
    val track by animateColorAsState(
        targetValue = if (checked) accent else colors.surfaceContainerHighest,
        animationSpec = tween(180),
        label = "tipidSwitchTrack"
    )
    val stroke by animateColorAsState(
        targetValue = if (checked) accent else colors.outline.copy(alpha = 0.45f),
        animationSpec = tween(180),
        label = "tipidSwitchStroke"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) colors.background else Color.White,
        animationSpec = tween(180),
        label = "tipidSwitchThumbColor"
    )
    val thumbX by animateDpAsState(
        targetValue = if (checked) 22.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "tipidSwitchThumbX"
    )
    val thumbSize by animateDpAsState(
        targetValue = if (checked) 20.dp else 18.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "tipidSwitchThumbSize"
    )

    Box(
        modifier = modifier
            .size(width = 46.dp, height = 26.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .clip(CircleShape)
            .background(track)
            .border(1.dp, stroke, CircleShape)
            .then(
                if (onCheckedChange != null) {
                    Modifier.toggleable(
                        value = checked,
                        enabled = enabled,
                        role = Role.Switch,
                        onValueChange = onCheckedChange
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbX)
                .size(thumbSize)
                .shadow(elevation = if (checked) 2.dp else 1.5.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

/**
 * Segmented tabs with a raised sliding indicator. Fills the width by
 * default; pass tabWidth for a compact fixed-size control inside a row.
 */
@Composable
fun TipidTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    counts: List<Int?> = emptyList(),
    tabWidth: Dp? = null
) {
    if (tabs.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val safe = selectedIndex.coerceIn(0, tabs.lastIndex)
    val sized = if (tabWidth != null) {
        modifier.width(tabWidth * tabs.size + 8.dp)
    } else {
        modifier.fillMaxWidth()
    }

    BoxWithConstraints(
        modifier = sized
            .height(38.dp)
            .clip(CircleShape)
            .background(colors.surfaceContainer)
            .padding(4.dp)
    ) {
        val itemWidth = maxWidth / tabs.size
        val indicatorX by animateDpAsState(
            targetValue = itemWidth * safe,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
            label = "tipidTabsIndicator"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorX)
                .width(itemWidth)
                .fillMaxHeight()
                .shadow(elevation = 1.5.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(colors.surface)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            tabs.forEachIndexed { index, label ->
                val active = index == safe
                val ink by animateColorAsState(
                    targetValue = if (active) colors.onSurface else colors.onSurfaceVariant,
                    animationSpec = tween(180),
                    label = "tipidTabInk"
                )
                Row(
                    modifier = Modifier
                        .width(itemWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .selectable(selected = active, role = Role.Tab, onClick = { onSelect(index) }),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val count = counts.getOrNull(index)
                    if (count != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ink.copy(alpha = 0.6f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

enum class TipidChipSize { Small, Medium }

/** Compact selectable chip. Outline when idle, filled with a dot when selected. */
@Composable
fun TipidChip(
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    tone: TipidListTone = TipidListTone.Neutral,
    size: TipidChipSize = TipidChipSize.Small,
    count: Int? = null,
    dot: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val accent = if (tone == TipidListTone.Neutral) colors.onBackground else tone.toneColor()
    val container by animateColorAsState(
        targetValue = if (selected) accent else colors.surface,
        animationSpec = tween(160),
        label = "tipidChipContainer"
    )
    val ink by animateColorAsState(
        targetValue = if (selected) colors.background else colors.onSurface,
        animationSpec = tween(160),
        label = "tipidChipInk"
    )
    val stroke by animateColorAsState(
        targetValue = if (selected) accent else colors.outlineVariant,
        animationSpec = tween(160),
        label = "tipidChipStroke"
    )
    val small = size == TipidChipSize.Small

    Row(
        modifier = modifier
            .height(if (small) 28.dp else 34.dp)
            .clip(CircleShape)
            .background(container)
            .border(1.dp, stroke, CircleShape)
            .then(
                if (onClick != null) {
                    Modifier.selectable(selected = selected, role = Role.Checkbox, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = if (small) 10.dp else 14.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dot || selected) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (selected) ink else accent)
            )
        }
        Text(
            text = label,
            style = if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
            color = ink,
            maxLines = 1
        )
        if (count != null) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = ink.copy(alpha = 0.65f),
                maxLines = 1
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun TipidControlsPreview() {
    MaterialTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            var on by remember { mutableStateOf(true) }
            var tab by remember { mutableIntStateOf(0) }
            var chip by remember { mutableStateOf(setOf("Halal")) }
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TipidSwitch(checked = on, onCheckedChange = { on = it })
                    TipidSwitch(checked = !on, onCheckedChange = { on = !it }, tone = TipidListTone.Positive)
                    TipidSwitch(checked = false, onCheckedChange = null, enabled = false)
                }
                TipidTabs(
                    tabs = listOf("Products", "Stores", "Watch"),
                    selectedIndex = tab,
                    onSelect = { tab = it },
                    counts = listOf(12, 4, null)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Halal", "Low carb", "Quick").forEach { label ->
                        TipidChip(
                            label = label,
                            selected = label in chip,
                            onClick = { chip = if (label in chip) chip - label else chip + label },
                            tone = TipidListTone.Positive
                        )
                    }
                }
            }
        }
    }
}
