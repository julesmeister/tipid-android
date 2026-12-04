package com.julesmeister.tipid.feature.grocery

import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.PantryRecipe
import java.time.LocalDate
import java.util.Locale

enum class GroceryReviewStatus { NOT_NEEDED, COVERED_BY_PANTRY, NEEDED }

/** One Grocery list item checked against the planned meals and the Pantry. Amounts use the item unit. */
data class GroceryReviewRow(
    val item: GroceryItem,
    val status: GroceryReviewStatus,
    val planNeed: Double,
    val pantryHas: Double,
    val meals: List<String>
)

/** Finds list items that are stale: no planned meal uses them, or the Pantry already covers them. */
object NextGroceryReviewLogic {
    fun key(value: String): String =
        value.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), " ").trim()

    private fun base(quantity: Double, unit: PantryUnit): Double = when (unit) {
        PantryUnit.KILOGRAM, PantryUnit.LITER -> quantity * 1000.0
        else -> quantity
    }

    private fun fromBase(quantity: Double, unit: PantryUnit): Double = when (unit) {
        PantryUnit.KILOGRAM, PantryUnit.LITER -> quantity / 1000.0
        else -> quantity
    }

    private fun family(unit: PantryUnit): String = when (unit) {
        PantryUnit.GRAM, PantryUnit.KILOGRAM -> "mass"
        PantryUnit.MILLILITER, PantryUnit.LITER -> "volume"
        else -> unit.name
    }

    fun build(
        plans: List<MealPlan>,
        recipes: List<PantryRecipe>,
        pantry: List<PantryItem>,
        groceries: List<GroceryItem>,
        from: LocalDate,
        to: LocalDate
    ): List<GroceryReviewRow> {
        val recipeMap = recipes.associateBy { it.id }
        val demand = mutableMapOf<String, Double>()
        val meals = mutableMapOf<String, List<String>>()
        plans.filter { !it.date.isBefore(from) && !it.date.isAfter(to) }.forEach { plan ->
            val recipe = recipeMap[plan.recipeId] ?: return@forEach
            val factor = plan.servings.toDouble() / recipe.servings.coerceAtLeast(1)
            recipe.ingredients.filter { !it.optional && it.quantity > 0.0 }.forEach { ingredient ->
                val group = key(ingredient.productKey) + "|" + family(ingredient.unit)
                demand[group] = (demand[group] ?: 0.0) + base(ingredient.quantity * factor, ingredient.unit)
                meals[group] = ((meals[group] ?: emptyList()) + recipe.name).distinct()
            }
        }
        return groceries.filter { !it.isPurchased }.map { item ->
            val group = key(item.name) + "|" + family(item.unit)
            val need = demand[group] ?: 0.0
            val have = pantry.filter {
                key(it.name) + "|" + family(it.unit) == group && it.quantity > 0.0 &&
                    (it.expiryDate == null || !it.expiryDate.isBefore(from))
            }.sumOf { base(it.quantity, it.unit) }
            val status = when {
                need <= 0.000001 -> GroceryReviewStatus.NOT_NEEDED
                have + 0.000001 >= need -> GroceryReviewStatus.COVERED_BY_PANTRY
                else -> GroceryReviewStatus.NEEDED
            }
            GroceryReviewRow(
                item = item,
                status = status,
                planNeed = fromBase(need, item.unit),
                pantryHas = fromBase(have, item.unit),
                meals = meals[group] ?: emptyList()
            )
        }.sortedWith(compareBy<GroceryReviewRow> { it.status.ordinal }.thenBy { it.item.name.lowercase(Locale.US) })
    }
}
