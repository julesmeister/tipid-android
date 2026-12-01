package com.julesmeister.tipid.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.icons.TipidIcons
import java.util.Locale

@Composable
fun TipidListSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    subtitle: String? = null,
    expanded: Boolean? = null,
    onToggle: (() -> Unit)? = null
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded == false) 90f else -90f,
        animationSpec = tween(200),
        label = "tipidSectionChevron"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp)
            .then(
                if (onToggle != null) {
                    Modifier.clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClick = onToggle).padding(horizontal = 6.dp, vertical = 4.dp)
                } else {
                    Modifier
                }
            ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TipidEyebrow(text = title)
                if (count != null) {
                    TipidListCount(count = count)
                }
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        if (expanded != null) {
            Icon(
                imageVector = TipidIcons.ChevronRight,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(rotation)
            )
        }
    }
}

/** The surface every grouped list sits on. */
@Composable
fun TipidListCard(
    modifier: Modifier = Modifier,
    surface: TipidListSurface = TipidListSurface.Outlined,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = when (surface) {
            TipidListSurface.Outlined -> colors.surface
            TipidListSurface.Filled -> colors.surfaceContainer
            TipidListSurface.Plain -> Color.Transparent
        },
        border = if (surface == TipidListSurface.Outlined) {
            BorderStroke(1.dp, colors.outlineVariant)
        } else {
            null
        },
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = if (surface == TipidListSurface.Plain) 0.dp else 4.dp),
            content = content
        )
    }
}

@Composable
fun TipidListGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    count: Int? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    footer: String? = null,
    surface: TipidListSurface = TipidListSurface.Outlined,
    subtitle: String? = null,
    collapsible: Boolean = false,
    initiallyExpanded: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }

    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(TipidListDefaults.GroupGap)
        ) {
            TipidListCard(surface = surface, content = content)

            if (!footer.isNullOrBlank()) {
                Text(
                    text = footer,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TipidListDefaults.GroupGap)
    ) {
        if (title != null) {
            TipidListSectionHeader(
                title = title,
                count = count,
                actionLabel = actionLabel,
                onAction = onAction,
                subtitle = subtitle,
                expanded = if (collapsible) expanded else null,
                onToggle = if (collapsible) {
                    { expanded = !expanded }
                } else {
                    null
                }
            )
        }

        if (collapsible) {
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(180))
            ) {
                body()
            }
        } else {
            body()
        }
    }
}

/** A quiet date or section break inside long chronological lists. */
@Composable
fun TipidListDateDivider(
    label: String,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = colors.outlineVariant
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}
