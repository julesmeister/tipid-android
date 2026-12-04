package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit

data class PantryRecipe(
    val id: String,
    val name: String,
    val category: String,
    val servings: Int,
    val ingredients: List<PantryRecipeIngredient>,
    val steps: List<String>,
    val artworkSeed: Int,
    /** Optional seconds each step takes, by step index. */
    val stepSeconds: Map<Int, Int> = emptyMap()
)

data class PantryRecipeIngredient(
    val productKey: String,
    val displayName: String,
    val quantity: Double,
    val unit: PantryUnit,
    val optional: Boolean = false
)

data class PantryRecipeIngredientMatch(
    val ingredient: PantryRecipeIngredient,
    val availableQuantity: Double,
    val requiredQuantity: Double,
    val matchedQuantity: Double,
    val displayUnit: PantryUnit,
    val pantryItems: List<PantryItem>,
    val isSatisfied: Boolean,
    val isMissing: Boolean,
    val hasUrgentStock: Boolean,
    val estimatedMissingSpend: Double?,
    val missingPriceKnown: Boolean
)

data class PantryRecipeMatch(
    val recipe: PantryRecipe,
    val ingredients: List<PantryRecipeIngredientMatch>,
    val weightedPantryCoverage: Int,
    val missingIngredientCount: Int,
    val expiringIngredientsUsed: Int,
    val canCookNow: Boolean,
    val estimatedAdditionalSpend: Double,
    val unknownPriceCount: Int,
    val recommendationScore: Int
) {
    val availableIngredients:
        List<PantryRecipeIngredientMatch>
        get() = ingredients.filter { it.availableQuantity > 0.0 }

    val missingIngredients:
        List<PantryRecipeIngredientMatch>
        get() = ingredients.filter { it.isMissing }
}

data class PantryRecipeRecommendations(
    val useTheseFirst: List<PantryRecipeMatch>,
    val cookNow: List<PantryRecipeMatch>,
    val almostThere: List<PantryRecipeMatch>,
    val all: List<PantryRecipeMatch> = emptyList()
) {
    val isEmpty: Boolean
        get() =
            useTheseFirst.isEmpty() &&
                cookNow.isEmpty() &&
                almostThere.isEmpty() &&
                all.isEmpty()
}
