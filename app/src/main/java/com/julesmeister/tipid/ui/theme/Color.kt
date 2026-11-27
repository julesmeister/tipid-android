package com.julesmeister.tipid.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * Tipid editorial palette.
 *
 * Warm paper canvas, near-black ink as the primary accent, and two muted
 * earth tones (sage and clay) used sparingly for status and emphasis.
 * Artwork and photography carry color; the interface stays quiet.
 */

// Light neutrals
val TipidCanvas = Color(0xFFF6F4EF)
val TipidSurface = Color(0xFFFFFFFF)
val TipidSurfaceMuted = Color(0xFFEFECE6)
val TipidSurfaceStrong = Color(0xFFE6E2DA)
val TipidOutline = Color(0xFFDCD7CE)
val TipidOutlineVariant = Color(0xFFEAE6DF)

// Ink
val TipidInk = Color(0xFF1A1A18)
val TipidInkSecondary = Color(0xFF63605A)
val TipidInkMuted = Color(0xFF8F8B84)

// Earth accents
val TipidSage = Color(0xFF5E6B5A)
val TipidSageSoft = Color(0xFFE7EAE2)
val TipidClay = Color(0xFFB5654A)
val TipidClaySoft = Color(0xFFF4E3DA)
val TipidOchre = Color(0xFFA8823A)
val TipidOchreSoft = Color(0xFFF3EAD5)
val TipidError = Color(0xFFA33A2E)
val TipidErrorSoft = Color(0xFFF6DCD7)

// Dark theme
val TipidDarkCanvas = Color(0xFF121211)
val TipidDarkSurface = Color(0xFF1B1B19)
val TipidDarkSurfaceMuted = Color(0xFF242421)
val TipidDarkSurfaceStrong = Color(0xFF2E2E2A)
val TipidDarkOutline = Color(0xFF48463F)
val TipidDarkOutlineVariant = Color(0xFF34332E)
val TipidDarkInk = Color(0xFFEEEBE4)
val TipidDarkInkSecondary = Color(0xFFB9B5AC)
val TipidDarkSage = Color(0xFFA9B8A2)
val TipidDarkClay = Color(0xFFE3A188)

// Legacy aliases kept so older code keeps compiling.
val TipidGreen = TipidInk
val TipidGreenDark = TipidInk
val TipidGreenSoft = TipidSurfaceMuted
val TipidGreenOnSoft = TipidInk
val TipidAmber = TipidClay
val TipidAmberSoft = TipidClaySoft
val TipidRed = TipidError
val TipidRedSoft = TipidErrorSoft
