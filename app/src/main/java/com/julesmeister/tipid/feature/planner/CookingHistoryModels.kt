package com.julesmeister.tipid.feature.planner

import com.julesmeister.tipid.data.local.cooking.CookedMealEntity
import com.julesmeister.tipid.data.local.cooking.PantryConsumptionEntity

data class CookingHistoryIngredient(
    val pantryItemId: String,
    val ingredientName: String,
    val quantity: Double,
    val unit: String,
    val cost: Double?
)

data class CookingHistoryMeal(
    val id: String,
    val mealPlanId: String,
    val recipeId: String,
    val recipeName: String,
    val servings: Int,
    val cookedAtEpochMillis: Long,
    val actualCost: Double?,
    val costComplete: Boolean,
    val knownCost: Double,
    val unknownCostCount: Int,
    val ingredients: List<CookingHistoryIngredient>
) {
    val costPerServing: Double?
        get() =
            actualCost?.takeIf {
                servings > 0
            }?.div(servings)
}

object CookingHistoryLogic {

    fun build(
        meals: List<CookedMealEntity>,
        consumptions:
            List<PantryConsumptionEntity>
    ): List<CookingHistoryMeal> {
        val byMeal =
            consumptions.groupBy {
                it.cookedMealId
            }

        return meals
            .sortedByDescending {
                it.cookedAtEpochMillis
            }
            .map { meal ->
                val rows =
                    byMeal[meal.id].orEmpty()

                val ingredients =
                    rows.map { row ->
                        CookingHistoryIngredient(
                            pantryItemId =
                                row.pantryItemId,
                            ingredientName =
                                row.ingredientName,
                            quantity = row.quantity,
                            unit = row.unit,
                            cost = row.cost
                        )
                    }

                CookingHistoryMeal(
                    id = meal.id,
                    mealPlanId =
                        meal.mealPlanId,
                    recipeId = meal.recipeId,
                    recipeName =
                        meal.recipeName,
                    servings = meal.servings,
                    cookedAtEpochMillis =
                        meal.cookedAtEpochMillis,
                    actualCost =
                        meal.actualCost,
                    costComplete =
                        meal.costComplete,
                    knownCost =
                        rows.mapNotNull {
                            it.cost
                        }.sum(),
                    unknownCostCount =
                        rows.count {
                            it.cost == null
                        },
                    ingredients =
                        ingredients
                )
            }
    }
}
