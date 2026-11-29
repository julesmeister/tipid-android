package com.julesmeister.tipid.feature.home
import com.julesmeister.tipid.ui.components.TipidHeaderSize
import com.julesmeister.tipid.ui.components.TipidScreenHeader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidAdaptiveColumns
import com.julesmeister.tipid.ui.components.TipidColumnCard
import com.julesmeister.tipid.ui.components.tipidGutterFor
import com.julesmeister.tipid.ui.components.tipidScreenWidth
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidFullScreenLoading
import com.julesmeister.tipid.ui.components.TipidScreen
import com.julesmeister.tipid.ui.components.TipidSearchField
import com.julesmeister.tipid.ui.components.TipidStatusDot
import com.julesmeister.tipid.ui.icons.TipidIcons
import com.julesmeister.tipid.ui.theme.TipidThemeTokens
import java.time.LocalDate
import java.time.LocalTime

// Artwork is always light-toned, so overlay text uses fixed ink in both themes.
private val ArtworkInk = Color(0xFF1A1A18)
private val ArtworkInkSoft = Color(0xFF4A4740)

private const val ROW_LIMIT = 5

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var query by rememberSaveable { mutableStateOf("") }
    var isExploreVisible by rememberSaveable { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val discoverPreferences = remember(context) {
        context.getSharedPreferences("tipid_discover", android.content.Context.MODE_PRIVATE)
    }
    val discoverViewKey = "last_selected_view"
    var discoverView by rememberSaveable {
        val savedName = discoverPreferences.getString(discoverViewKey, null)
        val savedView = DiscoverInlineView.entries.firstOrNull { it.name == savedName }
        mutableStateOf(savedView ?: DiscoverInlineView.DASHBOARD)
    }

    androidx.activity.compose.BackHandler(
        enabled = discoverView != DiscoverInlineView.DASHBOARD && !isExploreVisible
    ) {
        discoverView = DiscoverInlineView.DASHBOARD
    }

    val today = remember { LocalDate.now() }
    val greeting = remember { DiscoverLogic.greeting(LocalTime.now().hour) }
    val dateLine = remember(today) { DiscoverLogic.dateLine(today) }

    val sortedExpiring = remember(uiState.expiringItems) {
        DiscoverLogic.filterPantry(uiState.expiringItems, "")
    }
    val expiringItems = remember(uiState.expiringItems, query) {
        DiscoverLogic.filterPantry(uiState.expiringItems.filter { DiscoverSearch.score(query, it.name, listOf(it.category.displayName, if (it.isFrozen) "frozen" else "")) > 0 }, "")
    }
    val groceryItems = remember(uiState.remainingGroceryItems, query) {
        DiscoverLogic.filterGroceries(uiState.remainingGroceryItems.filter { DiscoverSearch.score(query, it.name, listOfNotNull(it.store)) > 0 }, "")
    }

    if (uiState.isLoading) {
        TipidFullScreenLoading(message = "Checking your pantry...")
        return
    }

    val spacing = TipidThemeTokens.spacing

    androidx.compose.runtime.key(discoverView) {
        TipidScreen(
            contentPadding = PaddingValues(
                horizontal = tipidGutterFor(tipidScreenWidth()),
                vertical = spacing.small
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            item {
                CompactHeader(
                    dateLine = dateLine,
                    greeting = greeting,
                    onExploreClick = { isExploreVisible = true },
                exploreOpen = isExploreVisible
                )
            }

            if (discoverView != DiscoverInlineView.DASHBOARD) {
                discoverInlineItems(
                    view = discoverView,
                    onDashboard = { discoverView = DiscoverInlineView.DASHBOARD },
                    cookToday = { CookTodayView(viewModel = viewModel) }
                )
                return@TipidScreen
            }

            item {
                DiscoverSearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Search pantry, groceries, stores or categories",
                      modifier = Modifier.widthIn(max = 560.dp)
                )
            }

            item {
                if (query.isBlank()) {
                    DiscoverSearchSuggestions(
                        label = "Quick search",
                        suggestions = (
                            sortedExpiring.map { it.name } +
                                uiState.remainingGroceryItems.map { it.name } +
                                sortedExpiring.map { it.category.displayName }
                            ).distinct().take(8),
                        onPick = { query = it }
                    )
                } else {
                    DiscoverSearchSummary(
                        query = query,
                        parts = listOf(
                            "${expiringItems.size} use soon",
                            "${groceryItems.size} to buy"
                        ),
                        onClear = { query = "" }
                    )
                }
            }

            item {
              val dashboardCards = listOfNotNull(
                TipidColumnCard("summary") {
                  KitchenSummaryCard(
                    items = sortedExpiring,
                    showHero = query.isBlank(),
                    pantryCount = uiState.pantryItemCount,
                    expiringCount = uiState.expiringItems.size,
                    toBuyCount = uiState.remainingGroceryItems.size
                  )
                },
                TipidColumnCard("usesoon") {
                  CompactSection(title = "Use soon", meta = "Next 7 days") {
                    if (expiringItems.isEmpty()) {
                      QuietNote(
                        if (query.isBlank()) "Nothing is expiring this week."
                        else "No expiring ingredients match \"$query\"."
                      )
                    } else {
                      val visible = expiringItems.take(ROW_LIMIT)
                      visible.forEachIndexed { index, item ->
                        PantryExpiryRow(
                          item = item,
                          today = today,
                          showDivider = index < visible.lastIndex || expiringItems.size > ROW_LIMIT
                        )
                      }
                      MoreNote(hidden = expiringItems.size - visible.size)
                    }
                  }
                },
                if (query.isBlank()) TipidColumnCard("budget") { WeeklyBudgetCard() } else null,
                TipidColumnCard("shopping") {
                  CompactSection(
                    title = "Shopping",
                    meta = "${uiState.remainingGroceryItems.size} left to buy"
                  ) {
                    SpendBar(
                      spent = uiState.actualSpentTotal,
                      remainingEstimate = uiState.estimatedGroceryTotal
                    )
                    if (groceryItems.isEmpty()) {
                      QuietNote(
                        if (query.isBlank()) "Your shopping list is clear."
                        else "No grocery items match \"$query\"."
                      )
                    } else {
                      val visible = groceryItems.take(ROW_LIMIT)
                      visible.forEachIndexed { index, item ->
                        GroceryRow(
                          item = item,
                          showDivider = index < visible.lastIndex || groceryItems.size > ROW_LIMIT
                        )
                      }
                      MoreNote(hidden = groceryItems.size - visible.size)
                    }
                  }
                },
                TipidColumnCard("meal") {
                  MealIdeasRow(
                    onClick = {
                      discoverPreferences.edit()
                        .putString(discoverViewKey, DiscoverInlineView.MEAL_IDEAS.name)
                        .apply()
                      discoverView = DiscoverInlineView.MEAL_IDEAS
                    }
                  )
                }
              )
              TipidAdaptiveColumns(
                cards = dashboardCards,
                columnKeys = { columns ->
                  if (columns >= 3) {
                    listOf(
                      listOf("summary", "budget"),
                      listOf("usesoon", "meal"),
                      listOf("shopping")
                    )
                  } else {
                    listOf(
                      listOf("summary", "usesoon"),
                      listOf("budget", "shopping", "meal")
                    )
                  }
                }
              )
            }
        }
    }

    if (isExploreVisible) {
        DiscoverExploreSheet(
            selectedView = discoverView,
            onDismiss = { isExploreVisible = false },
            onSelectView = { next ->
                discoverPreferences.edit().putString(discoverViewKey, next.name).apply()
                discoverView = next
                isExploreVisible = false
            }
        )
    }
}

