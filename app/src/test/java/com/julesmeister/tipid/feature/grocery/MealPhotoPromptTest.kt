package com.julesmeister.tipid.feature.grocery

import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.home.PantryRecipeIngredient
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MealPhotoPromptTest {
    private val recipe = PantryRecipe(
        "r1", "Chicken Adobo", "Dinner", 4,
        listOf(
            PantryRecipeIngredient("soy sauce", "Soy sauce", 200.0, PantryUnit.MILLILITER),
            PantryRecipeIngredient("garlic", "Garlic", 6.0, PantryUnit.PIECE, optional = true)
        ),
        emptyList(), 0
    )

    @Test fun promptNamesTheMealAndServings() {
        val prompt = buildMealPhotoPrompt(recipe)
        assertTrue(prompt.contains("Chicken Adobo"))
        assertTrue(prompt.contains("serves 4"))
    }

    @Test fun promptListsIngredientsAndMarksOptionalOnes() {
        val prompt = buildMealPhotoPrompt(recipe)
        assertTrue(prompt.contains("Soy sauce"))
        assertTrue(prompt.contains("Garlic (optional garnish)"))
    }

    @Test fun promptForbidsTextAndPeople() {
        val prompt = buildMealPhotoPrompt(recipe.copy(ingredients = emptyList()))
        assertTrue(prompt.contains("No text"))
        assertFalse(prompt.contains("Full recipe"))
    }
}
