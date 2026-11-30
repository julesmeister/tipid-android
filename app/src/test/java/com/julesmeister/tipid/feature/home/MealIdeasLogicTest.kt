package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.PantryUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MealIdeasLogicTest {
    @Test fun draftBecomesTypedRecipe() {
        val draft = MealIdeaDraft(
            "Tortang Talong", "Breakfast", 2, 20,
            listOf(MealIdeaDraftIngredient(" Eggplant ", 2.0, PantryUnit.PIECE, false)),
            listOf("Grill the eggplant.")
        )
        val recipe = mealIdeaToRecipe(draft, "ai-1")
        assertEquals("eggplant", recipe.ingredients[0].productKey)
        assertEquals("Eggplant", recipe.ingredients[0].displayName)
        assertEquals("Breakfast", recipe.category)
        assertEquals(1, recipe.steps.size)
    }

    @Test fun onlyUserAndAiRecipesAreEditable() {
        assertFalse(isEditableMealIdea("chicken-adobo"))
        assertTrue(isEditableMealIdea("ai-123"))
        assertTrue(isEditableMealIdea("user-1"))
    }
}
