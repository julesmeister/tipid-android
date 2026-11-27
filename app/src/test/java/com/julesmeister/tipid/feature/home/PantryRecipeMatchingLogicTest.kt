package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.data.local.purchase.PriceObservationEntity
import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PantryRecipeMatchingLogicTest {

    private val today =
        LocalDate.of(2026, 11, 27)

    private fun pantry(
        name: String,
        quantity: Double,
        unit: PantryUnit,
        expiry: LocalDate? = null
    ) = PantryItem(
        id = "$name-$quantity",
        name = name,
        quantity = quantity,
        unit = unit,
        category = PantryCategory.OTHER,
        expiryDate = expiry,
        isFrozen = false,
        createdAtEpochMillis = 0L,
        updatedAtEpochMillis = 0L
    )

    private fun recipe(
        vararg ingredients:
            PantryRecipeIngredient
    ) = PantryRecipe(
        id = "recipe",
        name = "Test recipe",
        category = "Test",
        servings = 2,
        ingredients = ingredients.toList(),
        steps = listOf("Cook."),
        artworkSeed = 1
    )

    private fun ingredient(
        name: String,
        quantity: Double,
        unit: PantryUnit
    ) = PantryRecipeIngredient(
        productKey =
            PantryRecipeMatchingLogic.normalizeName(name),
        displayName = name,
        quantity = quantity,
        unit = unit
    )

    private fun price(
        name: String,
        quantity: Double,
        unit: String,
        amount: Double
    ) = PriceObservationEntity(
        id = "$name-price",
        purchaseId = "purchase",
        purchaseItemId = "purchase-item",
        normalizedName = name.lowercase(),
        displayName = name,
        storeName = "Test Store",
        currency = "PHP",
        packQuantity = quantity,
        unit = unit,
        packPrice = amount,
        unitPrice = amount / quantity,
        observedAtEpochDay = today.toEpochDay(),
        createdAtEpochMillis = 0L
    )

    @Test
    fun convertsMassAndVolumeSafely() {
        assertEquals(
            500.0,
            PantryRecipeMatchingLogic.convert(
                0.5,
                PantryUnit.KILOGRAM,
                PantryUnit.GRAM
            ) ?: -1.0,
            0.0001
        )
        assertEquals(
            1.5,
            PantryRecipeMatchingLogic.convert(
                1500.0,
                PantryUnit.MILLILITER,
                PantryUnit.LITER
            ) ?: -1.0,
            0.0001
        )
        assertNull(
            PantryRecipeMatchingLogic.convert(
                1.0,
                PantryUnit.PIECE,
                PantryUnit.GRAM
            )
        )
    }

    @Test
    fun satisfiedQuantitiesCanCookNow() {
        val result =
            PantryRecipeMatchingLogic.match(
                recipe = recipe(
                    ingredient(
                        "Rice",
                        500.0,
                        PantryUnit.GRAM
                    ),
                    ingredient(
                        "Eggs",
                        2.0,
                        PantryUnit.PIECE
                    )
                ),
                pantryItems = listOf(
                    pantry(
                        "Rice",
                        1.0,
                        PantryUnit.KILOGRAM
                    ),
                    pantry(
                        "Eggs",
                        6.0,
                        PantryUnit.PIECE
                    )
                ),
                prices = StorePricesLogic.build(
                    emptyList()
                ),
                today = today
            )

        assertTrue(result.canCookNow)
        assertEquals(100, result.weightedPantryCoverage)
        assertEquals(0, result.missingIngredientCount)
    }

    @Test
    fun expiredStockDoesNotSatisfyRequirement() {
        val result =
            PantryRecipeMatchingLogic.match(
                recipe = recipe(
                    ingredient(
                        "Chicken",
                        500.0,
                        PantryUnit.GRAM
                    )
                ),
                pantryItems = listOf(
                    pantry(
                        "Chicken",
                        1.0,
                        PantryUnit.KILOGRAM,
                        today.minusDays(1)
                    )
                ),
                prices = StorePricesLogic.build(
                    emptyList()
                ),
                today = today
            )

        assertFalse(result.canCookNow)
        assertEquals(1, result.missingIngredientCount)
        assertEquals(0, result.weightedPantryCoverage)
    }

    @Test
    fun urgentMatchedStockRaisesUseFirstSignal() {
        val result =
            PantryRecipeMatchingLogic.match(
                recipe = recipe(
                    ingredient(
                        "Tomatoes",
                        2.0,
                        PantryUnit.PIECE
                    )
                ),
                pantryItems = listOf(
                    pantry(
                        "Tomatoes",
                        2.0,
                        PantryUnit.PIECE,
                        today.plusDays(1)
                    )
                ),
                prices = StorePricesLogic.build(
                    emptyList()
                ),
                today = today
            )

        assertEquals(1, result.expiringIngredientsUsed)
        assertTrue(result.canCookNow)
    }

    @Test
    fun missingSpendUsesCompatibleRecordedUnitPrice() {
        val result =
            PantryRecipeMatchingLogic.match(
                recipe = recipe(
                    ingredient(
                        "Rice",
                        500.0,
                        PantryUnit.GRAM
                    )
                ),
                pantryItems = emptyList(),
                prices = StorePricesLogic.build(
                    listOf(
                        price(
                            name = "Rice",
                            quantity = 5.0,
                            unit = "KILOGRAM",
                            amount = 300.0
                        )
                    )
                ),
                today = today
            )

        assertEquals(
            30.0,
            result.estimatedAdditionalSpend,
            0.0001
        )
        assertEquals(0, result.unknownPriceCount)
    }

    @Test
    fun unavailablePriceIsNotTreatedAsZero() {
        val result =
            PantryRecipeMatchingLogic.match(
                recipe = recipe(
                    ingredient(
                        "Ginger",
                        40.0,
                        PantryUnit.GRAM
                    )
                ),
                pantryItems = emptyList(),
                prices = StorePricesLogic.build(
                    emptyList()
                ),
                today = today
            )

        assertEquals(0.0, result.estimatedAdditionalSpend, 0.0001)
        assertEquals(1, result.unknownPriceCount)
        assertFalse(
            result.ingredients.single()
                .missingPriceKnown
        )
    }
}
