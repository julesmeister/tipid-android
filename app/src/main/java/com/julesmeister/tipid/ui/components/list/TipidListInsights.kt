package com.julesmeister.tipid.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.abs

data class TipidStat(
    val label: String,
    val value: String,
    val caption: String? = null,
    val tone: TipidListTone = TipidListTone.Neutral,
    val trend: Float? = null
)

@Composable
fun TipidTimelineItem(
    title: String,
    modifier: Modifier = Modifier,
    time: String? = null,
    supporting: String? = null,
    tone: TipidListTone = TipidListTone.Neutral,
    isFirst: Boolean = false,
    isLast: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outlineVariant
    val dot = if (tone == TipidListTone.Neutral) colors.onBackground else tone.toneColor()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .width(16.dp)
                .fillMaxHeight()
        ) {
            if (!isFirst) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .width(2.dp)
                        .height(10.dp)
                        .background(line)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dot)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 20.dp)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(line)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp, bottom = if (isLast) 0.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (!time.isNullOrBlank()) {
                TipidEyebrow(text = time)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!supporting.isNullOrBlank()) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        trailing?.invoke()
    }
}

@Composable
fun TipidListProgressItem(
    title: String,
    progress: Float,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    value: String? = null,
    tone: TipidListTone = TipidListTone.Neutral,
    showDivider: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(420),
        label = "tipidListProgress"
    )
    val barColor = if (tone == TipidListTone.Neutral) colors.onBackground else tone.toneColor()

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = TipidListDefaults.RowHorizontalPadding,
                    vertical = TipidListDefaults.ComfortableVerticalPadding
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!supporting.isNullOrBlank()) {
                        Text(
                            text = supporting,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!value.isNullOrBlank()) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (tone == TipidListTone.Neutral) colors.onSurface else tone.toneColor()
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceContainer)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animated)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(barColor)
                )
            }
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = TipidListDefaults.RowHorizontalPadding),
                thickness = 1.dp,
                color = colors.outlineVariant
            )
        }
    }
}

@Composable
fun TipidSummaryStrip(
    metrics: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val container = if (emphasized) colors.inverseSurface else colors.surfaceContainer
    val ink = if (emphasized) colors.inverseOnSurface else colors.onSurface
    val soft = if (emphasized) colors.inverseOnSurface.copy(alpha = 0.65f) else colors.onSurfaceVariant
    val rule = if (emphasized) colors.inverseOnSurface.copy(alpha = 0.15f) else colors.outlineVariant

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = container
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            metrics.forEachIndexed { index, metric ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(text = metric.first, style = MaterialTheme.typography.titleMedium, color = ink, maxLines = 1)
                    Text(text = metric.second, style = MaterialTheme.typography.labelSmall, color = soft, maxLines = 1)
                }
                if (index < metrics.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(28.dp)
                            .background(rule)
                    )
                }
            }
        }
    }
}

@Composable
fun TipidStatTile(
    stat: TipidStat,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val valueColor = if (stat.tone == TipidListTone.Neutral) colors.onSurface else stat.tone.toneColor()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TipidEyebrow(text = stat.label)
            Text(
                text = stat.value,
                style = MaterialTheme.typography.headlineSmall,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                stat.trend?.let { trend ->
                    TipidListBadge(
                        text = (if (trend >= 0f) "\u25B2 " else "\u25BC ") +
                            String.format(Locale.US, "%.0f%%", abs(trend) * 100f),
                        tone = if (trend >= 0f) TipidListTone.Positive else TipidListTone.Critical
                    )
                }
                if (!stat.caption.isNullOrBlank()) {
                    Text(
                        text = stat.caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun TipidStatGrid(
    stats: List<TipidStat>,
    modifier: Modifier = Modifier,
    columns: Int = 2
) {
    TipidListGrid(items = stats, modifier = modifier, columns = columns) { stat ->
        TipidStatTile(stat = stat, modifier = Modifier.fillMaxHeight())
    }
}
