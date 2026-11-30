package com.julesmeister.tipid.feature.home
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
import kotlinx.coroutines.delay
import com.julesmeister.tipid.ui.components.TipidSheetTitle
import com.julesmeister.tipid.ui.components.TipidSheetHandle
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListIcon
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListChevron
import com.julesmeister.tipid.ui.components.TipidListBadge
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.BottomSheetDefaults
import com.julesmeister.tipid.ui.components.TipidListGrid
import com.julesmeister.tipid.ui.components.TipidTileCard
import com.julesmeister.tipid.ui.components.tipidUseSidePanel
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.Crossfade
import android.provider.Settings

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidEditorialCard
import com.julesmeister.tipid.feature.grocery.NextGroceryView
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidListRow
import com.julesmeister.tipid.ui.icons.TipidIcons
import com.julesmeister.tipid.ui.theme.TipidThemeTokens
import kotlinx.coroutines.launch

internal enum class DiscoverInlineView(val title: String, val subtitle: String) {
    DASHBOARD("Dashboard", "Your pantry, shopping and meal ideas"),
    COOK_TODAY("Cook today", "Today's Calendar meals and cooking details"),
    COMMUNITY("Community", "Shared meals, grocery picks, budgets and ratings"),
    MEAL_IDEAS("Meal ideas", "Cook from your Pantry, freshness and recorded prices"),
    STORE_PRICES("Store prices", "Compare pack sizes and unit prices across stores"),
    NEXT_GROCERY("Next grocery", "What to buy next from your meals and Pantry")
}

internal fun DiscoverInlineView.icon(): ImageVector = when (this) {
    DiscoverInlineView.DASHBOARD -> TipidIcons.Discover
    DiscoverInlineView.COOK_TODAY -> TipidIcons.Meal
    DiscoverInlineView.COMMUNITY -> TipidIcons.Profile
    DiscoverInlineView.MEAL_IDEAS -> TipidIcons.Meal
    DiscoverInlineView.STORE_PRICES -> TipidIcons.Receipt
    DiscoverInlineView.NEXT_GROCERY -> TipidIcons.Receipt
}

