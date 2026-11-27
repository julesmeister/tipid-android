package com.julesmeister.tipid.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Tipid spacing contract:
 *
 *  4dp  micro relationship
 *  8dp  closely related elements
 * 12dp  compact internal spacing
 * 16dp  normal control and content spacing
 * 20dp  screen horizontal gutter
 * 24dp  section spacing
 * 32dp  major editorial separation
 * 40dp  exceptional page separation
 */
@Immutable
data class TipidSpacing(
    val micro: Dp = 4.dp,
    val extraSmall: Dp = 8.dp,
    val small: Dp = 12.dp,
    val medium: Dp = 16.dp,
    val screenHorizontal: Dp = 20.dp,
    val large: Dp = 24.dp,
    val extraLarge: Dp = 32.dp,
    val section: Dp = 40.dp
)

internal val LocalTipidSpacing =
    staticCompositionLocalOf {
        TipidSpacing()
    }
