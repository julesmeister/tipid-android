package com.julesmeister.tipid.feature.grocery

import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.PantryRecipe
import java.time.LocalDate
import java.util.Locale

enum class NextGroceryPriority { BUY_FIRST, MEAL_PLAN, SKIP }

data class NextGrocerySuggestion(
    val name: String,
    val quantity: Double,
    val unit: PantryUnit,
    val priority: NextGroceryPriority,
    val reason: String,
    val recipeNames: List<String>
)

object NextGroceryLogic {
    private fun key(value: String): String =
        value.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), " ").trim()

    private fun base(quantity: Double, unit: PantryUnit): Double = when (unit) {
        PantryUnit.KILOGRAM, PantryUnit.LITER -> quantity * 1000.0
        else -> quantity
    }

    private fun family(unit: PantryUnit): String = when (unit) {
        PantryUnit.GRAM, PantryUnit.KILOGRAM -> "mass"
        PantryUnit.MILLILITER, PantryUnit.LITER -> "volume"
        else -> unit.name
    }

    private fun fromBase(quantity: Double, unit: PantryUnit): Double = when (unit) {
        PantryUnit.KILOGRAM, PantryUnit.LITER -> quantity / 1000.0
        else -> quantity
    }

    fun build(
        today: LocalDate,
        plans: List<MealPlan>,
        recipes: List<PantryRecipe>,
        pantry: List<PantryItem>,
        groceries: List<GroceryItem>,
        from: LocalDate = today,
        to: LocalDate = today.plusDays(7)
    ): List<NextGrocerySuggestion> {
        val recipeMap = recipes.associateBy { it.id }
        data class Demand(
            val name: String,
            val unit: PantryUnit,
            val amount: Double,
            val recipes: List<String>,
            val earliest: LocalDate
        )
        val demands = mutableMapOf<String, Demand>()
        plans.filter { !it.date.isBefore(from) && !it.date.isAfter(to) }
            .forEach { plan ->
                val recipe = recipeMap[plan.recipeId] ?: return@forEach
                val factor = plan.servings.toDouble() / recipe.servings.coerceAtLeast(1)
                recipe.ingredients.filter { !it.optional && it.quantity > 0.0 }
                    .forEach { ingredient ->
                        val normalized = key(ingredient.productKey)
                        val group = normalized + "|" + family(ingredient.unit)
                        val previous = demands[group]
                        val amount = base(ingredient.quantity * factor, ingredient.unit)
                        demands[group] = Demand(
                            name = ingredient.displayName,
                            unit = previous?.unit ?: ingredient.unit,
                            amount = (previous?.amount ?: 0.0) + amount,
                            recipes = ((previous?.recipes ?: emptyList()) + recipe.name).distinct(),
                            earliest = minOf(previous?.earliest ?: plan.date, plan.date)
                        )
                    }
            }
        return demands.map { (group, demand) ->
            val normalized = group.substringBefore("|")
            val kind = family(demand.unit)
            val available = pantry.filter {
                key(it.name) == normalized && family(it.unit) == kind &&
                    it.quantity > 0.0 &&
                    (it.expiryDate == null || !it.expiryDate.isBefore(demand.earliest))
            }.sumOf { base(it.quantity, it.unit) }
            val queued = groceries.filter {
                !it.isPurchased && key(it.name) == normalized && family(it.unit) == kind
            }.sumOf { base(it.quantity, it.unit) }
            val shortage = (demand.amount - available - queued).coerceAtLeast(0.0)
            val priority = when {
                shortage <= 0.000001 -> NextGroceryPriority.SKIP
                !demand.earliest.isAfter(today.plusDays(3)) ->
                    NextGroceryPriority.BUY_FIRST
                else -> NextGroceryPriority.MEAL_PLAN
            }
            NextGrocerySuggestion(
                name = demand.name,
                quantity = fromBase(shortage, demand.unit),
                unit = demand.unit,
                priority = priority,
                reason = if (priority == NextGroceryPriority.SKIP)
                    "Already covered by Pantry or Grocery"
                else "Needed for planned meals",
                recipeNames = demand.recipes
            )
        }.sortedWith(compareBy<NextGrocerySuggestion> { it.priority.ordinal }
            .thenBy { it.name.lowercase(Locale.US) })
    }
}
