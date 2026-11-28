package com.julesmeister.tipid.feature.planner

import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.home.PantryRecipeIngredient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarRecipeDuplicatesTest {
    private fun recipe(id: String, name: String, keys: List<String>): PantryRecipe =
        PantryRecipe(
            id = id,
            name = name,
            category = "Test",
            servings = 2,
            ingredients = keys.map {
                PantryRecipeIngredient(it, it, 1.0, PantryUnit.PIECE)
            },
            steps = listOf("Cook."),
            artworkSeed = 1
        )

    private val saved = listOf(
        recipe("garlic-fried-rice", "Garlic fried rice", listOf("rice", "egg", "garlic", "oil")),
        recipe("chicken-adobo", "Chicken adobo", listOf("chicken", "soy sauce", "vinegar", "garlic"))
    )

    @Test
    fun fillerWordsDoNotChangeTheDishName() {
        assertEquals(
            CalendarRecipeDuplicates.titleTokens("Garlic fried rice"),
            CalendarRecipeDuplicates.titleTokens("Quick Garlic Fried Rice")
        )
    }

    @Test
    fun sameDishWithExtraWordsIsAlreadySaved() {
        val candidate = recipe("ai-x", "Quick garlic fried rice", listOf("rice", "egg"))
        assertEquals("garlic-fried-rice", CalendarRecipeDuplicates.findSaved(candidate, saved)?.id)
    }

    @Test
    fun similarNameWithSameIngredientsIsAlreadySaved() {
        val keys = listOf("rice", "egg", "garlic", "oil")
        val candidate = recipe("ai-y", "Egg rice bowl", keys)
        assertEquals("garlic-fried-rice", CalendarRecipeDuplicates.findSaved(candidate, saved)?.id)
    }

    @Test
    fun differentDishIsNotADuplicate() {
        val candidate = recipe("ai-z", "Tomato soup", listOf("tomato", "onion", "water"))
        assertNull(CalendarRecipeDuplicates.findSaved(candidate, saved))
    }

    @Test
    fun referenceResolvesByIdAndByName() {
        assertNotNull(CalendarRecipeDuplicates.findByReference("chicken-adobo", saved))
        assertNotNull(CalendarRecipeDuplicates.findByReference("Chicken Adobo", saved))
        assertNull(CalendarRecipeDuplicates.findByReference("no-such-recipe", saved))
    }
}
