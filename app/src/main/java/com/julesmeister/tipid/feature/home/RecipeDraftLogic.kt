package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.PantryUnit
import java.util.Locale
import java.util.UUID

data class RecipeIngredientDraft(
    val name: String,
    val quantity: String,
    val unit: PantryUnit,
    val optional: Boolean = false
)

data class RecipeDraft(
    val name: String,
    val category: String,
    val servings: String,
    val ingredients: List<RecipeIngredientDraft>,
    val steps: List<String>
)

sealed interface RecipeDraftResult {
    data class Valid(val recipe: PantryRecipe) : RecipeDraftResult
    data class Invalid(val errors: List<String>) : RecipeDraftResult
}

/** Validation and mapping for user-created recipes. Pure, so it is unit tested. */
object RecipeDraftLogic {
    const val USER_PREFIX = "user-"
    const val MAX_SERVINGS = 50
    const val MAX_INGREDIENTS = 40

    fun isUserRecipe(id: String): Boolean = id.startsWith(USER_PREFIX)
    fun newId(): String = USER_PREFIX + UUID.randomUUID().toString()
    fun productKey(name: String): String = name.trim().lowercase(Locale.US)
    fun artworkSeed(name: String): Int = (productKey(name).hashCode() and 0x7fffffff) % 997

    fun blank(): RecipeDraft = RecipeDraft(
        name = "",
        category = "",
        servings = "2",
        ingredients = listOf(RecipeIngredientDraft("", "", PantryUnit.GRAM)),
        steps = listOf("")
    )

    fun fromRecipe(recipe: PantryRecipe): RecipeDraft = RecipeDraft(
        name = recipe.name,
        category = recipe.category,
        servings = recipe.servings.toString(),
        ingredients = recipe.ingredients.map {
            RecipeIngredientDraft(it.displayName, formatQuantity(it.quantity), it.unit, it.optional)
        },
        steps = recipe.steps.ifEmpty { listOf("") }
    )

    fun formatQuantity(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

    fun parseQuantity(text: String): Double? {
        val value = text.trim().replace(",", ".").toDoubleOrNull() ?: return null
        return if (value.isFinite() && value > 0.0) value else null
    }

    fun validate(draft: RecipeDraft, id: String, artworkSeed: Int): RecipeDraftResult {
        val errors = mutableListOf<String>()
        val name = draft.name.trim()
        if (name.isEmpty()) errors.add("Give the recipe a name.")
        val servings = draft.servings.trim().toIntOrNull()
        if (servings == null || servings < 1 || servings > MAX_SERVINGS) {
            errors.add("Servings must be a whole number from 1 to " + MAX_SERVINGS + ".")
        }
        val filled = draft.ingredients.filter { it.name.isNotBlank() || it.quantity.isNotBlank() }
        if (filled.isEmpty()) errors.add("Add at least one ingredient.")
        if (filled.size > MAX_INGREDIENTS) errors.add("Use at most " + MAX_INGREDIENTS + " ingredients.")
        val ingredients = mutableListOf<PantryRecipeIngredient>()
        filled.forEachIndexed { index, row ->
            val label = "Ingredient " + (index + 1)
            val quantity = parseQuantity(row.quantity)
            if (row.name.isBlank()) {
                errors.add(label + " needs a name.")
            } else if (quantity == null) {
                errors.add(label + " needs a quantity above 0.")
            } else {
                ingredients.add(
                    PantryRecipeIngredient(
                        productKey = productKey(row.name),
                        displayName = row.name.trim(),
                        quantity = quantity,
                        unit = row.unit,
                        optional = row.optional
                    )
                )
            }
        }
        val count = servings ?: return RecipeDraftResult.Invalid(errors)
        if (errors.isNotEmpty()) return RecipeDraftResult.Invalid(errors)
        val steps = draft.steps.map { it.trim() }.filter { it.isNotEmpty() }
        val category = draft.category.trim().ifEmpty { "My recipe" }
        return RecipeDraftResult.Valid(
            PantryRecipe(id, name, category, count, ingredients, steps, artworkSeed)
        )
    }
}
