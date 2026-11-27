package com.julesmeister.tipid.feature.planner

import com.julesmeister.tipid.data.local.cooking.PantryCostProvenanceRow
import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.home.PantryRecipeIngredient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MealCookingLogicTest {

    private val ingredient =
        PantryRecipeIngredient(
            productKey = "rice",
            displayName = "Rice",
            quantity = 500.0,
            unit = PantryUnit.GRAM
        )

    private fun pantry(
        id: String,
        quantity: Double,
        unit: PantryUnit
    ) =
        PantryItem(
            id = id,
            name = "Rice",
            quantity = quantity,
            unit = unit,
            category = PantryCategory.GRAIN,
            expiryDate = null,
            isFrozen = false,
            createdAtEpochMillis = 1L,
            updatedAtEpochMillis = 1L
        )

    @Test
    fun defaultUsageScalesForServings() {
        val recipe =
            PantryRecipe(
                id = "rice",
                name = "Rice",
                category = "Test",
                servings = 2,
                ingredients =
                    listOf(ingredient),
                steps = listOf("Cook"),
                artworkSeed = 1
            )

        val result =
            MealCookingLogic.defaultInputs(
                recipe,
                3
            )

        assertEquals(
            750.0,
            result.single().quantity,
            0.0001
        )
    }

    @Test
    fun compatiblePantryQuantityIsConsumed() {
        val result =
            MealCookingLogic.planConsumption(
                inputs = listOf(
                    CookingIngredientInput(
                        ingredient =
                            ingredient,
                        quantity = 500.0
                    )
                ),
                pantryItems = listOf(
                    pantry(
                        "rice",
                        1.0,
                        PantryUnit.KILOGRAM
                    )
                ),
                provenance = emptyList(),
                nowEpochMillis = 10L
            )

        assertEquals(
            0.5,
            result.pantryUpdates.single()
                .quantity,
            0.0001
        )

        assertFalse(result.costComplete)
        assertNull(result.actualCost)
    }

    @Test
    fun receiptCostIsCalculatedWhenKnown() {
        val result =
            MealCookingLogic.planConsumption(
                inputs = listOf(
                    CookingIngredientInput(
                        ingredient =
                            ingredient,
                        quantity = 500.0
                    )
                ),
                pantryItems = listOf(
                    pantry(
                        "rice",
                        1.0,
                        PantryUnit.KILOGRAM
                    )
                ),
                provenance = listOf(
                    PantryCostProvenanceRow(
                        pantryItemId = "rice",
                        purchaseId = "purchase",
                        purchaseItemId = "line",
                        purchasedAtEpochDay = 1L,
                        purchaseQuantity = 1.0,
                        purchaseUnit = "KILOGRAM",
                        linePrice = 80.0
                    )
                ),
                nowEpochMillis = 10L
            )

        assertTrue(result.costComplete)
        assertEquals(
            40.0,
            result.actualCost ?: -1.0,
            0.0001
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun insufficientInventoryIsRejected() {
        MealCookingLogic.planConsumption(
            inputs = listOf(
                CookingIngredientInput(
                    ingredient =
                        ingredient,
                    quantity = 500.0
                )
            ),
            pantryItems = listOf(
                pantry(
                    "rice",
                    100.0,
                    PantryUnit.GRAM
                )
            ),
            provenance = emptyList(),
            nowEpochMillis = 10L
        )
    }
}
