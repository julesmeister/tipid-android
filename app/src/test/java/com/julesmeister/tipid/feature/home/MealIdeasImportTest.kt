package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.PantryUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MealIdeasImportTest {
    private val reply = "Here you go!\n```json\n{\"Ideas\": [{\"name\": \"Tortang Talong\", \"category\": \"breakfast\", " +
        "\"ingredients\": [{\"name\": \"Eggplant\", \"quantity\": 2, \"unit\": \"pcs\"}, " +
        "{\"name\": \"Soy sauce\", \"quantity\": 2, \"unit\": \"tbsp\"},], " +
        "\"steps\": [\"1. Grill the eggplant.\", \"Step 2: Dip in egg.\"]}, {\"name\": \"Chicken Adobo\"}]}\n```"

    @Test fun parsesFencedJsonWithTrailingComma() {
        val result = MealIdeasImport.parse(reply)
        assertNull(result.error)
        assertEquals(2, result.ideas.size)
        val first = result.ideas.first()
        assertEquals("Breakfast", first.category)
        assertEquals(30.0, first.ingredients[1].quantity, 0.001)
        assertEquals(PantryUnit.MILLILITER, first.ingredients[1].unit)
        assertEquals("Grill the eggplant.", first.steps[0])
        assertEquals("Dip in egg.", first.steps[1])
    }

    @Test fun marksDuplicates() {
        val result = MealIdeasImport.parse(reply, listOf("chicken  adobo"))
        assertTrue(result.ideas[1].duplicate)
        assertFalse(result.ideas[0].duplicate)
    }

    @Test fun proseIsRejected() {
        assertNotNull(MealIdeasImport.parse("Try sinigang tonight.").error)
    }

    @Test fun promptItselfIsRejected() {
        val prompt = buildMealIdeasPrompt(MealIdeaPromptOptions(), emptyList(), emptyList())
        val result = MealIdeasImport.parse(prompt)
        assertTrue(result.ideas.isEmpty())
        assertNotNull(result.error)
    }
}
