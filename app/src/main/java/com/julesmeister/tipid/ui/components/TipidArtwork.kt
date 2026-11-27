package com.julesmeister.tipid.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.abs

@Immutable
private data class ArtworkPalette(
    val base: Color,
    val wash: Color,
    val shapeA: Color,
    val shapeB: Color,
    val line: Color
)

private val ArtworkPalettes = listOf(
    // Oat
    ArtworkPalette(
        base = Color(0xFFEFE9DF),
        wash = Color(0xFFE3DACB),
        shapeA = Color(0xFFD9CBB5),
        shapeB = Color(0xFFC9B79A),
        line = Color(0xFFB8A88E)
    ),
    // Sage
    ArtworkPalette(
        base = Color(0xFFE9ECE4),
        wash = Color(0xFFDCE2D5),
        shapeA = Color(0xFFC8D1BE),
        shapeB = Color(0xFFAFBCA4),
        line = Color(0xFF9DAA92)
    ),
    // Clay
    ArtworkPalette(
        base = Color(0xFFF2E6DE),
        wash = Color(0xFFE8D5C8),
        shapeA = Color(0xFFDDBFAD),
        shapeB = Color(0xFFCFA48C),
        line = Color(0xFFBF957D)
    ),
    // Ochre
    ArtworkPalette(
        base = Color(0xFFF1EADB),
        wash = Color(0xFFE6DABF),
        shapeA = Color(0xFFD9C79E),
        shapeB = Color(0xFFC8AF7A),
        line = Color(0xFFB9A06B)
    )
)

/*
 * Quiet, deterministic abstract artwork used wherever a photo is not yet
 * available: a soft tonal wash, two overlapping forms suggesting plates or
 * produce, a fine outline ring, and small editorial rule marks.
 * Always light-toned, so overlaid text uses dark ink in both themes.
 */
@Composable
fun TipidArtwork(
    modifier: Modifier = Modifier,
    seed: Int = 0
) {
    val variant = abs(seed) % ArtworkPalettes.size
    val palette = ArtworkPalettes[variant]
    val shift = if (variant % 2 == 0) 0f else 0.08f

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(palette.base, palette.wash),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        )

        val unit = size.minDimension
        val primaryCenter = Offset(size.width * (0.76f - shift), size.height * (0.30f + shift))
        val secondaryCenter = Offset(size.width * (0.58f + shift), size.height * 0.74f)

        drawCircle(
            color = palette.shapeA.copy(alpha = 0.70f),
            radius = unit * 0.42f,
            center = primaryCenter
        )

        drawCircle(
            color = palette.shapeB.copy(alpha = 0.55f),
            radius = unit * 0.26f,
            center = secondaryCenter
        )

        drawCircle(
            color = palette.line.copy(alpha = 0.75f),
            radius = unit * 0.50f,
            center = primaryCenter,
            style = Stroke(width = 1.dp.toPx())
        )

        val ruleStart = size.width * 0.08f
        val ruleY = size.height * 0.14f
        val strokeWidth = 1.5.dp.toPx()

        drawLine(
            color = palette.line,
            start = Offset(ruleStart, ruleY),
            end = Offset(ruleStart + unit * 0.14f, ruleY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )

        drawLine(
            color = palette.line.copy(alpha = 0.6f),
            start = Offset(ruleStart, ruleY + 6.dp.toPx()),
            end = Offset(ruleStart + unit * 0.08f, ruleY + 6.dp.toPx()),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}
