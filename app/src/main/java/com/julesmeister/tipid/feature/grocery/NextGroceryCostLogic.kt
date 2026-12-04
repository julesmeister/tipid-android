package com.julesmeister.tipid.feature.grocery

import com.julesmeister.tipid.data.local.purchase.PriceObservationEntity
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.feature.home.PantryRecipe
import java.time.LocalDate

data class CostStep(val label: String, val detail: String, val amount: Double, val isTotal: Boolean = false)

/** Walks from the Week view total to the Trip estimate. Non-total steps add up exactly. */
data class NextGroceryCostBreakdown(val weekTotal: Double, val tripTotal: Double, val steps: List<CostStep>) {
    val gap: Double get() = weekTotal - tripTotal
    val differs: Boolean get() = kotlin.math.abs(gap) >= 1.0
}

object NextGroceryCostLogic {
    fun needs(plans: List<MealPlan>, recipes: List<PantryRecipe>): List<NextGrocerySuggestion> {
        val byId = recipes.associateBy { it.id }
        return plans.flatMap { plan ->
            val recipe = byId[plan.recipeId] ?: return@flatMap emptyList<NextGrocerySuggestion>()
            val factor = plan.servings.toDouble() / recipe.servings.coerceAtLeast(1)
            recipe.ingredients.filter { !it.optional && it.quantity > 0.0 }.map {
                NextGrocerySuggestion(it.displayName, it.quantity * factor, it.unit,
                    NextGroceryPriority.MEAL_PLAN, "Planned meal", listOf(recipe.name))
            }
        }
    }

    private fun cost(plans: List<MealPlan>, recipes: List<PantryRecipe>, prices: List<PriceObservationEntity>): Double =
        if (plans.isEmpty()) 0.0 else NextGroceryPricing.estimate(needs(plans, recipes), prices).lowestRecordedTotal

    private fun byDay(plans: List<MealPlan>, recipes: List<PantryRecipe>, prices: List<PriceObservationEntity>): Double =
        plans.groupBy { it.date }.values.sumOf { cost(it, recipes, prices) }

    private fun count(n: Int, word: String): String = n.toString() + " " + word + (if (n == 1) "" else "s")

    fun build(
        today: LocalDate, weekStart: LocalDate, weekPlans: List<MealPlan>, picked: List<MealPlan>,
        recipes: List<PantryRecipe>, prices: List<PriceObservationEntity>,
        toBuy: NextGroceryPriceSummary, listed: List<GroceryItem>
    ): NextGroceryCostBreakdown {
        val end = weekStart.plusDays(6)
        val inWeek = weekPlans.filter { it.recipeId != null && !it.date.isBefore(weekStart) && !it.date.isAfter(end) }
        val from = maxOf(weekStart, today)
        val earlier = inWeek.filter { it.date.isBefore(from) }
        val upcoming = inWeek.filter { !it.date.isBefore(from) }
        val week = byDay(inWeek, recipes, prices)
        val past = byDay(earlier, recipes, prices)
        val upcomingCost = cost(upcoming, recipes, prices)
        val withPicked = cost(upcoming + picked, recipes, prices)
        val listedTotal = listed.sumOf { it.estimatedPrice ?: 0.0 }
        val unpriced = listed.count { it.estimatedPrice == null }
        val trip = toBuy.lowestRecordedTotal + listedTotal
        val steps = listOf(
            CostStep("Week view", count(inWeek.size, "meal") + " on the calendar, every ingredient priced in full", week, true),
            CostStep("Days already past", count(earlier.size, "meal") + " before today are not part of the next trip", -past),
            CostStep("Shared ingredients", "Ingredients used on several days are combined and bought once", -((week - past) - upcomingCost)),
            CostStep("Meals picked above", count(picked.size, "meal") + " from the gallery, not on the calendar", withPicked - upcomingCost),
            CostStep("Already covered", "Pantry stock and items already on your list are not bought twice", -(withPicked - toBuy.lowestRecordedTotal)),
            CostStep("Your Grocery list", count(listed.size, "item") + (if (unpriced > 0) ", " + unpriced + " without a price" else ""), listedTotal),
            CostStep("Trip estimate", "What the next trip should cost", trip, true)
        )
        return NextGroceryCostBreakdown(week, trip, steps)
    }
}
