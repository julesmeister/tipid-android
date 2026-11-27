package com.julesmeister.tipid.feature.home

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
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidEditorialCard
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidListRow
import com.julesmeister.tipid.ui.icons.TipidIcons
import com.julesmeister.tipid.ui.theme.TipidThemeTokens
import kotlinx.coroutines.launch

internal enum class DiscoverInlineView(val title: String, val subtitle: String) {
    DASHBOARD("Dashboard", "Your pantry, shopping and meal ideas"),
    COOK_TODAY("Cook today", "Today's Calendar meals and cooking details"),
    COMMUNITY("Community", "Shared meals, grocery picks, budgets and ratings"),
    STORE_PRICES("Store prices", "Compare pack sizes and unit prices across stores")
}

@Composable
internal fun DiscoverExploreButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = ExploreCompass,
                contentDescription = "Switch Discover view",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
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
    val spacing = TipidThemeTokens.spacing
    var switching by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.large),
            verticalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    TipidEyebrow(text = "Discover")
                    Text("Switch view", style = MaterialTheme.typography.headlineSmall)
                }
                TextButton(onClick = onDismiss, enabled = !switching) { Text("Close") }
            }

            DiscoverInlineView.entries.forEach { view ->
                val selected = view == selectedView
                val colors = MaterialTheme.colorScheme
                val icon = when (view) {
                    DiscoverInlineView.DASHBOARD -> TipidIcons.Discover
                    DiscoverInlineView.COOK_TODAY -> TipidIcons.Meal
                    DiscoverInlineView.COMMUNITY -> TipidIcons.Profile
                    DiscoverInlineView.STORE_PRICES -> TipidIcons.Receipt
                }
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

                TipidEditorialCard(onClick = onPick) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.small),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (selected) colors.primaryContainer else colors.surfaceContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(view.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                view.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Text("Current", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                        } else {
                            Icon(
                                imageVector = TipidIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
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
    if (view == DiscoverInlineView.COOK_TODAY) {
        item(key = "discover-cook-today-view") { cookToday() }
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
        DiscoverInlineView.COMMUNITY -> item { DiscoverCommunityContent() }
        DiscoverInlineView.STORE_PRICES -> item { DiscoverStorePricesContent() }
        DiscoverInlineView.DASHBOARD, DiscoverInlineView.COOK_TODAY -> Unit
    }
}

private enum class CommunitySection(val label: String, val description: String) {
    MEALS("Meals", "Meals that other households choose to share."),
    GROCERIES("Groceries", "Grocery lists and shopping picks that people share."),
    BUDGETS("Budgets", "Shared spending ranges, not private household totals."),
    RATINGS("Ratings", "Meal ratings and feedback that people choose to share.")
}

@Composable
private fun DiscoverCommunityContent() {
    var section by rememberSaveable { mutableStateOf(CommunitySection.MEALS) }
    val spacing = TipidThemeTokens.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            CommunitySection.entries.forEach { option ->
                FilterChip(
                    selected = section == option,
                    onClick = { section = option },
                    label = { Text(option.label) }
                )
            }
        }
        TipidEditorialCard {
            TipidEyebrow(text = section.label)
            Text(section.description, style = MaterialTheme.typography.titleMedium)
            Text(
                "Community data is not connected yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