@Composable
private fun CompactHeader(
    dateLine: String,
    greeting: String,
    onExploreClick: () -> Unit,
    exploreOpen: Boolean
) {
    TipidScreenHeader(
        modifier = Modifier.padding(top = 4.dp),
        eyebrow = dateLine,
        title = greeting,
        supporting = "Make the most of what you have.",
        size = TipidHeaderSize.Large,
        stackActionsWhenCompact = false,
        actions = { DiscoverExploreButton(onClick = onExploreClick, paused = exploreOpen) }
    )
}
/**
 * One card replaces the tall hero plus the separate stats strip.
 * The artwork band collapses smoothly while searching.
 */
@Composable
private fun KitchenSummaryCard(
    items: List<PantryItem>,
    showHero: Boolean,
    pantryCount: Int,
    expiringCount: Int,
    toBuyCount: Int
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            AnimatedVisibility(
                visible = showHero,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                ) {
                    TipidArtwork(
                        modifier = Modifier.fillMaxSize(),
                        seed = items.size
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "YOUR KITCHEN TODAY",
                            style = MaterialTheme.typography.labelSmall,
                            color = ArtworkInkSoft,
                            letterSpacing = 1.4.sp
                        )

                        Text(
                            text = DiscoverLogic.heroTitle(items.size),
                            style = MaterialTheme.typography.titleLarge,
                            color = ArtworkInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = DiscoverLogic.heroSubtitle(items),
                            style = MaterialTheme.typography.bodySmall,
                            color = ArtworkInkSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatCell(value = pantryCount, label = "In pantry", modifier = Modifier.weight(1f))
                StripDivider()
                StatCell(value = expiringCount, label = "Expiring", modifier = Modifier.weight(1f))
                StripDivider()
                StatCell(value = toBuyCount, label = "To buy", modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatCell(
    value: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StripDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(24.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

/** Eyebrow title and inline meta above one hairline card that holds compact rows. */
@Composable
private fun CompactSection(
    title: String,
    meta: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TipidEyebrow(text = title, modifier = Modifier.weight(1f))

            Text(
                text = meta,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                content = content
            )
        }
    }
}

/** Single-line row: dot, name, inline detail, right-aligned meta. */
@Composable
private fun CompactRow(
    title: String,
    detail: String,
    meta: String?,
    dotColor: Color?,
    showDivider: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (dotColor != null) {
                TipidStatusDot(color = dotColor)
            }

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            if (!meta.isNullOrBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (showDivider) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}

@Composable
private fun SpendBar(
    spent: Double,
    remainingEstimate: Double
) {
    if (spent + remainingEstimate <= 0.0) {
        return
    }

    val share = DiscoverLogic.spentShare(spent, remainingEstimate)

    Column(
        modifier = Modifier.padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Spent " + DiscoverLogic.formatPeso(spent),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = DiscoverLogic.formatPeso(remainingEstimate) + " still to buy",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(share)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onBackground)
            )
        }
    }

    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun MealIdeasRow(
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(
                role = androidx.compose.ui.semantics.Role.Button,
                onClickLabel = "Open Pantry meal ideas",
                onClick = onClick
            ),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.medium)
            ) {
                TipidArtwork(modifier = Modifier.fillMaxSize(), seed = 2)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Meal ideas",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "Recipes ranked by Pantry coverage, freshness and recorded prices.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuietNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 12.dp)
    )
}

@Composable
private fun MoreNote(hidden: Int) {
    if (hidden <= 0) {
        return
    }

    Text(
        text = "+$hidden more",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 10.dp)
    )
}

