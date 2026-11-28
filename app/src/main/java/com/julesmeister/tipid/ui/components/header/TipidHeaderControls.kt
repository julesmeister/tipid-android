package com.julesmeister.tipid.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.icons.TipidIcons

@Composable
private fun rememberHeaderPressScale(source: MutableInteractionSource): Float {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) TipidHeaderDefaults.PressScale else 1f,
        animationSpec = tween(120),
        label = "tipidHeaderPress"
    )
    return scale
}

@Composable
fun TipidHeaderIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rotation: Float = 0f,
    emphasized: Boolean = false,
    enabled: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val scale = rememberHeaderPressScale(source)
    val container by animateColorAsState(
        targetValue = if (emphasized) colors.onBackground else colors.surfaceContainer,
        animationSpec = tween(TipidHeaderDefaults.MotionMillis),
        label = "tipidHeaderIconContainer"
    )
    val ink by animateColorAsState(
        targetValue = if (emphasized) colors.background else colors.onSurface,
        animationSpec = tween(TipidHeaderDefaults.MotionMillis),
        label = "tipidHeaderIconInk"
    )

    Box(
        modifier = modifier
            .size(TipidHeaderDefaults.ControlSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.4f
            }
            .clip(CircleShape)
            .background(container)
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                enabled = enabled,
                onClickLabel = description,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ink,
            modifier = Modifier
                .size(TipidHeaderDefaults.ControlIconSize)
                .graphicsLayer { rotationZ = rotation }
        )
    }
}

@Composable
fun TipidHeaderBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = "Back"
) {
    TipidHeaderIconButton(
        icon = TipidIcons.ChevronRight,
        description = description,
        onClick = onClick,
        modifier = modifier,
        rotation = 180f
    )
}

@Composable
fun TipidHeaderPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val colors = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val scale = rememberHeaderPressScale(source)
    val container by animateColorAsState(
        targetValue = if (emphasized) colors.onBackground else colors.surfaceContainer,
        animationSpec = tween(TipidHeaderDefaults.MotionMillis),
        label = "tipidHeaderPillContainer"
    )
    val ink by animateColorAsState(
        targetValue = if (emphasized) colors.background else colors.onSurface,
        animationSpec = tween(TipidHeaderDefaults.MotionMillis),
        label = "tipidHeaderPillInk"
    )

    Row(
        modifier = modifier
            .height(36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(container)
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = if (leadingIcon != null) 12.dp else 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = ink,
            maxLines = 1
        )
    }
}

/** Vertical three-dot overflow trigger that inverts while its menu is open. */
@Composable
fun TipidHeaderMenuButton(
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = "More options"
) {
    val colors = MaterialTheme.colorScheme
    val source = remember { MutableInteractionSource() }
    val scale = rememberHeaderPressScale(source)
    val container by animateColorAsState(
        targetValue = if (expanded) colors.onBackground else colors.surfaceContainer,
        animationSpec = tween(TipidHeaderDefaults.MotionMillis),
        label = "tipidHeaderMenuContainer"
    )
    val ink by animateColorAsState(
        targetValue = if (expanded) colors.background else colors.onSurface,
        animationSpec = tween(TipidHeaderDefaults.MotionMillis),
        label = "tipidHeaderMenuInk"
    )

    Box(
        modifier = modifier
            .size(TipidHeaderDefaults.ControlSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(container)
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                onClickLabel = description,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(ink)
                )
            }
        }
    }
}

/**
 * Previous and next joined into one segmented capsule with a hairline
 * divider. Narrower than two round buttons, so titles keep more room.
 */
@Composable
fun TipidHeaderStepper(
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    previousLabel: String = "Previous",
    nextLabel: String = "Next",
    canGoPrevious: Boolean = true,
    canGoNext: Boolean = true
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .height(TipidHeaderDefaults.ControlSize)
            .clip(CircleShape)
            .background(colors.surfaceContainer),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepperHalf(
            description = previousLabel,
            rotation = 180f,
            enabled = canGoPrevious,
            onClick = onPrevious
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(18.dp)
                .background(colors.outlineVariant)
        )
        StepperHalf(
            description = nextLabel,
            rotation = 0f,
            enabled = canGoNext,
            onClick = onNext
        )
    }
}

@Composable
private fun StepperHalf(
    description: String,
    rotation: Float,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val scale = rememberHeaderPressScale(source)

    Box(
        modifier = Modifier
            .width(38.dp)
            .height(TipidHeaderDefaults.ControlSize)
            .clickable(
                interactionSource = source,
                indication = LocalIndication.current,
                enabled = enabled,
                onClickLabel = description,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = TipidIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer {
                    rotationZ = rotation
                    scaleX = scale
                    scaleY = scale
                    alpha = if (enabled) 1f else 0.35f
                }
        )
    }
}
