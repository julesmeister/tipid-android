package com.julesmeister.tipid.feature.planner

import com.julesmeister.tipid.data.local.cooking.CookedMealEntity
import com.julesmeister.tipid.data.local.cooking.PantryConsumptionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CookingHistoryLogicTest {

    private fun meal(
        actualCost: Double?,
        complete: Boolean
    ) =
        CookedMealEntity(
            id = "cooked",
            mealPlanId = "plan",
            recipeId = "recipe",
            recipeName = "Chicken adobo",
            servings = 4,
            cookedAtEpochMillis = 10L,
            actualCost = actualCost,
            costComplete = complete
        )

    private fun consumption(
        id: String,
        cost: Double?
    ) =
        PantryConsumptionEntity(
            id = id,
            cookedMealId = "cooked",
            pantryItemId = "pantry-$id",
            purchaseId = null,
            purchaseItemId = null,
            ingredientKey = id,
            ingredientName = id,
            quantity = 1.0,
            unit = "PIECE",
            unitCost = cost,
            cost = cost
        )

    @Test
    fun completeCostCalculatesPerServing() {
        val result =
            CookingHistoryLogic.build(
                meals =
                    listOf(
                        meal(
                            actualCost = 200.0,
                            complete = true
                        )
                    ),
                consumptions =
                    listOf(
                        consumption(
                            "chicken",
                            180.0
                        ),
                        consumption(
                            "garlic",
                            20.0
                        )
                    )
            ).single()

        assertEquals(
            200.0,
            result.knownCost,
            0.0001
        )

        assertEquals(
            50.0,
            result.costPerServing ?: -1.0,
            0.0001
        )

        assertEquals(
            0,
            result.unknownCostCount
        )
    }

    @Test
    fun partialCostRemainsIncomplete() {
        val result =
            CookingHistoryLogic.build(
                meals =
                    listOf(
                        meal(
                            actualCost = null,
                            complete = false
                        )
                    ),
                consumptions =
                    listOf(
                        consumption(
                            "chicken",
                            180.0
                        ),
                        consumption(
                            "ginger",
                            null
                        )
                    )
            ).single()

        assertEquals(
            180.0,
            result.knownCost,
            0.0001
        )

        assertEquals(
            1,
            result.unknownCostCount
        )

        assertNull(result.costPerServing)
    }
}