@Composable
private fun PantryExpiryRow(
    item: PantryItem,
    today: LocalDate,
    showDivider: Boolean
) {
    val dotColor = when (DiscoverLogic.urgency(today, item.expiryDate)) {
        ExpiryUrgency.EXPIRED -> MaterialTheme.colorScheme.error
        ExpiryUrgency.URGENT -> MaterialTheme.colorScheme.tertiary
        ExpiryUrgency.SOON -> MaterialTheme.colorScheme.secondary
        ExpiryUrgency.NONE -> MaterialTheme.colorScheme.outline
    }

    val frozen = if (item.isFrozen) " \u00B7 frozen" else ""

    CompactRow(
        title = item.name,
        detail = DiscoverLogic.formatQuantity(item.quantity) + " " +
            DiscoverLogic.formatUnit(item.unit.name) + frozen,
        meta = DiscoverLogic.expiryLabel(today, item.expiryDate),
        dotColor = dotColor,
        showDivider = showDivider
    )
}

@Composable
private fun GroceryRow(
    item: GroceryItem,
    showDivider: Boolean
) {
    CompactRow(
        title = item.name,
        detail = DiscoverLogic.formatQuantity(item.quantity) + " " +
            DiscoverLogic.formatUnit(item.unit.name),
        meta = item.estimatedPrice?.let { price -> DiscoverLogic.formatPeso(price) },
        dotColor = null,
        showDivider = showDivider
    )
}
