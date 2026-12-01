package com.julesmeister.tipid.feature.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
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
    val ratingModel: MealRatingViewModel = hiltViewModel()
    val ratings by ratingModel.ratings.collectAsState()
    var target: CookingHistoryMeal? by remember { mutableStateOf(null) }
    val historyModel: CookedMealsViewModel = hiltViewModel()
    var viewAll by rememberSaveable { mutableStateOf(false) }
    if (viewAll) CookingHistoryScreen(model = historyModel, onBack = { viewAll = false })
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
        actionLabel = "View all",
        onAction = { viewAll = true },
        footer = if (meals.size > recent.size) {
            "Showing the 8 most recent of " + meals.size + " cooked meals."
        } else {
            "Tap Rate to score a meal and add a review."
        }
    ) {
        recent.forEachIndexed { index, meal ->
            CookedSwipeRow(id = meal.id, onRemove = { historyModel.remove(meal.id) }) {
            CookingHistoryMealRow(
                meal = meal,
                rating = ratings.firstOrNull { it.cookedMealId == meal.id },
                showDivider = index < recent.lastIndex,
                onRate = { target = meal }
                )
                }
        }
    }
    CookedRemovedBar(model = historyModel)
    val active = target
    if (active != null) {
        val existing = ratings.firstOrNull { it.cookedMealId == active.id }
        val clearAction: () -> Unit = {
            ratingModel.clear(active.id)
            target = null
        }
        MealRatingSheet(
            mealName = active.recipeName,
            initialStars = existing?.stars ?: 0,
            initialReview = existing?.review.orEmpty(),
            onSave = { stars, review ->
                ratingModel.save(active.id, active.recipeId, active.recipeName, stars, review)
                target = null
            },
            onClear = if (existing != null) clearAction else null,
            onDismiss = { target = null }
        )
    }
}

@Composable
private fun CookingHistoryMealRow(
    meal: CookingHistoryMeal,
    rating: CookedMealRating?,
    showDivider: Boolean,
    onRate: () -> Unit
) {
    val servings = meal.servings.toString() + if (meal.servings == 1) " serving" else " servings"
    val used = meal.ingredients.size.toString() +
        if (meal.ingredients.size == 1) " ingredient used" else " ingredients used"
    val missing = !meal.costComplete && meal.unknownCostCount > 0
    val detail = servings + " \u00B7 " + used
    val note = rating?.review
    TipidListItem(
        title = meal.recipeName,
        overline = historyDate(meal.cookedAtEpochMillis),
        supporting = if (note != null) detail + "\n\u201C" + note + "\u201D" else detail,
        value = historyCostValue(meal),
        valueSupporting = meal.costPerServing?.let { peso(it) + " / serving" }
            ?: if (meal.costComplete) "actual cost" else "known cost",
        tone = if (meal.costComplete) TipidListTone.Positive else TipidListTone.Warning,
        trailing = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (missing) {
                    TipidListBadge(
                        text = meal.unknownCostCount.toString() +
                            if (meal.unknownCostCount == 1) " cost missing" else " costs missing",
                        tone = TipidListTone.Warning
                    )
                }
                RatingChip(stars = rating?.stars, onClick = onRate)
            }
        },
        density = TipidListDensity.Comfortable,
        showDivider = showDivider
    )
}

@Composable
private fun RatingChip(stars: Int?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = if (stars == null) "Rate" else "\u2605 " + stars,
        style = MaterialTheme.typography.labelMedium,
        color = if (stars == null) colors.onSurface else colors.tertiary,
        maxLines = 1,
        modifier = Modifier
            .clip(CircleShape)
            .background(colors.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    )
}

internal fun historyCostLabel(meal: CookingHistoryMeal): String {
    val actual = meal.actualCost
    return if (meal.costComplete && actual != null) {
        "Actual cost " + peso(actual)
    } else {
        "Known cost " + peso(meal.knownCost)
    }
}

private fun historyCostValue(meal: CookingHistoryMeal): String {
    val actual = meal.actualCost
    return if (meal.costComplete && actual != null) peso(actual) else peso(meal.knownCost)
}

private fun historyDate(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))

private fun peso(value: Double): String =
    String.format(Locale.US, "\u20B1%.2f", value)
