package com.julesmeister.tipid.feature.grocery

import com.julesmeister.tipid.data.local.purchase.PriceObservationEntity
import com.julesmeister.tipid.domain.model.PantryUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NextGroceryPricingTest {
    private fun item(qty: Double) = NextGrocerySuggestion(
        "Rice", qty, PantryUnit.KILOGRAM,
        NextGroceryPriority.BUY_FIRST, "Meal plan", listOf("Adobo")
    )

    private fun price(store: String, unit: String, cost: Double) =
        PriceObservationEntity(
            "id-$store", "purchase", "line", "rice", "Rice",
            store, "PHP", 1.0, unit, cost, cost, 100L, 100L
        )

    @Test fun convertsKilogramsToGrams() {
        val result = NextGroceryPricing.estimate(
            listOf(item(2.0)), listOf(price("Store A", "g", 0.05))
        )
        assertEquals(100.0, result.lowestRecordedTotal, 0.001)
        assertEquals(1, result.pricedItems)
    }

    @Test fun missingPricesRemainUnknown() {
        val result = NextGroceryPricing.estimate(listOf(item(2.0)), emptyList())
        assertEquals(0, result.pricedItems)
        assertFalse(result.complete)
        assertEquals(listOf("Rice"), result.missingPriceNames)
    }

    @Test fun comparesStores() {
        val result = NextGroceryPricing.estimate(
            listOf(item(1.0)), listOf(
                price("Store A", "kg", 70.0),
                price("Store B", "kg", 55.0)
            )
        )
        assertEquals(55.0, result.lowestRecordedTotal, 0.001)
        assertEquals("Store B", result.stores.first().store)
    }

    @Test fun matchesPluralAndLongerReceiptNames() {
        val observation = PriceObservationEntity(
            "id-long", "purchase", "line", "jasmine rice", "Jasmine Rice",
            "Store A", "PHP", 1.0, "kg", 60.0, 60.0, 100L, 100L
        )
        val result = NextGroceryPricing.estimate(listOf(item(2.0)), listOf(observation))
        assertEquals(120.0, result.lowestRecordedTotal, 0.001)
    }

    @Test fun incompatibleUnitsStayUnpriced() {
        val result = NextGroceryPricing.estimate(
            listOf(item(1.0)), listOf(price("Store A", "pcs", 10.0))
        )
        assertEquals(0, result.pricedItems)
    }

    @Test fun eachItemKeepsItsCheapestLine() {
        val result = NextGroceryPricing.estimate(
            listOf(item(1.0)), listOf(price("Store A", "kg", 70.0), price("Store B", "kg", 55.0))
        )
        val line = result.itemPrices[NextGroceryPricing.keyOf(item(1.0))]
        assertEquals("Store B", line?.store)
    }
}
