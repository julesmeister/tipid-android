package com.julesmeister.tipid.feature.pantry

import org.junit.Assert.assertEquals
import org.junit.Test

class PantryFormLogicTest {

    @Test
    fun sanitizeKeepsDigitsAndOneDecimal() {
        assertEquals("500", PantryFormLogic.sanitizeQuantityInput("500"))
        assertEquals("1.5", PantryFormLogic.sanitizeQuantityInput("1,5"))
        assertEquals("1.25", PantryFormLogic.sanitizeQuantityInput("1..2.5"))
        assertEquals("0.5", PantryFormLogic.sanitizeQuantityInput(".5"))
        assertEquals("12.5", PantryFormLogic.sanitizeQuantityInput("about 12.5 kg"))
    }

    @Test
    fun stepDependsOnUnit() {
        assertEquals(50.0, PantryFormLogic.stepFor("GRAM"), 0.0001)
        assertEquals(50.0, PantryFormLogic.stepFor("MILLILITER"), 0.0001)
        assertEquals(0.5, PantryFormLogic.stepFor("KILOGRAM"), 0.0001)
        assertEquals(1.0, PantryFormLogic.stepFor("PIECE"), 0.0001)
    }

    @Test
    fun adjustNeverGoesBelowZero() {
        assertEquals("2", PantryFormLogic.adjust("1", 1.0))
        assertEquals("0", PantryFormLogic.adjust("0.5", -1.0))
        assertEquals("2", PantryFormLogic.adjust("1.5", 0.5))
        assertEquals("50", PantryFormLogic.adjust("", 50.0))
    }

    @Test
    fun formatTrimsTrailingZeros() {
        assertEquals("1.25", PantryFormLogic.format(1.25))
        assertEquals("1.5", PantryFormLogic.format(1.5))
        assertEquals("3", PantryFormLogic.format(3.0))
    }

    @Test
    fun frozenDescriptionReflectsState() {
        assertEquals("Kept in the freezer", PantryFormLogic.frozenDescription(true))
        assertEquals("Kept in the pantry or fridge", PantryFormLogic.frozenDescription(false))
    }
}
