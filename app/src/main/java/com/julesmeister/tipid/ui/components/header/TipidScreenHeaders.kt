package com.julesmeister.tipid.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun HeaderText(
    value: String,
    animate: Boolean,
    content: @Composable (String) -> Unit
) {
    if (animate) {
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(animationSpec = tween(220), initialOffsetY = { it / 4 })) togetherWith
                    fadeOut(tween(120))
            },
            label = "tipidHeaderText"
        ) { current ->
            content(current)
        }
    } else {
        content(value)
    }
}

private fun tipidDirectionalSlide(direction: Int): ContentTransform {
    val sign = if (direction >= 0) 1 else -1
    return (slideInHorizontally(animationSpec = tween(260), initialOffsetX = { it * sign / 4 }) + fadeIn(tween(260))) togetherWith
        (slideOutHorizontally(animationSpec = tween(200), targetOffsetX = { -it * sign / 4 }) + fadeOut(tween(160)))
}

/**
 * The base header. Accent-dot eyebrow, auto-fitting title, supporting
 * line, optional chips, and actions that always stay on the title row.
 * A very faint glow and ring sit behind the action corner for depth.
 */
@Composable
fun TipidScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    supporting: String? = null,
    size: TipidHeaderSize = TipidHeaderSize.Large,
    leading: (@Composable () -> Unit)? = null,
    badge: (@Composable () -> Unit)? = null,
    titleContent: (@Composable (TextStyle) -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    below: (@Composable ColumnScope.() -> Unit)? = null,
    animateText: Boolean = true,
    stackActionsWhenCompact: Boolean = false,
    chips: List<String> = emptyList(),
    decorated: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val glow = colors.primary

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (decorated) {
                    Modifier.drawBehind {
                        val corner = Offset(this.size.width - 26.dp.toPx(), 4.dp.toPx())
                        drawCircle(
                            color = glow.copy(alpha = 0.005f),
                            radius = 76.dp.toPx(),
                            center = corner
                        )
                        drawCircle(
                            color = glow.copy(alpha = 0.015f),
                            radius = 48.dp.toPx(),
                            center = corner,
                            style = Stroke(width = 0.75.dp.toPx())
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        val width = tipidHeaderWidthFor(maxWidth)
        val style = size.titleStyle(width)
        val stack = stackActionsWhenCompact && actions != null && width == TipidHeaderWidth.Compact

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(TipidHeaderDefaults.ActionGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leading != null) {
                    leading()
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(TipidHeaderDefaults.TextGap)
                ) {
                    if (!eyebrow.isNullOrBlank() || badge != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!eyebrow.isNullOrBlank()) {
                                HeaderText(eyebrow, animateText) { TipidHeaderEyebrow(text = it) }
                            }
                            badge?.invoke()
                        }
                    }

                    if (titleContent != null) {
                        titleContent(style)
                    } else {
                        HeaderText(title, animateText) {
                            TipidAutoSizeText(
                                text = it,
                                style = style,
                                color = colors.onBackground,
                                minFontSize = 18.sp
                            )
                        }
                    }

                    if (!supporting.isNullOrBlank()) {
                        HeaderText(supporting, animateText) {
                            Text(
                                text = it,
                                style = if (width == TipidHeaderWidth.Expanded) {
                                    MaterialTheme.typography.bodyMedium
                                } else {
                                    MaterialTheme.typography.bodySmall
                                },
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (chips.isNotEmpty()) {
                        Row(
                            modifier = Modifier.padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            chips.forEach { TipidHeaderChip(text = it) }
                        }
                    }
                }

                if (actions != null && !stack) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(TipidHeaderDefaults.ActionGap),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions
                    )
                }
            }

            if (actions != null && stack) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(TipidHeaderDefaults.ActionGap, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions
                )
            }

            below?.invoke(this)
        }
    }
}

/**
 * Header for paged context such as days, weeks, months, or statements.
 * The title shrinks smoothly when the reset pill appears instead of
 * truncating, and the stepper is a single segmented capsule.
 */
@Composable
fun TipidContextHeader(
    title: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    supporting: String? = null,
    direction: Int = 1,
    showReset: Boolean = false,
    resetLabel: String = "Today",
    onReset: () -> Unit = {},
    size: TipidHeaderSize = TipidHeaderSize.Display,
    titleStyleOverride: TextStyle? = null,
    titleTransition: (AnimatedContentTransitionScope<String>.() -> ContentTransform)? = null,
    badge: (@Composable () -> Unit)? = null,
    below: (@Composable ColumnScope.() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    val transition: AnimatedContentTransitionScope<String>.() -> ContentTransform =
        titleTransition ?: { tipidDirectionalSlide(direction) }

    TipidScreenHeader(
        title = title,
        modifier = modifier,
        eyebrow = eyebrow,
        supporting = supporting,
        size = size,
        below = below,
        badge = badge,
        animateText = false,
        titleContent = { style ->
            AnimatedContent(
                targetState = title,
                transitionSpec = transition,
                label = "tipidContextTitle"
            ) { current ->
                TipidAutoSizeText(
                    text = current,
                    style = titleStyleOverride ?: style,
                    color = colors.onBackground,
                    minFontSize = 20.sp
                )
            }
        },
        actions = {
            AnimatedVisibility(
                visible = showReset,
                enter = fadeIn(tween(200)) + scaleIn(animationSpec = tween(200), initialScale = 0.85f),
                exit = fadeOut(tween(140)) + scaleOut(animationSpec = tween(140), targetScale = 0.85f)
            ) {
                TipidHeaderPill(text = resetLabel, onClick = onReset)
            }
            TipidHeaderStepper(onPrevious = onPrevious, onNext = onNext)
        }
    )
}

/** Header for drill-in screens: back control, title, optional actions. */
@Composable
fun TipidDetailHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    supporting: String? = null,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    TipidScreenHeader(
        title = title,
        modifier = modifier,
        eyebrow = eyebrow,
        supporting = supporting,
        size = TipidHeaderSize.Medium,
        leading = { TipidHeaderBackButton(onClick = onBack) },
        actions = actions,
        animateText = false,
        decorated = false
    )
}

/** Header for bottom sheets: eyebrow, title, and a quiet dismiss pill. */
@Composable
fun TipidSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    supporting: String? = null,
    actionLabel: String? = "Cancel",
    onAction: (() -> Unit)? = null
) {
    val sheetActions: (@Composable RowScope.() -> Unit)? =
        if (actionLabel != null && onAction != null) {
            { TipidHeaderPill(text = actionLabel, onClick = onAction, emphasized = false) }
        } else {
            null
        }

    TipidScreenHeader(
        title = title,
        modifier = modifier,
        eyebrow = eyebrow,
        supporting = supporting,
        size = TipidHeaderSize.Medium,
        actions = sheetActions,
        animateText = false,
        decorated = false
    )
}
