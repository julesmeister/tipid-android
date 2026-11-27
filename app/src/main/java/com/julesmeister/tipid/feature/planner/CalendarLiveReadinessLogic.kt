package com.julesmeister.tipid.feature.planner

import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.feature.home.DevelopmentRecipeCatalog
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.home.PantryRecipeMatchingLogic
import com.julesmeister.tipid.feature.home.StorePricesLogic
import java.time.LocalDate

data class CalendarLiveReadiness(
    val coverage: Int,
    val missingIngredientCount: Int,
    val canCookNow: Boolean
) {
    val label: String
        get() = when {
            canCookNow -> "Ready to cook"
            missingIngredientCount == 1 -> "1 ingredient missing"
            else -> "$missingIngredientCount ingredients missing"
        }
}

object CalendarLiveReadinessLogic {
    private val noPrices = StorePricesLogic.build(emptyList())

    fun resolve(
        recipeId: String?,
        plannedServings: Int,
        pantryItems: List<PantryItem>,
        today: LocalDate,
        recipes: List<PantryRecipe> = DevelopmentRecipeCatalog.recipes
    ): CalendarLiveReadiness? {
        if (recipeId.isNullOrBlank() || plannedServings <= 0) return null
        val recipe = recipes.firstOrNull { it.id == recipeId } ?: return null
        if (recipe.servings <= 0) return null

        val multiplier = plannedServings.toDouble() / recipe.servings
        val match = PantryRecipeMatchingLogic.match(
            recipe = recipe.copy(
                servings = plannedServings,
                ingredients = recipe.ingredients.map { ingredient ->
                    ingredient.copy(quantity = ingredient.quantity * multiplier)
                }
            ),
            pantryItems = pantryItems,
            prices = noPrices,
            today = today
        )
        return CalendarLiveReadiness(
            coverage = match.weightedPantryCoverage,
            missingIngredientCount = match.missingIngredientCount,
            canCookNow = match.canCookNow
        )
    }
}
