package com.julesmeister.tipid.feature.planner

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.icons.TipidIcons

/** Two quiet round icons: Copy the AI prompt, Paste the AI meal plan. */
@Composable
internal fun CalendarAiControls(
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CalendarAiButton(
            icon = TipidIcons.Copy,
            description = "Copy on-hand ingredients as an AI prompt",
            size = size,
            onClick = onCopy
        )
        CalendarAiButton(
            icon = TipidIcons.Paste,
            description = "Paste an AI meal plan",
            size = size,
            onClick = onPaste
        )
    }
}

/** Compact controls for the eyebrow row of the Calendar header (Week view). */
internal fun calendarAiBadge(onCopy: () -> Unit, onPaste: () -> Unit): @Composable () -> Unit = {
    CalendarAiControls(onCopy = onCopy, onPaste = onPaste, size = 28.dp)
}

@Composable
private fun CalendarAiButton(
    icon: ImageVector,
    description: String,
    size: Dp,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, 0.9f)
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(size / 2)
        )
    }
}
