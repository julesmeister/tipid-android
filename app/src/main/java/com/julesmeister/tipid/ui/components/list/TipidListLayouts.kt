package com.julesmeister.tipid.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Locale

// Artwork is always light-toned, so overlay text uses fixed ink in both themes.
private val MediaInk = Color(0xFF1A1A18)
private val MediaInkSoft = Color(0xFF4A4740)

@Composable
fun TipidTileCard(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    value: String? = null,
    tone: TipidListTone = TipidListTone.Neutral,
    leading: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    badge: String? = null
) {
    val colors = MaterialTheme.colorScheme
    val valueColor = if (tone == TipidListTone.Neutral) colors.onSurface else tone.toneColor()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
            ),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (leading != null || badge != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    leading?.invoke()
                    Spacer(modifier = Modifier.weight(1f))
                    if (badge != null) {
                        TipidListBadge(text = badge, tone = tone)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    maxLines = 2,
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

            if (!value.isNullOrBlank()) {
                Text(text = value, style = MaterialTheme.typography.labelLarge, color = valueColor, maxLines = 1)
            }
        }
    }
}

/** Large artwork card with an editorial title, for featured items and carousels. */
@Composable
fun TipidMediaCard(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    supporting: String? = null,
    seed: Int = title.hashCode(),
    badge: String? = null,
    badgeTone: TipidListTone = TipidListTone.Neutral,
    height: Dp = 168.dp,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(MaterialTheme.shapes.extraLarge)
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
            )
    ) {
        TipidArtwork(modifier = Modifier.fillMaxSize(), seed = seed)

        if (badge != null) {
            TipidListBadge(
                text = badge,
                tone = badgeTone,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (!eyebrow.isNullOrBlank()) {
                Text(
                    text = eyebrow.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    color = MediaInkSoft
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MediaInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!supporting.isNullOrBlank()) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = MediaInkSoft,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun <T> TipidListGrid(
    items: List<T>,
    modifier: Modifier = Modifier,
    columns: Int = 2,
    itemContent: @Composable (T) -> Unit
) {
    val safeColumns = columns.coerceAtLeast(1)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TipidListDefaults.TileGap)
    ) {
        items.chunked(safeColumns).forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(TipidListDefaults.TileGap)
            ) {
                rowItems.forEach { item ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        itemContent(item)
                    }
                }
                repeat(safeColumns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun <T> TipidListCarousel(
    items: List<T>,
    modifier: Modifier = Modifier,
    itemWidth: Dp = 168.dp,
    key: ((T) -> Any)? = null,
    itemContent: @Composable (T) -> Unit
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(TipidListDefaults.TileGap)
    ) {
        items(items = items, key = key) { item ->
            Box(modifier = Modifier.width(itemWidth)) {
                itemContent(item)
            }
        }
    }
}

/**
 * One collection, four presentations. Screens supply a row and a tile;
 * the collection animates between list, compact list, grid, and cards.
 */
@Composable
fun <T> TipidCollection(
    items: List<T>,
    viewMode: TipidListViewMode,
    modifier: Modifier = Modifier,
    title: String? = null,
    gridColumns: Int = 2,
    onViewModeChange: ((TipidListViewMode) -> Unit)? = null,
    empty: (@Composable () -> Unit)? = null,
    tile: @Composable (T) -> Unit,
    row: @Composable (item: T, showDivider: Boolean, density: TipidListDensity) -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TipidListDefaults.GroupGap)
    ) {
        if (title != null || onViewModeChange != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (title != null) {
                    TipidEyebrow(text = title)
                    TipidListCount(count = items.size)
                }
                Spacer(modifier = Modifier.weight(1f))
                if (onViewModeChange != null) {
                    TipidListViewSwitcher(selected = viewMode, onSelect = onViewModeChange)
                }
            }
        }

        if (items.isEmpty()) {
            empty?.invoke()
            return@Column
        }

        Crossfade(
            targetState = viewMode,
            animationSpec = tween(220),
            label = "tipidCollectionMode"
        ) { mode ->
            when (mode) {
                TipidListViewMode.Rows, TipidListViewMode.Compact -> {
                    val density = if (mode == TipidListViewMode.Compact) {
                        TipidListDensity.Compact
                    } else {
                        TipidListDensity.Comfortable
                    }
                    TipidListCard {
                        items.forEachIndexed { index, item ->
                            row(item, index < items.lastIndex, density)
                        }
                    }
                }

                TipidListViewMode.Grid -> {
                    TipidListGrid(items = items, columns = gridColumns) { item -> tile(item) }
                }

                TipidListViewMode.Cards -> {
                    Column(verticalArrangement = Arrangement.spacedBy(TipidListDefaults.TileGap)) {
                        items.forEach { item -> tile(item) }
                    }
                }
            }
        }
    }
}
