package com.julesmeister.tipid.feature.grocery

import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.home.PantryRecipeIngredient
import java.time.LocalDate
import java.util.Locale

/** A meal on the flow: a planned meal, or a gallery pick with no date. */
data class FlowMeal(val id: String, val title: String, val date: LocalDate?, val servings: Int, val recipeId: String?)

/** One ingredient across the range, in [unit]. Pantry is counted once for all meals. */
data class FlowIngredient(
    val key: String, val name: String, val unit: PantryUnit, val needed: Double, val inPantry: Double,
    val toBuy: Double, val leftover: Double, val mealIds: List<String>, val expiresSoon: Boolean
) {
    val shared: Boolean get() = mealIds.size > 1
    val covered: Boolean get() = toBuy <= 0.000001
}

/** How much one meal takes of one ingredient, and how much of that the pantry covers. */
data class FlowLink(val mealId: String, val ingredientKey: String, val amount: Double, val fromPantry: Double, val added: Boolean)

/** Pantry stock no meal in range uses, with saved recipes that could use it. */
data class FlowSpare(val item: PantryItem, val recipeCount: Int, val recipeNames: List<String>)

data class IngredientFlow(val meals: List<FlowMeal>, val ingredients: List<FlowIngredient>, val links: List<FlowLink>, val spare: List<FlowSpare>) {
    fun linksFor(mealId: String): List<FlowLink> = links.filter { it.mealId == mealId }
    fun linksTo(key: String): List<FlowLink> = links.filter { it.ingredientKey == key }
    fun ingredient(key: String): FlowIngredient? = ingredients.firstOrNull { it.key == key }
}

/** What-if edits for this session only. Saved recipes are not changed. */
data class FlowEdits(val added: Map<String, List<PantryRecipeIngredient>> = emptyMap(), val removed: Set<String> = emptySet()) {
    val count: Int get() = added.values.sumOf { it.size } + removed.size
    fun isRemoved(mealId: String, key: String): Boolean = (mealId + "|" + key) in removed
}

object IngredientFlowLogic {
    fun key(value: String): String = value.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), " ").trim()
    private fun family(unit: PantryUnit): String = when (unit) {
        PantryUnit.GRAM, PantryUnit.KILOGRAM -> "mass"
        PantryUnit.MILLILITER, PantryUnit.LITER -> "volume"
        else -> unit.name
    }
    private fun big(unit: PantryUnit): Boolean = unit == PantryUnit.KILOGRAM || unit == PantryUnit.LITER
    private fun toBase(q: Double, unit: PantryUnit): Double = if (big(unit)) q * 1000.0 else q
    private fun fromBase(q: Double, unit: PantryUnit): Double = if (big(unit)) q / 1000.0 else q
    fun groupKey(ingredient: PantryRecipeIngredient): String =
        key(ingredient.productKey.ifBlank { ingredient.displayName }) + "|" + family(ingredient.unit)

    fun build(meals: List<FlowMeal>, recipes: List<PantryRecipe>, pantry: List<PantryItem>,
        edits: FlowEdits = FlowEdits(), today: LocalDate = LocalDate.now()): IngredientFlow {
        val byId = recipes.associateBy { it.id }
        data class Raw(val mealId: String, val key: String, val name: String, val unit: PantryUnit, val base: Double, val added: Boolean, val date: LocalDate?)
        val raws = mutableListOf<Raw>()
        meals.forEach { meal ->
            val recipe = meal.recipeId?.let { byId[it] }
            val factor = if (recipe == null) 1.0 else meal.servings.toDouble() / recipe.servings.coerceAtLeast(1)
            val base = recipe?.ingredients.orEmpty().filter { !it.optional && it.quantity > 0.0 }.map { it to false }
            val extra = edits.added[meal.id].orEmpty().filter { it.quantity > 0.0 }.map { it to true }
            (base + extra).forEach { (ingredient, added) ->
                val group = groupKey(ingredient)
                if (!edits.isRemoved(meal.id, group)) {
                    val amount = ingredient.quantity * (if (added) 1.0 else factor)
                    raws += Raw(meal.id, group, ingredient.displayName, ingredient.unit, toBase(amount, ingredient.unit), added, meal.date)
                }
            }
        }
        val merged = raws.groupBy { it.mealId + "#" + it.key }.values.map { g -> g.first().copy(base = g.sumOf { it.base }, added = g.all { it.added }) }
        val links = mutableListOf<FlowLink>()
        val ingredients = merged.groupBy { it.key }.map { (group, rows) ->
            val unit = rows.first().unit
            val name = group.substringBefore("|")
            val kind = group.substringAfter("|")
            val stock = pantry.filter { key(it.name) == name && family(it.unit) == kind && it.quantity > 0.0 }
            val available = stock.sumOf { toBase(it.quantity, it.unit) }
            var left = available
            rows.sortedBy { it.date ?: LocalDate.MAX }.forEach { r ->
                val take = minOf(left, r.base)
                left -= take
                links += FlowLink(r.mealId, group, fromBase(r.base, unit), fromBase(take, unit), r.added)
            }
            val needed = rows.sumOf { it.base }
            val soon = stock.any { item -> item.expiryDate?.let { !it.isAfter(today.plusDays(3)) } == true }
            FlowIngredient(group, rows.first().name, unit, fromBase(needed, unit), fromBase(available, unit),
                fromBase((needed - available).coerceAtLeast(0.0), unit), fromBase((available - needed).coerceAtLeast(0.0), unit),
                rows.map { it.mealId }.distinct(), soon)
        }.sortedWith(compareByDescending<FlowIngredient> { it.mealIds.size }.thenBy { it.name.lowercase(Locale.US) })
        val used = ingredients.map { it.key.substringBefore("|") }.toSet()
        val spare = pantry.filter { it.quantity > 0.0 && key(it.name) !in used }.map { item ->
            val k = key(item.name)
            val users = recipes.filter { r -> r.ingredients.any { key(it.productKey.ifBlank { it.displayName }) == k || key(it.displayName) == k } }
            FlowSpare(item, users.size, users.map { it.name }.take(3))
        }.sortedWith(compareByDescending<FlowSpare> { it.recipeCount }.thenBy { it.item.expiryDate ?: LocalDate.MAX })
        return IngredientFlow(meals, ingredients, links, spare)
    }
}
