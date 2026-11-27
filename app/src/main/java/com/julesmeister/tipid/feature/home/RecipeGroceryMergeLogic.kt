package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.GrocerySource
import java.util.UUID

internal data class RecipeGroceryMergeResult(
    val writes: List<GroceryItem>,
    val createdCount: Int,
    val updatedCount: Int
)

internal object RecipeGroceryMergeLogic {
    private const val EPSILON = 0.0001

    fun merge(
        match: PantryRecipeMatch,
        existingItems: List<GroceryItem>,
        now: Long,
        idFactory: () -> String = { UUID.randomUUID().toString() }
    ): RecipeGroceryMergeResult {
        val originalIds = existingItems.map { it.id }.toSet()
        val remaining = existingItems.filterNot { it.isPurchased }
            .associateBy { it.id }.toMutableMap()
        val writes = linkedMapOf<String, GroceryItem>()

        for (missing in match.missingIngredients) {
            val required = missing.requiredQuantity
            val available = missing.availableQuantity
            val suggested = required - available
            if (!suggested.isFinite() || suggested <= EPSILON) continue

            val ingredient = missing.ingredient
            val key = PantryRecipeMatchingLogic.normalizeName(
                ingredient.productKey.ifBlank { ingredient.displayName }
            )
            val labelKey = PantryRecipeMatchingLogic.normalizeName(ingredient.displayName)
            val unit = missing.displayUnit
            val compatible = remaining.values.mapNotNull { item ->
                val itemKey = PantryRecipeMatchingLogic.normalizeName(item.name)
                if (itemKey.isBlank() || (itemKey != key && itemKey != labelKey)) {
                    return@mapNotNull null
                }
                val quantity = PantryRecipeMatchingLogic.convert(item.quantity, item.unit, unit)
                    ?: return@mapNotNull null
                if (!quantity.isFinite() || quantity <= 0.0) return@mapNotNull null
                item to quantity
            }

            val deficit = suggested - compatible.sumOf { it.second }
            if (deficit <= EPSILON) continue

            val estimate = missing.estimatedMissingSpend
                ?.takeIf { missing.missingPriceKnown && it.isFinite() && it >= 0.0 }
            val recipeRate = estimate?.div(suggested)
            val existing = compatible.maxByOrNull { it.second }?.first
            val item = if (existing == null) {
                GroceryItem(
                    id = idFactory(),
                    name = ingredient.displayName,
                    quantity = suggested,
                    unit = unit,
                    estimatedPrice = estimate,
                    actualPrice = null,
                    store = null,
                    isPurchased = false,
                    addToPantry = false,
                    purchasedAtEpochMillis = null,
                    createdAtEpochMillis = now,
                    updatedAtEpochMillis = now,
                    source = GrocerySource.RECIPE,
                    sourceRecipeId = match.recipe.id,
                    sourceRecipeName = match.recipe.name,
                    requiredQuantity = required,
                    pantryQuantityAtCreation = available,
                    suggestedPurchaseQuantity = suggested
                )
            } else {
                val add = requireNotNull(
                    PantryRecipeMatchingLogic.convert(deficit, unit, existing.unit)
                )
                val newQuantity = existing.quantity + add
                val newQuantityInRecipeUnit = requireNotNull(
                    PantryRecipeMatchingLogic.convert(newQuantity, existing.unit, unit)
                )
                val multipleRecipes = (existing.sourceRecipeId != null &&
                    existing.sourceRecipeId != match.recipe.id) ||
                    (existing.source == GrocerySource.MIXED && existing.sourceRecipeId == null)
                existing.copy(
                    quantity = newQuantity,
                    estimatedPrice = existing.estimatedPrice?.let {
                        it * (newQuantity / existing.quantity)
                    } ?: recipeRate?.times(newQuantityInRecipeUnit),
                    updatedAtEpochMillis = now,
                    source = if (existing.source == GrocerySource.RECIPE && !multipleRecipes) {
                        GrocerySource.RECIPE
                    } else {
                        GrocerySource.MIXED
                    },
                    sourceRecipeId = if (multipleRecipes) null else match.recipe.id,
                    sourceRecipeName = if (multipleRecipes) "Multiple recipes" else match.recipe.name,
                    requiredQuantity = if (multipleRecipes) null else
                        PantryRecipeMatchingLogic.convert(required, unit, existing.unit),
                    pantryQuantityAtCreation = if (multipleRecipes) null else
                        PantryRecipeMatchingLogic.convert(available, unit, existing.unit),
                    suggestedPurchaseQuantity = if (multipleRecipes) null else
                        PantryRecipeMatchingLogic.convert(suggested, unit, existing.unit)
                )
            }

            writes[item.id] = item
            remaining[item.id] = item
        }

        return RecipeGroceryMergeResult(
            writes = writes.values.toList(),
            createdCount = writes.keys.count { it !in originalIds },
            updatedCount = writes.keys.count { it in originalIds }
        )
    }
}
