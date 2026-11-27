package com.julesmeister.tipid.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.julesmeister.tipid.ui.components.TipidEditorialCard
import com.julesmeister.tipid.ui.components.TipidFullScreenLoading
import com.julesmeister.tipid.ui.components.TipidListRow
import com.julesmeister.tipid.ui.components.TipidScreen
import com.julesmeister.tipid.ui.components.TipidSearchField
import com.julesmeister.tipid.ui.components.TipidSection
import com.julesmeister.tipid.ui.components.TipidStatusDot
import com.julesmeister.tipid.ui.icons.TipidIcons
import com.julesmeister.tipid.ui.theme.TipidThemeTokens
import java.time.LocalDate
import java.time.LocalTime

// Artwork is always light-toned, so overlay text uses fixed ink in both themes.
private val ArtworkInk = Color(0xFF1A1A18)
private val ArtworkInkSoft = Color(0xFF4A4740)

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var query by rememberSaveable { mutableStateOf("") }

    val today = remember { LocalDate.now() }
    val greeting = remember { DiscoverLogic.greeting(LocalTime.now().hour) }
    val dateLine = remember(today) { DiscoverLogic.dateLine(today) }

    val sortedExpiring = remember(uiState.expiringItems) {
        DiscoverLogic.filterPantry(uiState.expiringItems, "")
    }

    val expiringItems = remember(uiState.expiringItems, query) {
        DiscoverLogic.filterPantry(uiState.expiringItems, query)
    }

    val groceryItems = remember(uiState.remainingGroceryItems, query) {
        DiscoverLogic.filterGroceries(uiState.remainingGroceryItems, query)
    }

    if (uiState.isLoading) {
        TipidFullScreenLoading(message = "Checking your pantry...")
        return
    }

    TipidScreen {
        item {
            DiscoverHeader(dateLine = dateLine, greeting = greeting)
        }

        item {
            TipidSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Search ingredients or groceries",
                leadingIcon = {
                    Icon(
                        imageVector = TipidIcons.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            )
        }

        if (query.isBlank()) {
            item {
                KitchenHero(items = sortedExpiring)
            }
        }

        item {
            SummaryStrip(
                pantryCount = uiState.pantryItemCount,
                expiringCount = uiState.expiringItems.size,
                toBuyCount = uiState.remainingGroceryItems.size
            )
        }

        item {
            TipidSection(
                title = "USE SOON",
                supportingText = "Within the next 7 days"
            ) {
                if (expiringItems.isEmpty()) {
                    QuietNote(
                        if (query.isBlank()) {
                            "Nothing is expiring this week."
                        } else {
                            "No expiring ingredients match \"$query\"."
                        }
                    )
                } else {
                    Column {
                        expiringItems.forEachIndexed { index, item ->
                            PantryExpiryRow(
                                item = item,
                                today = today,
                                showDivider = index < expiringItems.lastIndex
                            )
                        }
                    }
                }
            }
        }

        item {
            TipidSection(
                title = "SHOPPING",
                supportingText = "${uiState.remainingGroceryItems.size} items left to buy"
            ) {
                SpendBar(
                    spent = uiState.actualSpentTotal,
                    remainingEstimate = uiState.estimatedGroceryTotal
                )

                if (groceryItems.isEmpty()) {
                    QuietNote(
                        if (query.isBlank()) {
                            "Your shopping list is clear."
                        } else {
                            "No grocery items match \"$query\"."
                        }
                    )
                } else {
                    val visible = groceryItems.take(5)
                    Column {
                        visible.forEachIndexed { index, item ->
                            GroceryRow(item = item, showDivider = index < visible.lastIndex)
                        }
                    }
                }
            }
        }

        item {
            MealIdeasCard()
        }
    }
}

@Composable
private fun DiscoverHeader(
    dateLine: String,
    greeting: String
) {
    Column(
        modifier = Modifier.padding(top = TipidThemeTokens.spacing.small),
        verticalArrangement = Arrangement.spacedBy(TipidThemeTokens.spacing.micro)
    ) {
        Text(
            text = dateLine,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.4.sp
        )

        Text(
            text = greeting,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )

        Text(
            text = "Make the most of what you have.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun KitchenHero(
    items: List<PantryItem>
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f)
            .clip(MaterialTheme.shapes.extraLarge)
    ) {
        TipidArtwork(
            modifier = Modifier.fillMaxSize(),
            seed = items.size
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(TipidThemeTokens.spacing.large),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "YOUR KITCHEN TODAY",
                style = MaterialTheme.typography.labelSmall,
                color = ArtworkInkSoft,
                letterSpacing = 1.4.sp
            )

            Text(
                text = DiscoverLogic.heroTitle(items.size),
                style = MaterialTheme.typography.headlineSmall,
                color = ArtworkInk
            )

            Text(
                text = DiscoverLogic.heroSubtitle(items),
                style = MaterialTheme.typography.bodyMedium,
                color = ArtworkInkSoft,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SummaryStrip(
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = TipidThemeTokens.spacing.medium),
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

@Composable
private fun StatCell(
    value: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StripDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(32.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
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

    Column(verticalArrangement = Arrangement.spacedBy(TipidThemeTokens.spacing.extraSmall)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Spent " + DiscoverLogic.formatPeso(spent),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground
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
}

@Composable
private fun MealIdeasCard() {
    TipidEditorialCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(TipidThemeTokens.spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(MaterialTheme.shapes.medium)
            ) {
                TipidArtwork(modifier = Modifier.fillMaxSize(), seed = 2)
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Meal ideas",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "Recipes matched to what's in your pantry are on the way.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuietNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = TipidThemeTokens.spacing.small)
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

    TipidListRow(
        title = item.name,
        supportingText =
            DiscoverLogic.formatQuantity(item.quantity) + " " +
                DiscoverLogic.formatUnit(item.unit.name) +
                if (item.isFrozen) " \u00B7 frozen" else "",
        metadata = DiscoverLogic.expiryLabel(today, item.expiryDate),
        leading = { TipidStatusDot(color = dotColor) },
        showDivider = showDivider
    )
}

@Composable
private fun GroceryRow(
    item: GroceryItem,
    showDivider: Boolean
) {
    TipidListRow(
        title = item.name,
        supportingText =
            DiscoverLogic.formatQuantity(item.quantity) + " " +
                DiscoverLogic.formatUnit(item.unit.name),
        metadata = item.estimatedPrice?.let { DiscoverLogic.formatPeso(it) },
        showDivider = showDivider
    )
}
