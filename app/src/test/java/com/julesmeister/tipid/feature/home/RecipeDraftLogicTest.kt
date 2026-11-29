package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.PantryUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeDraftLogicTest {
    private val chicken = RecipeIngredientDraft("Chicken", "750", PantryUnit.GRAM)

    private fun draft(
        name: String = "Adobo",
        servings: String = "4",
        ingredients: List<RecipeIngredientDraft> = listOf(chicken),
        steps: List<String> = listOf("Simmer.")
    ) = RecipeDraft(name, "", servings, ingredients, steps)

    private fun check(value: RecipeDraft) = RecipeDraftLogic.validate(value, "user-test", 5)

    @Test
    fun validDraftBecomesARecipe() {
        val result = check(draft()) as RecipeDraftResult.Valid
        assertEquals("user-test", result.recipe.id)
        assertEquals(4, result.recipe.servings)
        assertEquals("My recipe", result.recipe.category)
        assertEquals("chicken", result.recipe.ingredients[0].productKey)
        assertEquals(750.0, result.recipe.ingredients[0].quantity, 0.001)
    }

    @Test
    fun servingsMustBeBetweenOneAndFifty() {
        for (bad in listOf("0", "-1", "abc", "", "51")) {
            assertTrue("Accepted " + bad, check(draft(servings = bad)) is RecipeDraftResult.Invalid)
        }
        for (good in listOf("1", "50")) {
            assertTrue("Rejected " + good, check(draft(servings = good)) is RecipeDraftResult.Valid)
        }
    }

    @Test
    fun ingredientQuantitiesMustBeAboveZero() {
        for (bad in listOf("0", "-2", "abc", "")) {
            val row = RecipeIngredientDraft("Salt", bad, PantryUnit.GRAM)
            val result = check(draft(ingredients = listOf(chicken, row)))
            assertTrue("Accepted " + bad, result is RecipeDraftResult.Invalid)
        }
        for (good in listOf("0.5", "1,5")) {
            val row = RecipeIngredientDraft("Salt", good, PantryUnit.GRAM)
            val result = check(draft(ingredients = listOf(chicken, row)))
            assertTrue("Rejected " + good, result is RecipeDraftResult.Valid)
        }
    }

    @Test
    fun blankIngredientRowsAreIgnoredButOneIsRequired() {
        val empty = RecipeIngredientDraft("", "", PantryUnit.GRAM)
        assertTrue(check(draft(ingredients = listOf(empty))) is RecipeDraftResult.Invalid)
        val result = check(draft(ingredients = listOf(chicken, empty))) as RecipeDraftResult.Valid
        assertEquals(1, result.recipe.ingredients.size)
    }

    @Test
    fun nameIsRequiredAndStepsAreTrimmed() {
        assertTrue(check(draft(name = "  ")) is RecipeDraftResult.Invalid)
        val result = check(draft(steps = listOf(" Chop ", "", "  "))) as RecipeDraftResult.Valid
        assertEquals(listOf("Chop"), result.recipe.steps)
    }

    @Test
    fun editingRoundTripsARecipe() {
        val first = check(draft()) as RecipeDraftResult.Valid
        val again = RecipeDraftLogic.fromRecipe(first.recipe)
        assertEquals("750", again.ingredients[0].quantity)
        assertEquals("4", again.servings)
        assertEquals("0.5", RecipeDraftLogic.formatQuantity(0.5))
    }

    @Test
    fun userRecipeIdsAreRecognised() {
        assertTrue(RecipeDraftLogic.isUserRecipe(RecipeDraftLogic.newId()))
        assertFalse(RecipeDraftLogic.isUserRecipe("chicken-adobo"))
        assertFalse(RecipeDraftLogic.isUserRecipe("ai-123"))
    }
}
