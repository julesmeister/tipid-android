package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class DiscoverLogicTest {

    private val today = LocalDate.of(2026, 11, 27)

    private fun pantry(name: String, expiry: LocalDate?) =
        PantryItem(
            id = name,
            name = name,
            quantity = 500.0,
            unit = PantryUnit.GRAM,
            category = PantryCategory.VEGETABLE,
            expiryDate = expiry,
            isFrozen = false,
            createdAtEpochMillis = 0L,
            updatedAtEpochMillis = 0L
        )

    private fun grocery(name: String, store: String?) =
        GroceryItem(
            id = name,
            name = name,
            quantity = 1.0,
            unit = PantryUnit.KILOGRAM,
            estimatedPrice = 100.0,
            actualPrice = null,
            store = store,
            isPurchased = false,
            addToPantry = false,
            purchasedAtEpochMillis = null,
            createdAtEpochMillis = 0L,
            updatedAtEpochMillis = 0L
        )

    @Test
    fun greetingFollowsTimeOfDay() {
        assertEquals("Good morning", DiscoverLogic.greeting(8))
        assertEquals("Good afternoon", DiscoverLogic.greeting(13))
        assertEquals("Good evening", DiscoverLogic.greeting(20))
    }

    @Test
    fun dateLineIsUppercaseWeekdayAndDate() {
        assertEquals("FRIDAY, 27 NOVEMBER", DiscoverLogic.dateLine(today))
    }

    @Test
    fun expiryLabelsAreHumanReadable() {
        assertEquals("Expired", DiscoverLogic.expiryLabel(today, today.minusDays(1)))
        assertEquals("Today", DiscoverLogic.expiryLabel(today, today))
        assertEquals("Tomorrow", DiscoverLogic.expiryLabel(today, today.plusDays(1)))
        assertEquals("5 days", DiscoverLogic.expiryLabel(today, today.plusDays(5)))
        assertEquals("No expiry", DiscoverLogic.expiryLabel(today, null))
    }

    @Test
    fun urgencyClassifiesExpiryWindows() {
        assertEquals(ExpiryUrgency.EXPIRED, DiscoverLogic.urgency(today, today.minusDays(2)))
        assertEquals(ExpiryUrgency.URGENT, DiscoverLogic.urgency(today, today.plusDays(2)))
        assertEquals(ExpiryUrgency.SOON, DiscoverLogic.urgency(today, today.plusDays(6)))
        assertEquals(ExpiryUrgency.NONE, DiscoverLogic.urgency(today, null))
    }

    @Test
    fun pantryFilterSortsBySoonestExpiryAndMatchesQuery() {
        val items = listOf(
            pantry("Garlic", today.plusDays(8)),
            pantry("Tomatoes", today.plusDays(2)),
            pantry("Rice", null)
        )

        assertEquals(
            listOf("Tomatoes", "Garlic", "Rice"),
            DiscoverLogic.filterPantry(items, "").map { it.name }
        )
        assertEquals(
            listOf("Tomatoes"),
            DiscoverLogic.filterPantry(items, "tom").map { it.name }
        )
    }

    @Test
    fun groceryFilterMatchesNameOrStore() {
        val items = listOf(grocery("Rice", "Puregold"), grocery("Chicken", null))
        assertEquals(listOf("Rice"), DiscoverLogic.filterGroceries(items, "pure").map { it.name })
        assertEquals(listOf("Chicken"), DiscoverLogic.filterGroceries(items, "chick").map { it.name })
    }

    @Test
    fun formattingHelpers() {
        assertEquals("6", DiscoverLogic.formatQuantity(6.0))
        assertEquals("1.5", DiscoverLogic.formatQuantity(1.5))
        assertEquals("\u20B11,250", DiscoverLogic.formatPeso(1250.0))
        assertEquals("kilogram", DiscoverLogic.formatUnit("KILOGRAM"))
    }

    @Test
    fun pantrySummaryReflectsCounts() {
        assertEquals("1 ingredient \u00B7 nothing expiring this week", DiscoverLogic.pantrySummary(1, 0))
        assertEquals("24 ingredients \u00B7 5 expiring this week", DiscoverLogic.pantrySummary(24, 5))
    }

    @Test
    fun heroCopyReflectsExpiringCount() {
        assertEquals("Nothing to rush today", DiscoverLogic.heroTitle(0))
        assertEquals("1 ingredient to use soon", DiscoverLogic.heroTitle(1))
        assertEquals("3 ingredients to use soon", DiscoverLogic.heroTitle(3))
        assertEquals("Your pantry is in good shape this week.", DiscoverLogic.heroSubtitle(emptyList()))
        assertEquals(
            "Tomatoes \u00B7 Garlic",
            DiscoverLogic.heroSubtitle(listOf(pantry("Tomatoes", today), pantry("Garlic", today)))
        )
    }

    @Test
    fun spentShareIsBoundedFraction() {
        assertEquals(0f, DiscoverLogic.spentShare(0.0, 0.0), 0.0001f)
        assertEquals(0.25f, DiscoverLogic.spentShare(100.0, 300.0), 0.0001f)
        assertEquals(1f, DiscoverLogic.spentShare(200.0, 0.0), 0.0001f)
    }
}
