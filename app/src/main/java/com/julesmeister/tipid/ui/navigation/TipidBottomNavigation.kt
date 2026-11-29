package com.julesmeister.tipid.ui.navigation

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.icons.TipidIcons
import com.julesmeister.tipid.ui.theme.TipidThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Everything related to the application bottom navigation lives here.
 *
 * Motion is intentionally restrained so the bar feels alive, never busy:
 * - the pill "breathes": a brief horizontal stretch with a matching tiny
 *   vertical squash, then a soft settle (about 0.6s, every 11s);
 * - changing tabs gives the pill a small elastic pulse;
 * - the Add action gives an occasional 2.5dp horizontal wobble;
 * - selected icons spring gently;
 * - only the pill background stretches, so icons never distort;
 * - idle motion is disabled when the system animation scale is off.
 *
 * Idle timings are staggered so the pill stretch and Add wobble never overlap.
 */
@Immutable
data class TipidBottomNavItem(
    val key: String,
    val label: String,
    val icon: ImageVector
)

@Immutable
data class TipidBottomBanner(
    val title: String,
    val message: String,
    val actionLabel: String,
    val onAction: () -> Unit
)

object TipidBottomNavigationDefaults {
    val BarHeight = 64.dp
    val BarShape = RoundedCornerShape(32.dp)
    val ItemSize = 46.dp
    val IconSize = 22.dp
    val AddSize = 46.dp
    val BannerShape = RoundedCornerShape(16.dp)

    // Add-action wobble
    const val InitialInvitationDelayMillis = 3_800L
    const val InvitationIntervalMillis = 8_000L
    const val WobbleDistanceDp = 2.5f
    const val WobbleStepMillis = 55
    const val PressedScale = 0.90f

    // Pill breathing stretch
    const val PillInitialDelayMillis = 6_500L
    const val PillIntervalMillis = 11_000L
    const val PillStretchAmount = 0.028f
    const val PillSquashRatio = 0.6f
    const val PillStepMillis = 140

    // Pill pulse on tab change
    const val SelectionStretchAmount = 0.018f
    const val SelectionStepMillis = 120
}

@Composable
fun TipidBottomNavigation(
    items: List<TipidBottomNavItem>,
    selectedKey: String?,
    onItemSelected: (TipidBottomNavItem) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    banner: TipidBottomBanner? = null,
    addLabel: String = "Add"
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        AnimatedVisibility(
            visible = banner != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (banner != null) {
                TipidBottomNavigationBanner(banner = banner)
            }
        }

        TipidBottomNavigationBar(
            items = items,
            selectedKey = selectedKey,
            onItemSelected = onItemSelected,
            onAddClick = onAddClick,
            addLabel = addLabel
        )
    }
}

@Composable
private fun rememberMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) > 0f
    }
}

private suspend fun playKeyframes(
    animatable: Animatable<Float, AnimationVector1D>,
    frames: List<Float>,
    stepMillis: Int
) {
    frames.drop(1).forEachIndexed { index, target ->
        val isLast = index == frames.size - 2
        animatable.animateTo(
            targetValue = target,
            animationSpec = tween(
                durationMillis = if (isLast) stepMillis + 40 else stepMillis,
                easing = FastOutSlowInEasing
            )
        )
    }
}

@Composable
private fun TipidBottomNavigationBar(
    items: List<TipidBottomNavItem>,
    selectedKey: String?,
    onItemSelected: (TipidBottomNavItem) -> Unit,
    onAddClick: () -> Unit,
    addLabel: String
) {
    val leadingItems = items.take(items.size / 2)
    val trailingItems = items.drop(items.size / 2)

    val motionEnabled = rememberMotionEnabled()

    val idleStretch = remember { Animatable(1f) }
    val selectionStretch = remember { Animatable(1f) }
    var isFirstSelection by remember { mutableStateOf(true) }

    LaunchedEffect(motionEnabled) {
        if (!motionEnabled) {
            return@LaunchedEffect
        }

        delay(TipidBottomNavigationDefaults.PillInitialDelayMillis)

        while (true) {
            playKeyframes(
                animatable = idleStretch,
                frames = TipidBottomNavigationLogic.pillStretchKeyframes(),
                stepMillis = TipidBottomNavigationDefaults.PillStepMillis
            )

            delay(TipidBottomNavigationDefaults.PillIntervalMillis)
        }
    }

    LaunchedEffect(selectedKey) {
        if (isFirstSelection) {
            isFirstSelection = false
            return@LaunchedEffect
        }

        if (!motionEnabled) {
            return@LaunchedEffect
        }

        playKeyframes(
            animatable = selectionStretch,
            frames = TipidBottomNavigationLogic.pillStretchKeyframes(
                TipidBottomNavigationDefaults.SelectionStretchAmount
            ),
            stepMillis = TipidBottomNavigationDefaults.SelectionStepMillis
        )
    }

    val pillColor = MaterialTheme.colorScheme.inverseSurface

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(
                horizontal = TipidThemeTokens.spacing.screenHorizontal,
                vertical = TipidThemeTokens.spacing.small
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 520.dp)
.fillMaxWidth()
                .height(TipidBottomNavigationDefaults.BarHeight),
            contentAlignment = Alignment.Center
        ) {
            // Only the background stretches, so icons keep their shape.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val stretch = idleStretch.value * selectionStretch.value
                        scaleX = stretch
                        scaleY = 1f - (stretch - 1f) *
                            TipidBottomNavigationDefaults.PillSquashRatio
                    }
                    .clip(TipidBottomNavigationDefaults.BarShape)
                    .background(pillColor)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TipidBottomNavigationDefaults.BarHeight)
                    .padding(horizontal = TipidThemeTokens.spacing.extraSmall),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                leadingItems.forEach { item ->
                    TipidBottomNavigationItem(
                        item = item,
                        selected = item.key == selectedKey,
                        onClick = { onItemSelected(item) }
                    )
                }

                TipidBottomAddAction(
                    label = addLabel,
                    motionEnabled = motionEnabled,
                    onClick = onAddClick
                )

                trailingItems.forEach { item ->
                    TipidBottomNavigationItem(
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
private fun TipidBottomNavigationItem(
    item: TipidBottomNavItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val inverseContent = MaterialTheme.colorScheme.inverseOnSurface

    val containerColor by animateColorAsState(
        targetValue = if (selected) inverseContent.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "bottomNavigationItemContainer"
    )

    val iconColor by animateColorAsState(
        targetValue = if (selected) inverseContent else inverseContent.copy(alpha = 0.55f),
        animationSpec = tween(durationMillis = 180),
        label = "bottomNavigationItemIcon"
    )

    val itemScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bottomNavigationItemScale"
    )

    Box(
        modifier = Modifier
            .size(TipidBottomNavigationDefaults.ItemSize)
            .graphicsLayer {
                scaleX = itemScale
                scaleY = itemScale
            }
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
            modifier = Modifier.size(TipidBottomNavigationDefaults.IconSize)
        )
    }
}

