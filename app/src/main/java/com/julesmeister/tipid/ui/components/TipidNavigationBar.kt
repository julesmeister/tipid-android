package com.julesmeister.tipid.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.icons.TipidIcons
import com.julesmeister.tipid.ui.theme.TipidThemeTokens

@Immutable
data class TipidNavItem(
    val key: String,
    val label: String,
    val icon: ImageVector
)

/*
 * Monochrome floating pill: ink surface, a faint tinted circle behind the
 * selected destination, and a paper-colored Add action. No drop shadow.
 */
@Composable
fun TipidFloatingNavigationBar(
    items: List<TipidNavItem>,
    selectedKey: String?,
    onItemSelected: (TipidNavItem) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    addLabel: String = "Add"
) {
    val leadingItems = items.take(items.size / 2)
    val trailingItems = items.drop(items.size / 2)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(
                horizontal = TipidThemeTokens.spacing.screenHorizontal,
                vertical = TipidThemeTokens.spacing.small
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = TipidThemeTokens.spacing.extraSmall),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                leadingItems.forEach { item ->
                    TipidNavButton(
                        item = item,
                        selected = item.key == selectedKey,
                        onClick = { onItemSelected(item) }
                    )
                }

                TipidNavAddButton(label = addLabel, onClick = onAddClick)

                trailingItems.forEach { item ->
                    TipidNavButton(
                        item = item,
                        selected = item.key == selectedKey,
                        onClick = { onItemSelected(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TipidNavButton(
    item: TipidNavItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val onInverse = MaterialTheme.colorScheme.inverseOnSurface

    val containerColor by animateColorAsState(
        targetValue = if (selected) onInverse.copy(alpha = 0.14f) else Color.Transparent,
        label = "tipidNavContainer"
    )

    val iconColor by animateColorAsState(
        targetValue = if (selected) onInverse else onInverse.copy(alpha = 0.55f),
        label = "tipidNavIcon"
    )

    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(containerColor)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = item.label },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun TipidNavAddButton(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.background)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = TipidIcons.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(22.dp)
        )
    }
}
