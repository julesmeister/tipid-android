package com.julesmeister.tipid.feature.grocery

import com.julesmeister.tipid.domain.model.*
import com.julesmeister.tipid.feature.home.*
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class NextGroceryLogicTest {
    private val today = LocalDate.of(2026, 11, 29)
    private val recipe = PantryRecipe(
        "r1", "Adobo", "Dinner", 2,
        listOf(PantryRecipeIngredient("soy sauce", "Soy sauce", 200.0, PantryUnit.MILLILITER)),
        emptyList(), 0
    )
    private val plan = MealPlan(
        "m1", today.plusDays(1), MealSlot.DINNER, "Adobo", 2, null,
        Instant.EPOCH, Instant.EPOCH, "r1"
    )
    private fun pantry(amount: Double) = PantryItem(
        "p1", "Soy sauce", amount, PantryUnit.MILLILITER, PantryCategory.OTHER,
        null, false, 0L, 0L
    )
    @Test fun shortageSubtractsPantry() {
        val result = NextGroceryLogic.build(today, listOf(plan), listOf(recipe),
            listOf(pantry(50.0)), emptyList())
        assertEquals(150.0, result.single().quantity, 0.001)
        assertEquals(NextGroceryPriority.BUY_FIRST, result.single().priority)
    }
    @Test fun enoughPantryMeansSkip() {
        val result = NextGroceryLogic.build(today, listOf(plan), listOf(recipe),
            listOf(pantry(250.0)), emptyList())
        assertEquals(NextGroceryPriority.SKIP, result.single().priority)
    }
    @Test fun unrelatedRecipeDoesNotCreateDemand() {
        val result = NextGroceryLogic.build(today, listOf(plan.copy(recipeId = "other")),
            listOf(recipe), emptyList(), emptyList())
        assertEquals(0, result.size)
    }
}
