package com.julesmeister.tipid.feature.grocery

import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.MealSlot
import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.home.PantryRecipeIngredient
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class NextGroceryReviewLogicTest {
    private val today = LocalDate.of(2026, 12, 4)
    private val adobo = PantryRecipe(
        "adobo", "Adobo", "Dinner", 2,
        listOf(
            PantryRecipeIngredient("chicken", "Chicken", 500.0, PantryUnit.GRAM, false),
            PantryRecipeIngredient("garlic", "Garlic", 2.0, PantryUnit.PIECE, false)
        ),
        emptyList(), 0
    )
    private val plan = MealPlan(
        id = "p1", date = today, slot = MealSlot.DINNER, title = "Adobo", servings = 2, note = null,
        createdAt = Instant.EPOCH, updatedAt = Instant.EPOCH, recipeId = "adobo"
    )

    private fun listed(name: String, quantity: Double, unit: PantryUnit) = GroceryItem(
        id = name, name = name, quantity = quantity, unit = unit, estimatedPrice = null, actualPrice = null,
        store = null, isPurchased = false, addToPantry = false, purchasedAtEpochMillis = null,
        createdAtEpochMillis = 0L, updatedAtEpochMillis = 0L
    )

    private fun stocked(name: String, quantity: Double, unit: PantryUnit) = PantryItem(
        name, name, quantity, unit, PantryCategory.OTHER, null, false, 0L, 0L
    )

    @Test
    fun classifiesStaleCoveredAndNeededItems() {
        val rows = NextGroceryReviewLogic.build(
            plans = listOf(plan),
            recipes = listOf(adobo),
            pantry = listOf(stocked("Garlic", 5.0, PantryUnit.PIECE)),
            groceries = listOf(
                listed("Chicken", 0.5, PantryUnit.KILOGRAM),
                listed("Garlic", 2.0, PantryUnit.PIECE),
                listed("Soap", 1.0, PantryUnit.PIECE)
            ),
            from = today,
            to = today.plusDays(6)
        )
        assertEquals(GroceryReviewStatus.NOT_NEEDED, rows.first { it.item.name == "Soap" }.status)
        assertEquals(GroceryReviewStatus.COVERED_BY_PANTRY, rows.first { it.item.name == "Garlic" }.status)
        val chicken = rows.first { it.item.name == "Chicken" }
        assertEquals(GroceryReviewStatus.NEEDED, chicken.status)
        assertEquals(0.5, chicken.planNeed, 0.0001)
    }

    @Test
    fun ignoresPurchasedItemsAndMealsOutsideTheRange() {
        val rows = NextGroceryReviewLogic.build(
            plans = listOf(plan.copy(date = today.plusDays(10))),
            recipes = listOf(adobo),
            pantry = emptyList(),
            groceries = listOf(listed("Chicken", 1.0, PantryUnit.KILOGRAM), listed("Rice", 1.0, PantryUnit.KILOGRAM).copy(isPurchased = true)),
            from = today,
            to = today.plusDays(6)
        )
        assertEquals(1, rows.size)
        assertEquals(GroceryReviewStatus.NOT_NEEDED, rows[0].status)
    }
}
