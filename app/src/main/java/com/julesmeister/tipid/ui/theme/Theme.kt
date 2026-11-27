package com.julesmeister.tipid.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val TipidLightColorScheme = lightColorScheme(
    primary = TipidInk,
    onPrimary = TipidCanvas,
    primaryContainer = TipidSurfaceMuted,
    onPrimaryContainer = TipidInk,

    secondary = TipidSage,
    onSecondary = Color.White,
    secondaryContainer = TipidSageSoft,
    onSecondaryContainer = Color(0xFF2B3328),

    tertiary = TipidClay,
    onTertiary = Color.White,
    tertiaryContainer = TipidClaySoft,
    onTertiaryContainer = Color(0xFF4A2214),

    error = TipidError,
    onError = Color.White,
    errorContainer = TipidErrorSoft,
    onErrorContainer = Color(0xFF4A120B),

    background = TipidCanvas,
    onBackground = TipidInk,

    surface = TipidSurface,
    onSurface = TipidInk,
    surfaceVariant = TipidSurfaceMuted,
    onSurfaceVariant = TipidInkSecondary,
    surfaceContainerLowest = TipidSurface,
    surfaceContainerLow = TipidCanvas,
    surfaceContainer = TipidSurfaceMuted,
    surfaceContainerHigh = TipidSurfaceStrong,
    surfaceContainerHighest = TipidOutline,

    outline = TipidOutline,
    outlineVariant = TipidOutlineVariant,

    inverseSurface = TipidInk,
    inverseOnSurface = TipidCanvas,
    inversePrimary = TipidSurfaceStrong,

    scrim = Color.Black
)

private val TipidDarkColorScheme = darkColorScheme(
    primary = TipidDarkInk,
    onPrimary = TipidDarkCanvas,
    primaryContainer = TipidDarkSurfaceMuted,
    onPrimaryContainer = TipidDarkInk,

    secondary = TipidDarkSage,
    onSecondary = Color(0xFF1E261C),
    secondaryContainer = Color(0xFF2C3429),
    onSecondaryContainer = Color(0xFFDCE4D5),

    tertiary = TipidDarkClay,
    onTertiary = Color(0xFF3A1709),
    tertiaryContainer = Color(0xFF55301F),
    onTertiaryContainer = Color(0xFFF7DACD),

    error = Color(0xFFF2B0A6),
    onError = Color(0xFF5A1208),
    errorContainer = Color(0xFF7A2A1F),
    onErrorContainer = Color(0xFFFBDAD4),

    background = TipidDarkCanvas,
    onBackground = TipidDarkInk,

    surface = TipidDarkSurface,
    onSurface = TipidDarkInk,
    surfaceVariant = TipidDarkSurfaceMuted,
    onSurfaceVariant = TipidDarkInkSecondary,
    surfaceContainerLowest = TipidDarkCanvas,
    surfaceContainerLow = TipidDarkSurface,
    surfaceContainer = TipidDarkSurfaceMuted,
    surfaceContainerHigh = TipidDarkSurfaceStrong,
    surfaceContainerHighest = TipidDarkOutline,

    outline = TipidDarkOutline,
    outlineVariant = TipidDarkOutlineVariant,

    inverseSurface = TipidDarkInk,
    inverseOnSurface = TipidDarkCanvas,
    inversePrimary = TipidInk,

    scrim = Color.Black
)

@Composable
fun TipidTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TipidDarkColorScheme else TipidLightColorScheme

    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalTipidSpacing provides TipidSpacing()
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TipidTypography,
            shapes = TipidShapes,
            content = content
        )
    }
}

object TipidThemeTokens {

    val spacing: TipidSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalTipidSpacing.current
}
