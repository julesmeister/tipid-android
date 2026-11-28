package com.julesmeister.tipid.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale

// Artwork is always light-toned, so overlay text uses fixed ink in both themes.
private val HeroInk = Color(0xFF1A1A18)
private val HeroInkSoft = Color(0xFF4A4740)

/** Editorial artwork header for landing views, features, and empty states. */
@Composable
fun TipidHeroHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    supporting: String? = null,
    seed: Int = title.hashCode(),
    trailing: (@Composable () -> Unit)? = null,
    bottom: (@Composable RowScope.() -> Unit)? = null
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val width = tipidHeaderWidthFor(maxWidth)
        val heroHeight = when (width) {
            TipidHeaderWidth.Compact -> 148.dp
            TipidHeaderWidth.Regular -> 176.dp
            TipidHeaderWidth.Expanded -> 220.dp
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight)
                .clip(MaterialTheme.shapes.extraLarge)
        ) {
            TipidArtwork(modifier = Modifier.fillMaxSize(), seed = seed)

            if (trailing != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    trailing()
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!eyebrow.isNullOrBlank()) {
                    Text(
                        text = eyebrow.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        color = HeroInkSoft
                    )
                }
                Text(
                    text = title,
                    style = TipidHeaderSize.Large.titleStyle(width),
                    color = HeroInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!supporting.isNullOrBlank()) {
                    Text(
                        text = supporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = HeroInkSoft,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (bottom != null) {
                    Row(
                        modifier = Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = bottom
                    )
                }
            }
        }
    }
}

/** Dark statement header: one headline figure plus supporting stats. */
@Composable
fun TipidInverseHeader(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    stats: List<Pair<String, String>> = emptyList(),
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val ink = colors.inverseOnSurface

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val width = tipidHeaderWidthFor(maxWidth)
        val perRow = if (width == TipidHeaderWidth.Compact) 2 else stats.size.coerceAtLeast(1)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.inverseSurface,
            contentColor = ink
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 48.dp, y = (-56).dp)
                        .size(180.dp)
                        .clip(CircleShape)
                        .background(ink.copy(alpha = 0.06f))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 16.dp, y = 36.dp)
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(ink.copy(alpha = 0.05f))
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = label.uppercase(Locale.US),
                                style = MaterialTheme.typography.labelSmall,
                                color = ink.copy(alpha = 0.6f)
                            )
                            Text(
                                text = value,
                                style = TipidHeaderSize.Display.titleStyle(width),
                                color = ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!supporting.isNullOrBlank()) {
                                Text(
                                    text = supporting,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ink.copy(alpha = 0.7f)
                                )
                            }
                        }
                        trailing?.invoke()
                    }

                    if (stats.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(ink.copy(alpha = 0.12f))
                        )
                        stats.chunked(perRow).forEach { rowStats ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowStats.forEach { stat ->
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = stat.first.uppercase(Locale.US),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ink.copy(alpha = 0.55f),
                                            maxLines = 1
                                        )
                                        Text(
                                            text = stat.second,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                repeat(perRow - rowStats.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
