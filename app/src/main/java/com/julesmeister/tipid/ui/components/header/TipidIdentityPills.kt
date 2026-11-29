package com.julesmeister.tipid.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val TipidMint = Color(0xFF45A77E)
private val TipidStatusDot = Color(0xFF78966D)

/** Phones: name over email. Wider screens: Signed in first, then name, then email. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TipidIdentityPills(
    name: String,
    email: String?,
    status: String?,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (compact) {
        CompactIdentityGrid(name = name, email = email, status = status, modifier = modifier)
        return
    }
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!status.isNullOrBlank()) TipidStatusPill(text = status)
        IdentityPill(text = name, strong = true)
        if (!email.isNullOrBlank()) IdentityPill(text = email, strong = false)
    }
}

@Composable
private fun IdentityPill(text: String, strong: Boolean) {
    val colors = MaterialTheme.colorScheme
    PillShell(
        container = colors.onSurface.copy(alpha = 0.06f),
        stroke = colors.onSurface.copy(alpha = 0.12f)
    ) {
        Text(
            text = text,
            style = if (strong) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
            color = if (strong) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** The status pill slowly pulses between its normal look and mint green with white text. */
@Composable
fun TipidStatusPill(text: String) {
    val colors = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "tipidStatusPulse")
    val mix by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tipidStatusMix"
    )
    val ink = lerp(colors.onSurface, Color.White, mix)
    val dot = lerp(TipidStatusDot, Color.White, mix)
    PillShell(
        container = lerp(colors.surface, TipidMint, mix),
        stroke = lerp(colors.outlineVariant, TipidMint, mix)
    ) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dot))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = ink,
            maxLines = 1
        )
    }
}

@Composable
private fun PillShell(
    container: Color,
    stroke: Color,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = Modifier
            .widthIn(max = 260.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(container)
            .border(1.dp, stroke, CircleShape)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/** Phone layout: status under the avatar; name and email in a second column; rows share a baseline. */
@Composable
private fun CompactIdentityGrid(
    name: String,
    email: String?,
    status: String?,
    modifier: Modifier = Modifier
) {
    Layout(
        modifier = modifier.fillMaxWidth(),
        content = {
            if (!status.isNullOrBlank()) {
                Box(modifier = Modifier.layoutId("status")) { TipidStatusPill(text = status) }
            }
            Box(modifier = Modifier.layoutId("name")) { IdentityPill(text = name, strong = true) }
            if (!email.isNullOrBlank()) {
                Box(modifier = Modifier.layoutId("email")) { IdentityPill(text = email, strong = false) }
            }
        }
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val avatarWidth = 80.dp.roundToPx()
        val columnGap = 10.dp.roundToPx()
        val rowGap = 8.dp.roundToPx()
        val statusItem = measurables.firstOrNull { it.layoutId == "status" }?.measure(loose)
        val firstColumn = maxOf(avatarWidth, statusItem?.width ?: 0)
        val secondX = firstColumn + columnGap
        val rightMax = (constraints.maxWidth - secondX).coerceAtLeast(0)
        val rightConstraints = loose.copy(maxWidth = rightMax)
        val nameItem = measurables.first { it.layoutId == "name" }.measure(rightConstraints)
        val emailItem = measurables.firstOrNull { it.layoutId == "email" }?.measure(rightConstraints)
        val rowOne = nameItem.height
        val rowTwo = maxOf(statusItem?.height ?: 0, emailItem?.height ?: 0)
        val total = if (rowTwo > 0) rowOne + rowGap + rowTwo else rowOne
        layout(constraints.maxWidth, total) {
            nameItem.placeRelative(secondX, (rowOne - nameItem.height) / 2)
            val rowTwoY = rowOne + rowGap
            if (statusItem != null) {
                statusItem.placeRelative(0, rowTwoY + (rowTwo - statusItem.height) / 2)
            }
            if (emailItem != null) {
                emailItem.placeRelative(secondX, rowTwoY + (rowTwo - emailItem.height) / 2)
            }
        }
    }
}
