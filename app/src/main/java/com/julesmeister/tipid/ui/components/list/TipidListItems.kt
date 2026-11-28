package com.julesmeister.tipid.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TipidListItem(
    title: String,
    modifier: Modifier = Modifier,
    overline: String? = null,
    supporting: String? = null,
    value: String? = null,
    valueSupporting: String? = null,
    tone: TipidListTone = TipidListTone.Neutral,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    destructive: Boolean = false,
    density: TipidListDensity = TipidListDensity.Comfortable,
    showDivider: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    accent: TipidListTone? = null
) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        targetValue = if (selected) colors.surfaceContainer else Color.Transparent,
        animationSpec = tween(180),
        label = "tipidListItemBackground"
    )
    val compact = density == TipidListDensity.Compact
    val contentAlpha = if (enabled) 1f else 0.45f
    val interactive = onClick != null || onLongClick != null
    val titleColor = if (destructive) colors.error else colors.onSurface
    val valueColor = if (tone == TipidListTone.Neutral) colors.onSurface else tone.toneColor()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(
                    min = if (compact) {
                        TipidListDefaults.CompactMinHeight
                    } else {
                        TipidListDefaults.ComfortableMinHeight
                    }
                )
                .background(background)
                .then(
                    if (interactive) {
                        Modifier.combinedClickable(
                            enabled = enabled,
                            role = Role.Button,
                            onLongClick = onLongClick,
                            onClick = { onClick?.invoke() }
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(
                    horizontal = TipidListDefaults.RowHorizontalPadding,
                    vertical = if (compact) {
                        TipidListDefaults.CompactVerticalPadding
                    } else {
                        TipidListDefaults.ComfortableVerticalPadding
                    }
                )
                .graphicsLayer { alpha = contentAlpha },
            horizontalArrangement = Arrangement.spacedBy(TipidListDefaults.ContentGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (accent != null) {
                Box(
                    modifier = Modifier
                        .width(TipidListDefaults.AccentBarWidth)
                        .height(if (compact) 22.dp else 30.dp)
                        .clip(CircleShape)
                        .background(
                            if (accent == TipidListTone.Neutral) colors.outline else accent.toneColor()
                        )
                )
            }

            if (leading != null) {
                Box(
                    modifier = Modifier.size(TipidListDefaults.LeadingSize),
                    contentAlignment = Alignment.Center
                ) {
                    leading()
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (!overline.isNullOrBlank()) {
                    TipidEyebrow(text = overline)
                }

                Text(
                    text = title,
                    style = if (compact) {
                        MaterialTheme.typography.titleSmall
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    color = titleColor,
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

            if (!value.isNullOrBlank() || !valueSupporting.isNullOrBlank()) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (!value.isNullOrBlank()) {
                        Text(
                            text = value,
                            style = MaterialTheme.typography.labelLarge,
                            color = valueColor,
                            maxLines = 1
                        )
                    }

                    if (!valueSupporting.isNullOrBlank()) {
                        Text(
                            text = valueSupporting,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            trailing?.invoke()
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(
                    start = if (leading != null) {
                        TipidListDefaults.RowHorizontalPadding +
                            TipidListDefaults.LeadingSize +
                            TipidListDefaults.ContentGap
                    } else {
                        TipidListDefaults.RowHorizontalPadding
                    },
                    end = TipidListDefaults.RowHorizontalPadding
                ),
                thickness = 1.dp,
                color = colors.outlineVariant
            )
        }
    }
}

/** A row that reveals extra detail (ingredients, receipt lines, notes) in place. */
@Composable
fun TipidListExpandableItem(
    title: String,
    modifier: Modifier = Modifier,
    overline: String? = null,
    supporting: String? = null,
    value: String? = null,
    valueSupporting: String? = null,
    tone: TipidListTone = TipidListTone.Neutral,
    leading: (@Composable () -> Unit)? = null,
    initiallyExpanded: Boolean = false,
    showDivider: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    val rotation by animateFloatAsState(
        targetValue = if (expanded) -90f else 90f,
        animationSpec = tween(200),
        label = "tipidExpandableChevron"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        TipidListItem(
            title = title,
            overline = overline,
            supporting = supporting,
            value = value,
            valueSupporting = valueSupporting,
            tone = tone,
            leading = leading,
            trailing = { TipidListChevron(modifier = Modifier.rotate(rotation)) },
            selected = expanded,
            showDivider = showDivider && !expanded,
            onClick = { expanded = !expanded }
        )

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = fadeOut(tween(120)) + shrinkVertically(tween(180))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(
                        start = if (leading != null) {
                            TipidListDefaults.RowHorizontalPadding +
                                TipidListDefaults.LeadingSize +
                                TipidListDefaults.ContentGap
                        } else {
                            TipidListDefaults.RowHorizontalPadding
                        },
                        end = TipidListDefaults.RowHorizontalPadding,
                        bottom = 12.dp,
                        top = 2.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content
            )
        }

        if (expanded && showDivider) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/** Label on the left, value on the right; for summaries and receipts. */
@Composable
fun TipidListKeyValue(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    tone: TipidListTone = TipidListTone.Neutral,
    showDivider: Boolean = true
) {
    val colors = MaterialTheme.colorScheme

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .padding(horizontal = TipidListDefaults.RowHorizontalPadding, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = if (emphasized) {
                    MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                } else {
                    MaterialTheme.typography.labelLarge
                },
                color = if (tone == TipidListTone.Neutral) colors.onSurface else tone.toneColor(),
                maxLines = 1
            )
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
