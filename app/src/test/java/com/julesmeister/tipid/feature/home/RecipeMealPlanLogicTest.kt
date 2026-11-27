package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.MealSlot
import com.julesmeister.tipid.domain.model.PantryUnit
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class RecipeMealPlanLogicTest {

    private val recipe =
        PantryRecipe(
            id = "chicken-adobo",
            name = "Chicken adobo",
            category = "Dinner",
            servings = 4,
            ingredients = listOf(
                PantryRecipeIngredient(
                    productKey = "chicken",
                    displayName = "Chicken",
                    quantity = 750.0,
                    unit = PantryUnit.GRAM
                )
            ),
            steps = listOf("Cook."),
            artworkSeed = 1
        )

    private fun match(
        coverage: Int = 80,
        missing: Int = 1,
        canCook: Boolean = false
    ): PantryRecipeMatch =
        PantryRecipeMatch(
            recipe = recipe,
            ingredients = emptyList(),
            weightedPantryCoverage = coverage,
            missingIngredientCount = missing,
            expiringIngredientsUsed = 0,
            canCookNow = canCook,
            estimatedAdditionalSpend = 0.0,
            unknownPriceCount = 0,
            recommendationScore = coverage
        )

    @Test
    fun recipeSnapshotIsPersistedInMealPlan() {
        val date =
            LocalDate.of(2026, 11, 30)

        val now =
            Instant.parse(
                "2026-11-28T00:30:00Z"
            )

        val result =
            RecipeMealPlanLogic.create(
                match = match(),
                draft = RecipeMealPlanDraft(
                    date = date,
                    slot = MealSlot.DINNER,
                    servings = 3
                ),
                now = now,
                idFactory = { "meal-1" }
            )

        assertEquals("meal-1", result.id)
        assertEquals(date, result.date)
        assertEquals(
            MealSlot.DINNER,
            result.slot
        )
        assertEquals(
            "Chicken adobo",
            result.title
        )
        assertEquals(3, result.servings)
        assertEquals(
            "chicken-adobo",
            result.recipeId
        )
        assertEquals(
            80,
            result.pantryCoverageAtPlanning
        )
        assertEquals(
            1,
            result.missingIngredientCountAtPlanning
        )
        assertSame(now, result.createdAt)
        assertSame(now, result.updatedAt)
    }

    @Test
    fun readyRecipeGetsReadyPlanningNote() {
        val result =
            RecipeMealPlanLogic.create(
                match = match(
                    coverage = 100,
                    missing = 0,
                    canCook = true
                ),
                draft = RecipeMealPlanDraft(
                    date = LocalDate.of(
                        2026,
                        11,
                        30
                    ),
                    slot = MealSlot.LUNCH,
                    servings = 4
                ),
                now = Instant.EPOCH,
                idFactory = { "ready" }
            )

        assertEquals(
            "Ready to cook from Pantry",
            result.note
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun zeroServingsAreRejected() {
        RecipeMealPlanDraft(
            date = LocalDate.of(
                2026,
                11,
                30
            ),
            slot = MealSlot.BREAKFAST,
            servings = 0
        )
    }
}
