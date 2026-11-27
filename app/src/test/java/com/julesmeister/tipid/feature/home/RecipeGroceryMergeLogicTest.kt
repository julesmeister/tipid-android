package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.GrocerySource
import com.julesmeister.tipid.domain.model.PantryUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeGroceryMergeLogicTest {
    private fun match(estimate: Double? = 18.0): PantryRecipeMatch {
        val ingredient = PantryRecipeIngredient("rice", "Rice", 500.0, PantryUnit.GRAM)
        val row = PantryRecipeIngredientMatch(
            ingredient = ingredient,
            availableQuantity = 200.0,
            requiredQuantity = 500.0,
            matchedQuantity = 200.0,
            displayUnit = PantryUnit.GRAM,
            pantryItems = emptyList(),
            isSatisfied = false,
            isMissing = true,
            hasUrgentStock = false,
            estimatedMissingSpend = estimate,
            missingPriceKnown = estimate != null
        )
        return PantryRecipeMatch(
            recipe = PantryRecipe("rice-dinner", "Rice dinner", "Test", 2, listOf(ingredient), listOf("Cook"), 1),
            ingredients = listOf(row),
            weightedPantryCoverage = 40,
            missingIngredientCount = 1,
            expiringIngredientsUsed = 0,
            canCookNow = false,
            estimatedAdditionalSpend = estimate ?: 0.0,
            unknownPriceCount = if (estimate == null) 1 else 0,
            recommendationScore = 40
        )
    }

    private fun grocery(quantity: Double, unit: PantryUnit, purchased: Boolean = false) =
        GroceryItem(
            id = "existing",
            name = "Rice",
            quantity = quantity,
            unit = unit,
            estimatedPrice = null,
            actualPrice = null,
            store = null,
            isPurchased = purchased,
            addToPantry = false,
            purchasedAtEpochMillis = null,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )

    @Test
    fun createsOnlyTheShortfallAndRepeatDoesNotDuplicate() {
        val recipe = match()
        val item = RecipeGroceryMergeLogic.merge(recipe, emptyList(), 10L) { "new" }.writes.single()
        assertEquals(300.0, item.quantity, 0.0001)
        assertEquals(GrocerySource.RECIPE, item.source)
        assertEquals("rice-dinner", item.sourceRecipeId)
        assertTrue(RecipeGroceryMergeLogic.merge(recipe, listOf(item), 11L).writes.isEmpty())
    }

    @Test
    fun raisesCompatibleRowAndStoresSnapshotsInItsUnit() {
        val row = grocery(0.2, PantryUnit.KILOGRAM)
        val result = RecipeGroceryMergeLogic.merge(match(), listOf(row), 10L)
        val item = result.writes.single()
        assertEquals(1, result.updatedCount)
        assertEquals(row.id, item.id)
        assertEquals(0.3, item.quantity, 0.0001)
        assertEquals(0.5, item.requiredQuantity ?: -1.0, 0.0001)
        assertEquals(0.2, item.pantryQuantityAtCreation ?: -1.0, 0.0001)
        assertEquals(GrocerySource.MIXED, item.source)
    }

    @Test
    fun combinedRemainingRowsCanAlreadyCoverDemand() {
        val a = grocery(0.2, PantryUnit.KILOGRAM)
        val b = grocery(100.0, PantryUnit.GRAM).copy(id = "other")
        assertTrue(RecipeGroceryMergeLogic.merge(match(), listOf(a, b), 10L).writes.isEmpty())
    }

    @Test
    fun purchasedAndIncompatibleRowsDoNotCountAndUnknownPriceStaysNull() {
        val purchased = grocery(1.0, PantryUnit.KILOGRAM, purchased = true)
        val incompatible = grocery(2.0, PantryUnit.PIECE).copy(id = "pieces")
        val result = RecipeGroceryMergeLogic.merge(
            match(estimate = null), listOf(purchased, incompatible), 10L
        ) { "new" }
        assertEquals(1, result.createdCount)
        assertNull(result.writes.single().estimatedPrice)
    }

    @Test
    fun similarNameDoesNotMergeWithDifferentProduct() {
        val flour = grocery(1.0, PantryUnit.KILOGRAM).copy(name = "Rice flour")
        val result = RecipeGroceryMergeLogic.merge(match(), listOf(flour), 10L) { "rice" }
        assertEquals(1, result.createdCount)
        assertEquals("Rice", result.writes.single().name)
    }
}
