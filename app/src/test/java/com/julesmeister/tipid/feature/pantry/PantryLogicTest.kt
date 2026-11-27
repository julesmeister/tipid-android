package com.julesmeister.tipid.feature.pantry

import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PantryLogicTest {

    private val today = LocalDate.of(2026, 11, 27)

    private fun item(
        name: String,
        category: PantryCategory,
        expiry: LocalDate?,
        frozen: Boolean = false
    ) = PantryItem(
        id = name,
        name = name,
        quantity = 1.0,
        unit = PantryUnit.PIECE,
        category = category,
        expiryDate = expiry,
        isFrozen = frozen,
        createdAtEpochMillis = 0L,
        updatedAtEpochMillis = 0L
    )

    @Test
    fun itemsSortBySoonestExpiryThenName() {
        val sorted = PantryLogic.sortItems(
            listOf(
                item("Rice", PantryCategory.GRAIN, null),
                item("Eggs", PantryCategory.PROTEIN, today.plusDays(3)),
                item("Beef", PantryCategory.PROTEIN, today.plusDays(3)),
                item("Milk", PantryCategory.PROTEIN, today.plusDays(1))
            )
        )
        assertEquals(listOf("Milk", "Beef", "Eggs", "Rice"), sorted.map { it.name })
    }

    @Test
    fun groupsFollowCategoryDeclarationOrder() {
        val groups = PantryLogic.groupByCategory(
            listOf(
                item("Garlic", PantryCategory.VEGETABLE, null),
                item("Eggs", PantryCategory.PROTEIN, null)
            )
        )
        val expected = listOf(PantryCategory.VEGETABLE, PantryCategory.PROTEIN)
            .sortedBy { it.ordinal }
            .map { it.displayName }
        assertEquals(expected, groups.map { it.title })
    }

    @Test
    fun expiringCountUsesSevenDayWindow() {
        val items = listOf(
            item("Expired", PantryCategory.OTHER, today.minusDays(1)),
            item("Today", PantryCategory.OTHER, today),
            item("Week", PantryCategory.OTHER, today.plusDays(7)),
            item("Later", PantryCategory.OTHER, today.plusDays(8)),
            item("None", PantryCategory.OTHER, null)
        )
        assertEquals(2, PantryLogic.expiringCount(items, today))
    }

    @Test
    fun quantityParsingRejectsInvalidValues() {
        assertEquals(1.5, PantryLogic.parseQuantity(" 1,5 ")!!, 0.0001)
        assertEquals(500.0, PantryLogic.parseQuantity("500")!!, 0.0001)
        assertNull(PantryLogic.parseQuantity("0"))
        assertNull(PantryLogic.parseQuantity("-2"))
        assertNull(PantryLogic.parseQuantity("abc"))
    }

    @Test
    fun expiryOptionsResolveToDates() {
        assertNull(PantryLogic.expiryDate(today, ExpiryOption.NONE))
        assertEquals(today.plusDays(7), PantryLogic.expiryDate(today, ExpiryOption.ONE_WEEK))
    }

    @Test
    fun labelsAndDatesAreReadable() {
        assertEquals("Expiring", PantryLogic.enumLabel("EXPIRING"))
        assertEquals("27 Nov 2026", PantryLogic.formatDate(today))
    }
    @Test
    fun freshnessCalculatesAgeRemainingAndPercentage() {
        val freshness = PantryLogic.freshness(
            purchaseDate = today.minusDays(4),
            expiryDate = today.plusDays(6),
            today = today
        )

        assertEquals(4L, freshness.ageDays)
        assertEquals(6L, freshness.remainingDays)
        assertEquals(10L, freshness.shelfLifeDays)
        assertEquals(0.6f, freshness.remainingFraction!!, 0.0001f)
    }

    @Test
    fun freshnessKeepsUnknownPurchaseSeparateFromRemainingDays() {
        val freshness = PantryLogic.freshness(
            purchaseDate = null,
            expiryDate = today.plusDays(6),
            today = today
        )

        assertNull(freshness.ageDays)
        assertEquals(6L, freshness.remainingDays)
        assertNull(freshness.shelfLifeDays)
        assertNull(freshness.remainingFraction)
    }

    @Test
    fun purchaseDateOffsetsAreIndependentFromExpiryOptions() {
        assertEquals(today, PantryLogic.dateFromOffset(today, 0L))
        assertEquals(today.minusDays(7), PantryLogic.dateFromOffset(today, -7L))
        assertNull(PantryLogic.dateFromOffset(today, null))
    }
}
