package com.julesmeister.tipid.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Tipid header kit.
 *
 * Files in ui/components/header:
 * - TipidHeaderTokens    sizes, responsive width classes, motion
 * - TipidHeaderControls  icon buttons, back, pill, overflow dots, stepper
 * - TipidScreenHeaders   screen, context (period navigation), detail, sheet
 * - TipidHeroHeaders     artwork hero and inverse stat hero
 * - TipidHeaderGallery   every variant in phone and tablet previews
 *
 * Actions always share the title row. Phones keep the original title
 * sizes; only very narrow widths (under 300dp of content) step a title
 * down, and tablets (600dp and wider) step it up.
 */

object TipidHeaderDefaults {
    val ControlSize: Dp = 40.dp
    val ControlIconSize: Dp = 18.dp
    val ActionGap: Dp = 8.dp
    val TextGap: Dp = 2.dp
    val CompactBreakpoint: Dp = 300.dp
    val ExpandedBreakpoint: Dp = 600.dp
    const val PressScale: Float = 0.92f
    const val MotionMillis: Int = 200
}

enum class TipidHeaderSize { Display, Large, Medium, Small }

enum class TipidHeaderWidth { Compact, Regular, Expanded }

fun tipidHeaderWidthFor(maxWidth: Dp): TipidHeaderWidth =
    when {
        maxWidth < TipidHeaderDefaults.CompactBreakpoint -> TipidHeaderWidth.Compact
        maxWidth >= TipidHeaderDefaults.ExpandedBreakpoint -> TipidHeaderWidth.Expanded
        else -> TipidHeaderWidth.Regular
    }

@Composable
fun TipidHeaderSize.titleStyle(width: TipidHeaderWidth): TextStyle {
    val type = MaterialTheme.typography
    val steps = listOf(type.headlineLarge, type.headlineMedium, type.headlineSmall, type.titleLarge)
    val base = when (this) {
        TipidHeaderSize.Display -> 0
        TipidHeaderSize.Large -> 1
        TipidHeaderSize.Medium -> 2
        TipidHeaderSize.Small -> 3
    }
    val shift = when (width) {
        TipidHeaderWidth.Compact -> 1
        TipidHeaderWidth.Regular -> 0
        TipidHeaderWidth.Expanded -> -1
    }
    return steps[(base + shift).coerceIn(0, steps.lastIndex)]
}
