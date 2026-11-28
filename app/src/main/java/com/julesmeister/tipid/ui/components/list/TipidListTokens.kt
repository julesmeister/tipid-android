package com.julesmeister.tipid.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Tipid list kit: tokens.
 *
 * Files in ui/components/list:
 * - TipidListTokens      spacing, density, tones, surfaces, view modes
 * - TipidListContainers  section headers, groups (collapsible), date dividers
 * - TipidListItems       standard, expandable, and key-value rows
 * - TipidListSlots       leading/trailing helpers, checks, rings, avatar stacks
 * - TipidListFilters     filter pills and the view-mode switcher
 * - TipidListStates      empty and loading states
 * - TipidListLayouts     tiles, grids, carousels, media cards, collections
 * - TipidListInsights    timelines, progress, summaries, stat tiles
 * - TipidListGallery     every pattern in one preview
 */

object TipidListDefaults {
    val RowHorizontalPadding: Dp = 14.dp
    val ComfortableVerticalPadding: Dp = 12.dp
    val CompactVerticalPadding: Dp = 8.dp
    val ComfortableMinHeight: Dp = 56.dp
    val CompactMinHeight: Dp = 44.dp
    val LeadingSize: Dp = 36.dp
    val ContentGap: Dp = 12.dp
    val GroupGap: Dp = 8.dp
    val TileGap: Dp = 10.dp
    val AccentBarWidth: Dp = 3.dp
}

enum class TipidListDensity { Comfortable, Compact }

enum class TipidListTone { Neutral, Accent, Positive, Warning, Critical }

enum class TipidListSurface { Outlined, Filled, Plain }

enum class TipidListViewMode(val label: String) {
    Rows("List"),
    Compact("Compact"),
    Grid("Grid"),
    Cards("Cards")
}

@Composable
fun TipidListTone.toneColor(): Color =
    when (this) {
        TipidListTone.Neutral -> MaterialTheme.colorScheme.onSurfaceVariant
        TipidListTone.Accent -> MaterialTheme.colorScheme.primary
        TipidListTone.Positive -> Color(0xFF78966D)
        TipidListTone.Warning -> Color(0xFFB89B61)
        TipidListTone.Critical -> Color(0xFFB87968)
    }

@Composable
fun TipidListTone.toneContainer(): Color =
    if (this == TipidListTone.Neutral) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        toneColor().copy(alpha = 0.16f)
    }

@Composable
fun TipidListTone.toneInk(): Color =
    if (this == TipidListTone.Neutral) {
        MaterialTheme.colorScheme.onSurface
    } else {
        toneColor()
    }
