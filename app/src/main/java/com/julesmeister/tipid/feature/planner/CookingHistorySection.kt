package com.julesmeister.tipid.feature.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidMetadata
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun CookingHistorySection(
    meals: List<CookingHistoryMeal>,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme
                .outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement =
                Arrangement.spacedBy(12.dp)
        ) {
            TipidEyebrow(
                text = "Cooking history"
            )

            Text(
                text =
                    if (meals.isEmpty()) {
                        "No cooked meals yet"
                    } else {
                        "Meals and Pantry usage"
                    },
                style =
                    MaterialTheme.typography
                        .titleMedium
            )

            if (meals.isEmpty()) {
                TipidMetadata(
                    text =
                        "Complete a recipe-backed Calendar meal to record Pantry consumption.",
                    maxLines = 3
                )
            } else {
                meals.take(8)
                    .forEachIndexed {
                            mealIndex,
                            meal ->

                        if (mealIndex > 0) {
                            HorizontalDivider(
                                color =
                                    MaterialTheme
                                        .colorScheme
                                        .outlineVariant
                            )
                        }

                        CookingHistoryMealRow(
                            meal = meal
                        )
                    }
            }
        }
    }
}

@Composable
private fun CookingHistoryMealRow(
    meal: CookingHistoryMeal
) {
    Column(
        verticalArrangement =
            Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = meal.recipeName,
            style =
                MaterialTheme.typography
                    .titleSmall
        )

        TipidMetadata(
            text =
                historyDate(
                    meal.cookedAtEpochMillis
                ) +
                    " · " +
                    meal.servings +
                    if (meal.servings == 1) {
                        " serving"
                    } else {
                        " servings"
                    },
            maxLines = 2
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement =
                Arrangement.SpaceBetween
        ) {
            Text(
                text =
                    historyCostLabel(meal),
                style =
                    MaterialTheme.typography
                        .labelLarge
            )

            meal.costPerServing?.let {
                Text(
                    text =
                        peso(it) +
                            " / serving",
                    style =
                        MaterialTheme.typography
                            .labelMedium,
                    color =
                        MaterialTheme.colorScheme
                            .onSurfaceVariant
                )
            }
        }

        meal.ingredients.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.SpaceBetween
            ) {
                Column(
                    modifier =
                        Modifier.weight(1f)
                ) {
                    Text(
                        text =
                            row.ingredientName,
                        style =
                            MaterialTheme.typography
                                .bodyMedium
                    )

                    TipidMetadata(
                        text =
                            formatQuantity(
                                row.quantity
                            ) +
                                " " +
                                row.unit +
                                " used",
                        maxLines = 2
                    )
                }

                Text(
                    text =
                        row.cost?.let(::peso)
                            ?: "Cost unavailable",
                    style =
                        MaterialTheme.typography
                            .bodySmall,
                    color =
                        MaterialTheme.colorScheme
                            .onSurfaceVariant
                )
            }
        }

        if (
            !meal.costComplete &&
            meal.unknownCostCount > 0
        ) {
            Text(
                text =
                    "Known cost: " +
                        peso(meal.knownCost) +
                        " · " +
                        meal.unknownCostCount +
                        if (
                            meal.unknownCostCount == 1
                        ) {
                            " ingredient cost unavailable"
                        } else {
                            " ingredient costs unavailable"
                        },
                style =
                    MaterialTheme.typography
                        .bodySmall,
                color =
                    MaterialTheme.colorScheme
                        .onSurfaceVariant
            )
        }
    }
}

internal fun historyCostLabel(
    meal: CookingHistoryMeal
): String =
    if (
        meal.costComplete &&
        meal.actualCost != null
    ) {
        "Actual cost " +
            peso(meal.actualCost)
    } else {
        "Known cost " +
            peso(meal.knownCost)
    }

private fun historyDate(
    epochMillis: Long
): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(
            DateTimeFormatter.ofPattern(
                "MMM d, yyyy",
                Locale.US
            )
        )

private fun peso(
    value: Double
): String =
    String.format(
        Locale.US,
        "₱%.2f",
        value
    )

private fun formatQuantity(
    value: Double
): String =
    if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        BigDecimal.valueOf(value)
            .stripTrailingZeros()
            .toPlainString()
    }
