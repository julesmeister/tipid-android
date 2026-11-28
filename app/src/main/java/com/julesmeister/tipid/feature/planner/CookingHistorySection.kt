package com.julesmeister.tipid.feature.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidListBadge
import com.julesmeister.tipid.ui.components.TipidListDensity
import com.julesmeister.tipid.ui.components.TipidListEmpty
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListTone
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun CookingHistorySection(
    meals: List<CookingHistoryMeal>,
    modifier: Modifier = Modifier
) {
    // Tipid shared cooking history
    val recent = meals.take(8)

    if (recent.isEmpty()) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TipidEyebrow(text = "Cooking history")
            TipidListEmpty(
                title = "No cooked meals yet",
                message = "Complete a recipe-backed Calendar meal to record Pantry usage and actual cost."
            )
        }
        return
    }

    TipidListGroup(
        modifier = modifier,
        title = "Cooking history",
        count = recent.size,
        footer = if (meals.size > recent.size) {
            "Showing the 8 most recent cooked meals."
        } else {
            "Actual cost is calculated from the Pantry items used."
        }
    ) {
        recent.forEachIndexed { index, meal ->
            CookingHistoryMealRow(
                meal = meal,
                showDivider = index < recent.lastIndex
            )
        }
    }
}

@Composable
private fun CookingHistoryMealRow(
    meal: CookingHistoryMeal,
    showDivider: Boolean
) {
    val servings = meal.servings.toString() + if (meal.servings == 1) " serving" else " servings"
    val used = meal.ingredients.size.toString() +
        if (meal.ingredients.size == 1) " ingredient used" else " ingredients used"
    val missing = !meal.costComplete && meal.unknownCostCount > 0

    TipidListItem(
        title = meal.recipeName,
        overline = historyDate(meal.cookedAtEpochMillis),
        supporting = "$servings \u00B7 $used",
        value = historyCostValue(meal),
        valueSupporting = meal.costPerServing?.let { peso(it) + " / serving" }
            ?: if (meal.costComplete) "actual cost" else "known cost",
        tone = if (meal.costComplete) TipidListTone.Positive else TipidListTone.Warning,
        trailing = {
            if (missing) {
                TipidListBadge(
                    text = meal.unknownCostCount.toString() +
                        if (meal.unknownCostCount == 1) " cost missing" else " costs missing",
                    tone = TipidListTone.Warning
                )
            }
        },
        density = TipidListDensity.Comfortable,
        showDivider = showDivider
    )
}

internal fun historyCostLabel(
    meal: CookingHistoryMeal
): String {
    val actual = meal.actualCost
    return if (meal.costComplete && actual != null) {
        "Actual cost " + peso(actual)
    } else {
        "Known cost " + peso(meal.knownCost)
    }
}

private fun historyCostValue(
    meal: CookingHistoryMeal
): String {
    val actual = meal.actualCost
    return if (meal.costComplete && actual != null) peso(actual) else peso(meal.knownCost)
}

private fun historyDate(
    epochMillis: Long
): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))

private fun peso(
    value: Double
): String =
    String.format(Locale.US, "\u20B1%.2f", value)