@Composable
internal fun DiscoverExploreButton(onClick: () -> Unit, paused: Boolean = false) {
    val context = LocalContext.current
    val icons = remember {
        DiscoverInlineView.entries.map { it.icon() }.distinct()
            .map { it.withStrokeWidth(CyclingIconStroke) }
    }
    val still = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    var index by remember { mutableIntStateOf(0) }

    LaunchedEffect(paused, still) {
        while (!paused && !still) {
            delay(1000L)
            index = (index + 1) % icons.size
        }
    }

    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = icons[index],
                modifier = Modifier.size(30.dp),
                contentAlignment = Alignment.Center,
                transitionSpec = {
                    val burst = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
                    val enter = scaleIn(initialScale = 0f,
                        animationSpec = tween(380, delayMillis = 140, easing = burst)) +
                        fadeIn(tween(120, delayMillis = 140))
                    val exit = scaleOut(targetScale = 0f,
                        animationSpec = tween(200, easing = FastOutLinearInEasing)) +
                        fadeOut(tween(160))
                    enter togetherWith exit
                },
                label = "discoverExploreIcon"
            ) { icon ->
                Icon(
                    imageVector = icon,
                    contentDescription = "Switch Discover view",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DiscoverExploreSheet(
    selectedView: DiscoverInlineView,
    onDismiss: () -> Unit,
    onSelectView: (DiscoverInlineView) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var switching by remember { mutableStateOf(false) }
    val wide = tipidUseSidePanel()
    val pick: (DiscoverInlineView) -> Unit = { view ->
        if (!switching) {
            switching = true
            scope.launch {
                try {
                    sheetState.hide()
                    if (!sheetState.isVisible) onSelectView(view)
                } finally {
                    switching = false
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = if (wide) 960.dp else BottomSheetDefaults.SheetMaxWidth,
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        dragHandle = { TipidSheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = if (wide) 32.dp else 20.dp,
                    end = if (wide) 32.dp else 20.dp,
                    bottom = 28.dp
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TipidSheetTitle(
                eyebrow = "Discover",
                title = "Switch view",
                actionLabel = "Close",
                onAction = onDismiss,
                actionEnabled = !switching
            )

            if (wide) {
                DiscoverViewTiles(selectedView = selectedView, enabled = !switching, onPick = pick)
            } else {
                TipidListGroup(title = "Views", count = DiscoverInlineView.entries.size) {
                    DiscoverInlineView.entries.forEachIndexed { index, view ->
                        val selected = view == selectedView
                        val onPick: (() -> Unit)? = if (switching) null else {
                            {
                                if (!switching) {
                                    switching = true
                                    scope.launch {
                                        try {
                                            sheetState.hide()
                                            if (!sheetState.isVisible) onSelectView(view)
                                        } finally {
                                            switching = false
                                        }
                                    }
                                }
                            }
                        }
                        TipidListItem(
                            title = view.title,
                            supporting = view.subtitle,
                            selected = selected,
                            leading = {
                                TipidListIcon(
                                    icon = view.icon(),
                                    tone = if (selected) TipidListTone.Accent else TipidListTone.Neutral
                                )
                            },
                            trailing = {
                                if (selected) {
                                    TipidListBadge(text = "Current", tone = TipidListTone.Accent)
                                } else {
                                    TipidListChevron()
                                }
                            },
                            showDivider = index < DiscoverInlineView.entries.lastIndex &&
                                !selected &&
                                DiscoverInlineView.entries[index + 1] != selectedView,
                            onClick = onPick
                        )
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.discoverInlineItems(
    view: DiscoverInlineView,
    onDashboard: () -> Unit,
    cookToday: @Composable () -> Unit
) {
    if (view == DiscoverInlineView.MEAL_IDEAS) {
        item(key = "discover-pantry-recipes-view") {
            DiscoverPantryRecipesView(
                onDashboard = onDashboard
            )
        }
        return
    }

    if (view == DiscoverInlineView.STORE_PRICES) {
        item(key = "discover-store-prices-view") {
            DiscoverStorePricesView(onDashboard = onDashboard)
        }
        return
    }

    if (view == DiscoverInlineView.COOK_TODAY) {
        item(key = "discover-cook-today-view") { cookToday() }
        return
    }
    if (view == DiscoverInlineView.NEXT_GROCERY) {
        item(key = "discover-next-grocery-view") { NextGroceryView(onDashboard = onDashboard) }
        return
    }
    if (view == DiscoverInlineView.COMMUNITY) {
        item(key = "discover-community-view") { DiscoverCommunityView(onDashboard = onDashboard) }
        return
    }

    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = view.title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDashboard) { Text("Dashboard") }
        }
    }

    when (view) {
        DiscoverInlineView.STORE_PRICES,
        DiscoverInlineView.MEAL_IDEAS -> Unit
        DiscoverInlineView.DASHBOARD,
        DiscoverInlineView.COOK_TODAY,
        DiscoverInlineView.COMMUNITY,
          DiscoverInlineView.NEXT_GROCERY -> Unit
    }
}

@Composable
private fun DiscoverStorePricesContent() {
    TipidEditorialCard {
        TipidEyebrow(text = "Supermarkets")
        Text("Compare like with like", style = MaterialTheme.typography.titleMedium)
        Text(
            "Store price data is not connected yet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column {
            TipidListRow(
                title = "Pack price and size",
                supportingText = "See the shelf price and quantity in each pack."
            )
            TipidListRow(
                title = "Unit price",
                supportingText = "Compare equivalent products per kilogram, liter or piece."
            )
            TipidListRow(
                title = "Price difference",
                supportingText = "See how the same product varies across stores."
            )
            TipidListRow(
                title = "Date checked",
                supportingText = "See when each price was recorded.",
                showDivider = false
            )
        }
    }
}

private val ExploreCompass: ImageVector by lazy {
    ImageVector.Builder(
        name = "Tipid.Explore",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ) {
        moveTo(20f, 12f)
        arcTo(8f, 8f, 0f, false, true, 4f, 12f)
        arcTo(8f, 8f, 0f, false, true, 20f, 12f)
        close()
        moveTo(15.5f, 8.5f)
        lineTo(13.3f, 13.3f)
        lineTo(8.5f, 15.5f)
        lineTo(10.7f, 10.7f)
        close()
    }.build()
}

/** Stroke width in the 24-unit icon grid. The shared icons use 1.8; the cycling button uses less. */
private const val CyclingIconStroke = 1.2f

/** Copy of an outlined icon with a thinner stroke; icons with groups are returned unchanged. */
private fun ImageVector.withStrokeWidth(width: Float): ImageVector {
    if (root.any { it !is VectorPath }) return this
    val builder = ImageVector.Builder(
        name = name,
        defaultWidth = defaultWidth,
        defaultHeight = defaultHeight,
        viewportWidth = viewportWidth,
        viewportHeight = viewportHeight
    )
    for (node in root) {
        val path = node as VectorPath
        builder.addPath(
            pathData = path.pathData,
            pathFillType = path.pathFillType,
            name = path.name,
            fill = path.fill,
            fillAlpha = path.fillAlpha,
            stroke = path.stroke,
            strokeAlpha = path.strokeAlpha,
            strokeLineWidth = if (path.stroke != null) width else path.strokeLineWidth,
            strokeLineCap = path.strokeLineCap,
            strokeLineJoin = path.strokeLineJoin,
            strokeLineMiter = path.strokeLineMiter
        )
    }
    return builder.build()
}


@Composable
private fun DiscoverViewTiles(
    selectedView: DiscoverInlineView,
    enabled: Boolean,
    onPick: (DiscoverInlineView) -> Unit
) {
    TipidListGrid(items = DiscoverInlineView.entries.toList(), columns = 3) { view ->
        val selected = view == selectedView
        val tone = if (selected) TipidListTone.Accent else TipidListTone.Neutral
        TipidTileCard(
            title = view.title,
            modifier = Modifier.fillMaxHeight(),
            supporting = view.subtitle,
            tone = tone,
            leading = { TipidListIcon(icon = view.icon(), tone = tone) },
            onClick = if (enabled) { { onPick(view) } } else null,
            badge = if (selected) "Current" else null
        )
    }
}