@Composable
private fun TipidBottomAddAction(
    label: String,
    motionEnabled: Boolean,
    onClick: () -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val wobble = remember { Animatable(0f) }
    val pressScale = remember { Animatable(1f) }

    LaunchedEffect(motionEnabled) {
        if (!motionEnabled) {
            return@LaunchedEffect
        }

        delay(TipidBottomNavigationDefaults.InitialInvitationDelayMillis)

        while (true) {
            playKeyframes(
                animatable = wobble,
                frames = TipidBottomNavigationLogic.wobbleKeyframes(),
                stepMillis = TipidBottomNavigationDefaults.WobbleStepMillis
            )

            delay(TipidBottomNavigationDefaults.InvitationIntervalMillis)
        }
    }

    Box(
        modifier = Modifier
            .size(TipidBottomNavigationDefaults.AddSize)
            .graphicsLayer {
                translationX = with(density) { wobble.value.dp.toPx() }
                scaleX = pressScale.value
                scaleY = pressScale.value
            }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.background)
            .clickable(
                role = Role.Button,
                onClickLabel = label,
                onClick = {
                    scope.launch {
                        pressScale.snapTo(TipidBottomNavigationDefaults.PressedScale)
                        pressScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                    onClick()
                }
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = TipidIcons.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(TipidBottomNavigationDefaults.IconSize)
        )
    }
}

@Composable
private fun TipidBottomNavigationBanner(
    banner: TipidBottomBanner
) {
    val spacing = TipidThemeTokens.spacing

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal)
            .padding(top = spacing.small),
        shape = TipidBottomNavigationDefaults.BannerShape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(
                start = spacing.medium,
                end = spacing.extraSmall,
                top = spacing.extraSmall,
                bottom = spacing.extraSmall
            ),
            horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = banner.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = banner.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }

            TextButton(onClick = banner.onAction) {
                Text(banner.actionLabel)
            }
        }
    }
}

object TipidBottomNavigationLogic {

    fun selectedIndex(
        items: List<TipidBottomNavItem>,
        selectedKey: String?
    ): Int = items.indexOfFirst { it.key == selectedKey }

    fun leadingCount(itemCount: Int): Int =
        itemCount.coerceAtLeast(0) / 2

    fun trailingCount(itemCount: Int): Int =
        itemCount.coerceAtLeast(0) - leadingCount(itemCount)

    /** Horizontal offsets in dp for the Add-action wobble. */
    fun wobbleKeyframes(
        distance: Float = TipidBottomNavigationDefaults.WobbleDistanceDp
    ): List<Float> =
        listOf(
            0f,
            distance,
            -distance,
            distance * 0.58f,
            -distance * 0.36f,
            0f
        )

    /** Horizontal scale values for the pill: stretch, slight undershoot, settle. */
    fun pillStretchKeyframes(
        amount: Float = TipidBottomNavigationDefaults.PillStretchAmount
    ): List<Float> =
        listOf(
            1f,
            1f + amount,
            1f - amount * 0.35f,
            1f + amount * 0.12f,
            1f
        )

    /** Matching vertical scale so the pill reads as elastic, not just wider. */
    fun pillSquash(
        stretch: Float,
        ratio: Float = TipidBottomNavigationDefaults.PillSquashRatio
    ): Float = 1f - (stretch - 1f) * ratio
}
