package com.julesmeister.tipid.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.PantryItem
import java.text.NumberFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreenContent(
        uiState = uiState,
        modifier = modifier
    )
}

@Composable
private fun HomeScreenContent(
    uiState: HomeUiState,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier.padding(
                    top = 24.dp,
                    bottom = 4.dp
                )
            ) {
                Text(
                    text = "Magandang araw 👋",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Let's eat smart today.",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (uiState.isLoading) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            GroceryBudgetCard(
                estimatedRemaining = uiState.estimatedGroceryTotal,
                actualSpent = uiState.actualSpentTotal,
                savings = uiState.grocerySavings
            )
        }

        item {
            PantrySummaryCard(
                itemCount = uiState.pantryItemCount,
                expiringCount = uiState.expiringItemCount
            )
        }

        item {
            GroceryProgressCard(
                remainingCount = uiState.remainingGroceryCount,
                purchasedCount = uiState.purchasedGroceryCount
            )
        }

        if (uiState.expiringItems.isNotEmpty()) {
            item {
                SectionTitle(
                    title = "Use these ingredients soon"
                )
            }

            items(
                items = uiState.expiringItems.take(3),
                key = PantryItem::id
            ) { item ->
                ExpiringPantryItemCard(
                    item = item
                )
            }
        }

        if (uiState.remainingGroceryItems.isNotEmpty()) {
            item {
                SectionTitle(
                    title = "Still on your grocery list"
                )
            }

            items(
                items = uiState.remainingGroceryItems.take(3),
                key = GroceryItem::id
            ) { item ->
                GroceryPreviewCard(
                    item = item
                )
            }
        }

        if (
            uiState.pantryItemCount == 0 &&
            uiState.remainingGroceryItems.isEmpty() &&
            !uiState.isLoading
        ) {
            item {
                EmptyHomeCard()
            }
        }

        item {
            TipidSuggestionCard(
                uiState = uiState
            )
        }

        item {
            Spacer(
                modifier = Modifier.height(24.dp)
            )
        }
    }
}

@Composable
private fun GroceryBudgetCard(
    estimatedRemaining: Double,
    actualSpent: Double,
    savings: Double
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Grocery overview",
                style = MaterialTheme.typography.labelLarge,
                color =
                    MaterialTheme.colorScheme.onPrimaryContainer
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.SpaceBetween
            ) {
                BudgetValue(
                    label = "Still needed",
                    value = formatCurrency(estimatedRemaining)
                )

                BudgetValue(
                    label = "Actual spent",
                    value = formatCurrency(actualSpent)
                )
            }

            if (actualSpent > 0.0) {
                Surface(
                    color = if (savings >= 0.0) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (savings >= 0.0) {
                            "₱${formatPlainAmount(savings)} below estimate"
                        } else {
                            "₱${formatPlainAmount(-savings)} above estimate"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (savings >= 0.0) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 8.dp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetValue(
    label: String,
    value: String
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color =
                MaterialTheme.colorScheme.onPrimaryContainer.copy(
                    alpha = 0.72f
                )
        )

        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color =
                MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun PantrySummaryCard(
    itemCount: Int,
    expiringCount: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Your pantry",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = if (itemCount == 1) {
                        "1 ingredient available"
                    } else {
                        "$itemCount ingredients available"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (expiringCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "$expiringCount expiring",
                        style = MaterialTheme.typography.labelMedium,
                        color =
                            MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(
                            horizontal = 12.dp,
                            vertical = 8.dp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun GroceryProgressCard(
    remainingCount: Int,
    purchasedCount: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Shopping progress",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$remainingCount remaining",
                    style = MaterialTheme.typography.bodyLarge
                )

                Text(
                    text = "$purchasedCount purchased",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(
    title: String
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun ExpiringPantryItemCard(
    item: PantryItem
) {
    val expiryText = item.expiryDate
        ?.let(::formatExpiry)
        ?: "No expiry date"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color =
                        MaterialTheme.colorScheme.onErrorContainer
                )

                Text(
                    text = formatPantryQuantity(item),
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                        MaterialTheme.colorScheme.onErrorContainer
                            .copy(alpha = 0.76f)
                )
            }

            Text(
                text = expiryText,
                style = MaterialTheme.typography.labelLarge,
                color =
                    MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
private fun GroceryPreviewCard(
    item: GroceryItem
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = formatGroceryQuantity(item),
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = item.estimatedPrice?.let { price ->
                    "~${formatCurrency(price)}"
                } ?: "No estimate",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EmptyHomeCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Start building your Tipid kitchen",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Add pantry ingredients or create your first " +
                        "grocery item to begin tracking food and spending.",
                style = MaterialTheme.typography.bodyMedium,
                color =
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TipidSuggestionCard(
    uiState: HomeUiState
) {
    val title: String
    val message: String

    when {
        uiState.expiringItems.isNotEmpty() -> {
            val firstItem = uiState.expiringItems.first()

            title = "Use ${firstItem.name} first"
            message =
                "${firstItem.name} is expiring soon. " +
                        "Prioritize a meal that uses it before buying " +
                        "replacement ingredients."
        }

        uiState.remainingGroceryItems.isNotEmpty() -> {
            title = "Finish your shopping list"
            message =
                "You still have ${uiState.remainingGroceryCount} " +
                        "grocery items worth approximately " +
                        "${formatCurrency(uiState.estimatedGroceryTotal)}."
        }

        uiState.pantryItemCount > 0 -> {
            title = "Plan from your pantry"
            message =
                "You have ${uiState.pantryItemCount} ingredients " +
                        "available. Build your next meal around ingredients " +
                        "you already own."
        }

        else -> {
            title = "Add your first ingredient"
            message =
                "Once Pantry contains ingredients, Tipid can highlight " +
                        "expiring food and connect purchases to meal planning."
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color =
                    MaterialTheme.colorScheme.onTertiaryContainer
            )

            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color =
                    MaterialTheme.colorScheme.onTertiaryContainer
                        .copy(alpha = 0.82f)
            )
        }
    }
}

private fun formatPantryQuantity(
    item: PantryItem
): String {
    return "${formatQuantityNumber(item.quantity)} " +
            item.unit.abbreviation
}

private fun formatGroceryQuantity(
    item: GroceryItem
): String {
    return "${formatQuantityNumber(item.quantity)} " +
            item.unit.abbreviation
}

private fun formatQuantityNumber(
    quantity: Double
): String {
    return if (quantity % 1.0 == 0.0) {
        quantity.toInt().toString()
    } else {
        quantity.toString()
    }
}

private fun formatExpiry(
    expiryDate: LocalDate
): String {
    val days = ChronoUnit.DAYS.between(
        LocalDate.now(),
        expiryDate
    )

    return when {
        days < 0L -> "Expired"
        days == 0L -> "Today"
        days == 1L -> "Tomorrow"
        else -> "In $days days"
    }
}

private fun formatCurrency(
    amount: Double
): String {
    return CURRENCY_FORMATTER.format(amount)
}

private fun formatPlainAmount(
    amount: Double
): String {
    return NUMBER_FORMATTER.format(amount)
}

private val CURRENCY_FORMATTER: NumberFormat =
    NumberFormat.getCurrencyInstance(
        Locale.Builder()
            .setLanguage("en")
            .setRegion("PH")
            .build()
    )

private val NUMBER_FORMATTER: NumberFormat =
    NumberFormat.getNumberInstance(
        Locale.Builder()
            .setLanguage("en")
            .setRegion("PH")
            .build()
    )