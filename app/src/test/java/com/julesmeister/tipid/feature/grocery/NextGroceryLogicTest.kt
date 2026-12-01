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

    @Test fun sharedIngredientIsMergedAcrossMeals() {
        val second = PantryRecipe(
            "r2", "Pancit", "Dinner", 2,
            listOf(PantryRecipeIngredient("soy sauce", "Soy sauce", 0.1, PantryUnit.LITER)),
            emptyList(), 0
        )
        val plan2 = plan.copy(id = "m2", date = today.plusDays(2), title = "Pancit", recipeId = "r2")
        val result = NextGroceryLogic.build(today, listOf(plan, plan2), listOf(recipe, second),
            listOf(pantry(50.0)), emptyList())
        assertEquals(1, result.size)
        assertEquals(250.0, result.single().quantity, 0.001)
        assertEquals(listOf("Adobo", "Pancit"), result.single().recipeNames)
    }

    @Test fun onlyMealsInsideTheRangeCount() {
        val later = plan.copy(id = "m3", date = today.plusDays(10))
        assertEquals(0, NextGroceryLogic.build(today, listOf(later), listOf(recipe), emptyList(), emptyList()).size)
        val inRange = NextGroceryLogic.build(today, listOf(later), listOf(recipe), emptyList(), emptyList(),
            today.plusDays(7), today.plusDays(13))
        assertEquals(200.0, inRange.single().quantity, 0.001)
    }
}
