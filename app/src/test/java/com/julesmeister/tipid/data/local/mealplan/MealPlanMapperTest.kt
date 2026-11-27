package com.julesmeister.tipid.data.local.mealplan

import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.MealSlot
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MealPlanMapperTest {

    private val created =
        Instant.parse("2026-11-27T08:00:00Z")

    private val updated =
        Instant.parse("2026-11-27T09:30:00Z")

    @Test
    fun domainRoundTripPreservesMealPlan() {
        val plan =
            MealPlan(
                id = "meal-1",
                date = LocalDate.of(2026, 11, 27),
                slot = MealSlot.DINNER,
                title = "Chicken adobo",
                servings = 3,
                note = "Extra rice",
                createdAt = created,
                updatedAt = updated
            )

        assertEquals(plan, plan.toEntity().toDomain())
    }

    @Test
    fun entityUsesStablePrimitiveValues() {
        val plan =
            MealPlan(
                id = "meal-2",
                date = LocalDate.of(2026, 12, 1),
                slot = MealSlot.BREAKFAST,
                title = "  Oatmeal  ",
                servings = 1,
                note = "  ",
                createdAt = created,
                updatedAt = updated
            )

        val entity = plan.toEntity()

        assertEquals("Oatmeal", entity.title)
        assertEquals("BREAKFAST", entity.slot)
        assertEquals(LocalDate.of(2026, 12, 1).toEpochDay(), entity.dateEpochDay)
        assertNull(entity.note)
        assertEquals(created.toEpochMilli(), entity.createdAtEpochMilli)
        assertEquals(updated.toEpochMilli(), entity.updatedAtEpochMilli)
    }
}
