package com.julesmeister.tipid.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * Single-line text that shrinks its font until it fits the available width
 * instead of truncating, then grows back when space returns. Size changes
 * animate so a Today pill or other action appearing feels smooth.
 */
@OptIn(ExperimentalTextApi::class)
@Composable
fun TipidAutoSizeText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    minFontSize: TextUnit = 16.sp
) {
    val measurer = rememberTextMeasurer()

    BoxWithConstraints(modifier = modifier) {
        val maxPx = constraints.maxWidth
        val base = if (style.fontSize.isSpecified) style.fontSize.value else 24f
        val min = minFontSize.value.coerceAtMost(base)

        val target = remember(text, style, maxPx) {
            if (maxPx == Constraints.Infinity) {
                base
            } else {
                var fitted = base
                while (fitted > min) {
                    val result = measurer.measure(
                        text = text,
                        style = style.copy(fontSize = fitted.sp),
                        maxLines = 1,
                        softWrap = false
                    )
                    if (result.size.width <= maxPx) break
                    fitted = (fitted - 1f).coerceAtLeast(min)
                }
                fitted
            }
        }

        val animated by animateFloatAsState(
            targetValue = target,
            animationSpec = tween(180),
            label = "tipidAutoSize"
        )
        val ratio = animated / base
        val line = if (style.lineHeight.isSp) (style.lineHeight.value * ratio).sp else style.lineHeight

        Text(
            text = text,
            style = style.copy(fontSize = animated.sp, lineHeight = line),
            color = color,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Eyebrow with a small accent dot, used by every Tipid header. */
@Composable
fun TipidHeaderEyebrow(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = Color.Unspecified
) {
    val dot = if (accent == Color.Unspecified) MaterialTheme.colorScheme.primary else accent

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dot)
        )
        TipidEyebrow(text = text)
    }
}

/** Quiet metadata capsule for header context such as status or counts. */
@Composable
fun TipidHeaderChip(
    text: String,
    modifier: Modifier = Modifier,
    dot: Color? = null
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(colors.surfaceContainer)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dot != null) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dot)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant,
            maxLines = 1
        )
    }
}
