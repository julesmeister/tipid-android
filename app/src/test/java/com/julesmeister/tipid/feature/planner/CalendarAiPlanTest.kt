package com.julesmeister.tipid.feature.planner

import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.home.PantryRecipeIngredient
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarAiPlanTest {
    private val day = LocalDate.of(2026, 11, 28)

    private val adobo = PantryRecipe(
        id = "chicken-adobo",
        name = "Chicken adobo",
        category = "Test",
        servings = 4,
        ingredients = listOf(PantryRecipeIngredient("chicken", "Chicken", 1.0, PantryUnit.PIECE)),
        steps = listOf("Cook."),
        artworkSeed = 1
    )

    private fun plan(vararg rows: String): String = rows.joinToString("\n")

    @Test
    fun parsesAMealWithItsRecipe() {
        val text = plan(
            "TIPID MEAL PLAN v1",
            "2026-11-28 | DINNER | Garlic fried rice | 2 | Uses rice and eggs",
            "RECIPE: Garlic fried rice",
            "SERVINGS: 2",
            "INGREDIENT: Rice | 300 | GRAM",
            "INGREDIENT: Eggs | 2 | PIECE",
            "STEP: Cook everything.",
            "END RECIPE",
            "END"
        )
        val result = CalendarAiPlan.parse(text, emptyList(), null)
        assertEquals(1, result.meals.size)
        val recipe = result.meals[0].recipe
        assertNotNull(recipe)
        assertEquals(2, recipe!!.ingredients.size)
        assertTrue(recipe.id.startsWith("ai-"))
    }

    @Test
    fun rejectsAnUnknownSlot() {
        val text = plan("2026-11-28 | BRUNCH | Pancakes | 2 | Uses flour")
        val result = CalendarAiPlan.parse(text, emptyList(), null)
        assertTrue(result.meals.isEmpty())
        assertFalse(result.issues.isEmpty())
    }

    @Test
    fun acceptsDaysOutsideTheSelectedRange() {
        val text = plan("2026-11-28 | DINNER | Garlic rice | 2 | Uses rice")
        val result = CalendarAiPlan.parse(text, listOf(day.plusDays(1)), null)
        assertEquals(1, result.meals.size)
        assertTrue(result.issues.isEmpty())
    }

    @Test
    fun skipsRepeatedMealLines() {
        val row = "2026-11-28 | DINNER | Garlic rice | 2 | Uses rice"
        val result = CalendarAiPlan.parse(plan(row, row), emptyList(), null)
        assertEquals(1, result.meals.size)
    }

    @Test
    fun useRecipeLinksASavedRecipe() {
        val text = plan(
            "2026-11-28 | DINNER | Chicken adobo | 4 | Uses chicken",
            "USE RECIPE: chicken-adobo"
        )
        val result = CalendarAiPlan.parse(text, emptyList(), null, listOf(adobo))
        assertEquals(1, result.meals.size)
        assertTrue(result.meals[0].reused)
        assertEquals("chicken-adobo", result.meals[0].recipe?.id)
    }

    @Test
    fun useRecipeWithAnUnknownIdReportsAnIssue() {
        val text = plan(
            "2026-11-28 | DINNER | Mystery stew | 2 | Uses things",
            "USE RECIPE: no-such-recipe"
        )
        val result = CalendarAiPlan.parse(text, emptyList(), null, listOf(adobo))
        assertFalse(result.issues.isEmpty())
    }

    @Test
    fun promptListsSavedRecipesOnlyWhenThereAreSome() {
        val with = CalendarAiPlan.prompt(emptyList(), listOf(day), day, saved = listOf(adobo))
        val without = CalendarAiPlan.prompt(emptyList(), listOf(day), day)
        assertTrue(with.contains("USE RECIPE"))
        assertTrue(with.contains("chicken-adobo"))
        assertFalse(without.contains("RECIPES ALREADY SAVED"))
    }

    @Test
    fun reusesASavedRecipeWithTheSameName() {
        val text = plan("2026-11-28 | DINNER | chicken  adobo | 4 | Uses chicken".replace("  ", " "))
        val result = CalendarAiPlan.parse(text, emptyList(), null, listOf(adobo))
        assertEquals(1, result.meals.size)
        assertTrue(result.meals[0].reused)
        assertEquals("chicken-adobo", result.meals[0].recipe?.id)
    }

    @Test
    fun aRecipeBlockWithASavedNameStillReusesTheSavedRecipe() {
        val text = plan(
            "2026-11-28 | DINNER | Chicken adobo | 4 | Uses chicken",
            "RECIPE: Chicken adobo",
            "SERVINGS: 4",
            "INGREDIENT: Chicken | 500 | GRAM",
            "STEP: Simmer.",
            "END RECIPE"
        )
        val result = CalendarAiPlan.parse(text, emptyList(), null, listOf(adobo))
        assertTrue(result.meals[0].reused)
        assertEquals("chicken-adobo", result.meals[0].recipe?.id)
    }
}
