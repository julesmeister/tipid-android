package com.julesmeister.tipid.feature.grocery

import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NextGroceryAiPricesTest {
    private fun item(id: String, name: String, qty: Double, unit: PantryUnit, price: Double? = null) = GroceryItem(
        id = id, name = name, quantity = qty, unit = unit, estimatedPrice = price, actualPrice = null, store = null,
        isPurchased = false, addToPantry = false, purchasedAtEpochMillis = null, createdAtEpochMillis = 0L,
        updatedAtEpochMillis = 0L
    )
    private val items = listOf(
        item("a", "Chicken thigh", 1.0, PantryUnit.KILOGRAM),
        item("b", "Soy sauce", 350.0, PantryUnit.MILLILITER),
        item("c", "Garlic", 3.0, PantryUnit.PIECE)
    )

    @Test fun promptNumbersEveryItem() {
        val prompt = NextGroceryAiPrices.prompt(items, LocalDate.of(2026, 12, 4))
        assertTrue(prompt.contains("1 | Chicken thigh"))
        assertTrue(prompt.contains("3 | Garlic"))
        assertTrue(prompt.contains("number | price"))
    }

    @Test fun parsesPipeLinesAndPesoSigns() {
        val result = NextGroceryAiPrices.parse("1 | 245.00\n2 | \u20B11,050.50\n3 | 18", items)
        assertEquals(listOf("a", "b", "c"), result.map { it.id })
        assertEquals(1050.5, result[1].price, 0.001)
    }

    @Test fun ignoresHeadersAndUnknownLines() {
        val result = NextGroceryAiPrices.parse("number | price\nHere you go\n9 | 100\n2 | 60", items)
        assertEquals(listOf("b"), result.map { it.id })
    }

    @Test fun acceptsNamesAndNumberedLines() {
        val result = NextGroceryAiPrices.parse("Garlic | 25\n1. Chicken thigh - 230", items)
        assertEquals(setOf("a", "c"), result.map { it.id }.toSet())
        assertEquals(230.0, result.first { it.id == "a" }.price, 0.001)
    }

    @Test fun breakdownStepsAddUpToTrip() {
        val summary = NextGroceryPricing.estimate(emptyList(), emptyList())
        val listed = listOf(items[0].copy(estimatedPrice = 245.0), items[1])
        val b = NextGroceryCostLogic.build(LocalDate.of(2026, 12, 4), LocalDate.of(2026, 11, 30),
            emptyList(), emptyList(), emptyList(), emptyList(), summary, listed)
        assertEquals(245.0, b.tripTotal, 0.001)
        assertEquals(b.tripTotal, b.weekTotal + b.steps.filter { !it.isTotal }.sumOf { it.amount }, 0.001)
    }
}
