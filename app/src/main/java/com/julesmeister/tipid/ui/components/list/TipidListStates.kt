package com.julesmeister.tipid.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun TipidListEmpty(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    icon: ImageVector? = null,
    illustrationSeed: Int? = null
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(
                start = 20.dp,
                end = 20.dp,
                top = if (illustrationSeed != null) 12.dp else 24.dp,
                bottom = 24.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (illustrationSeed != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(MaterialTheme.shapes.medium)
                ) {
                    TipidArtwork(modifier = Modifier.fillMaxSize(), seed = illustrationSeed)
                }
            } else if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(colors.background),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(22.dp))
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.background,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(CircleShape)
                        .background(colors.onBackground)
                        .clickable(role = Role.Button, onClick = onAction)
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun TipidListSkeleton(
    modifier: Modifier = Modifier,
    rows: Int = 3,
    withLeading: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "tipidListSkeleton")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(animation = tween(900), repeatMode = RepeatMode.Reverse),
        label = "tipidListSkeletonPulse"
    )
    val bar = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    TipidListGroup(modifier = modifier) {
        repeat(rows.coerceAtLeast(1)) { index ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = TipidListDefaults.ComfortableMinHeight)
                    .padding(
                        horizontal = TipidListDefaults.RowHorizontalPadding,
                        vertical = TipidListDefaults.ComfortableVerticalPadding
                    )
                    .graphicsLayer { alpha = pulse },
                horizontalArrangement = Arrangement.spacedBy(TipidListDefaults.ContentGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (withLeading) {
                    Box(
                        modifier = Modifier
                            .size(TipidListDefaults.LeadingSize)
                            .clip(CircleShape)
                            .background(bar)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (index % 2 == 0) 0.62f else 0.48f)
                            .height(12.dp)
                            .clip(CircleShape)
                            .background(bar)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.34f)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(bar)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(bar)
                )
            }
        }
    }
}
