package com.julesmeister.tipid.feature.planner

import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.home.PantryRecipeIngredient
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarLiveReadinessLogicTest {
    private val today = LocalDate.of(2026, 11, 28)
    private val recipe = PantryRecipe(
        id = "rice-bowl",
        name = "Rice bowl",
        category = "Test",
        servings = 2,
        ingredients = listOf(PantryRecipeIngredient("rice", "Rice", 500.0, PantryUnit.GRAM)),
        steps = listOf("Cook."),
        artworkSeed = 1
    )

    private fun rice(
        quantity: Double,
        unit: PantryUnit = PantryUnit.KILOGRAM,
        expiry: LocalDate? = null
    ) = PantryItem(
        id = "rice",
        name = "Rice",
        quantity = quantity,
        unit = unit,
        category = PantryCategory.OTHER,
        expiryDate = expiry,
        isFrozen = false,
        createdAtEpochMillis = 1L,
        updatedAtEpochMillis = 1L
    )

    private fun readiness(vararg items: PantryItem, servings: Int = 4) =
        requireNotNull(
            CalendarLiveReadinessLogic.resolve(recipe.id, servings, items.toList(), today, listOf(recipe))
        )

    @Test
    fun plannedServingsScaleRequirementsBeforeMatching() {
        assertTrue(readiness(rice(0.5), servings = 2).canCookNow)
        val doubled = readiness(rice(0.5))
        assertEquals(50, doubled.coverage)
        assertEquals(1, doubled.missingIngredientCount)
        assertFalse(doubled.canCookNow)
    }

    @Test
    fun pantryChangesCanMakeAPlanReadyAndThenNotReady() {
        assertFalse(readiness().canCookNow)
        assertTrue(readiness(rice(1.0)).canCookNow)
        assertFalse(readiness(rice(0.25)).canCookNow)
    }

    @Test
    fun expiredAndIncompatibleStockDoNotCount() {
        val result = readiness(
            rice(2.0, expiry = today.minusDays(1)),
            rice(10.0, PantryUnit.PIECE).copy(id = "rice-pieces")
        )
        assertEquals(0, result.coverage)
        assertFalse(result.canCookNow)
    }

    @Test
    fun manualAndUnavailableRecipesDoNotGetAMisleadingScore() {
        for (id in listOf(null, "unknown")) {
            assertNull(CalendarLiveReadinessLogic.resolve(id, 2, emptyList(), today, listOf(recipe)))
        }
    }
}
