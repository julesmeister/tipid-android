package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MealIdeasPromptTest {
    private val today = LocalDate.of(2026, 11, 30)
    private val pantry = listOf(
        PantryItem("p1", "Eggs", 6.0, PantryUnit.PIECE, PantryCategory.OTHER, today.plusDays(2), false, 0L, 0L)
    )
    private val existing = listOf(PantryRecipe("r1", "Chicken Adobo", "Dinner", 2, emptyList(), emptyList(), 0))

    @Test fun includesPantryExistingIdeasAndFormat() {
        val prompt = buildMealIdeasPrompt(MealIdeaPromptOptions(), pantry, existing, today)
        assertTrue(prompt.contains("Eggs, 6"))
        assertTrue(prompt.contains("- Chicken Adobo"))
        assertTrue(prompt.contains("\"ideas\""))
    }

    @Test fun anythingModeSkipsPantry() {
        val prompt = buildMealIdeasPrompt(MealIdeaPromptOptions(usePantry = false), pantry, existing, today)
        assertFalse(prompt.contains("Eggs"))
        assertTrue(prompt.contains("Ignore what I have"))
    }

    @Test fun preferencesAndCountAreApplied() {
        val options = MealIdeaPromptOptions(mealTypes = setOf("Breakfast"), maxMinutes = 30, count = 40)
        val prompt = buildMealIdeasPrompt(options, emptyList(), emptyList(), today)
        assertTrue(prompt.contains("Suggest 12 new meal ideas"))
        assertTrue(prompt.contains("Meal types: Breakfast"))
        assertTrue(prompt.contains("30 minutes or less"))
    }
}
