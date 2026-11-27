package com.julesmeister.tipid.feature.planner

import com.julesmeister.tipid.data.local.cooking.PantryCostProvenanceRow
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.home.PantryRecipeIngredient
import com.julesmeister.tipid.feature.home.PantryRecipeMatchingLogic
import java.time.LocalDate

data class CookingIngredientInput(
    val ingredient: PantryRecipeIngredient,
    val quantity: Double
)

data class PantryConsumptionDraft(
    val pantryItemId: String,
    val purchaseId: String?,
    val purchaseItemId: String?,
    val ingredientKey: String,
    val ingredientName: String,
    val quantity: Double,
    val unit: PantryUnit,
    val unitCost: Double?,
    val cost: Double?
)

data class MealCookingPlan(
    val pantryUpdates: List<PantryItem>,
    val pantryDeletes: List<String>,
    val consumptions: List<PantryConsumptionDraft>,
    val actualCost: Double?,
    val costComplete: Boolean
)

object MealCookingLogic {

    private const val EPSILON = 0.0001

    fun defaultInputs(
        recipe: PantryRecipe,
        plannedServings: Int
    ): List<CookingIngredientInput> {
        require(recipe.servings > 0)
        require(plannedServings > 0)

        val multiplier =
            plannedServings.toDouble() /
                recipe.servings.toDouble()

        return recipe.ingredients
            .filterNot { it.optional }
            .map { ingredient ->
                CookingIngredientInput(
                    ingredient = ingredient,
                    quantity =
                        ingredient.quantity *
                            multiplier
                )
            }
    }

    fun planConsumption(
        inputs: List<CookingIngredientInput>,
        pantryItems: List<PantryItem>,
        provenance: List<PantryCostProvenanceRow>,
        nowEpochMillis: Long
    ): MealCookingPlan {
        require(inputs.isNotEmpty()) {
            "At least one ingredient is required."
        }

        val working =
            pantryItems.associateBy {
                it.id
            }.toMutableMap()

        val consumptions =
            mutableListOf<PantryConsumptionDraft>()

        inputs.forEach { input ->
            require(
                input.quantity.isFinite() &&
                    input.quantity >= 0.0
            ) {
                "${input.ingredient.displayName} quantity is invalid."
            }

            if (input.quantity <= EPSILON) {
                return@forEach
            }

            var remaining = input.quantity

            val candidates =
                working.values
                    .filter { item ->
                        item.quantity > EPSILON &&
                            (
                                item.expiryDate == null ||
                                    !item.expiryDate.isBefore(
                                        LocalDate.now()
                                    )
                            ) &&
                            PantryRecipeMatchingLogic
                                .namesMatch(
                                    pantryName =
                                        item.name,
                                    ingredientKey =
                                        input.ingredient
                                            .productKey
                                ) &&
                            PantryRecipeMatchingLogic
                                .canConvert(
                                    from = item.unit,
                                    to =
                                        input.ingredient.unit
                                )
                    }
                    .sortedWith(
                        compareBy<PantryItem> {
                            it.expiryDate
                                ?: LocalDate.MAX
                        }.thenBy {
                            it.purchaseDate
                                ?: LocalDate.MAX
                        }.thenBy {
                            it.createdAtEpochMillis
                        }
                    )

            val available =
                candidates.sumOf { item ->
                    PantryRecipeMatchingLogic.convert(
                        value = item.quantity,
                        from = item.unit,
                        to = input.ingredient.unit
                    ) ?: 0.0
                }

            require(
                available + EPSILON >= remaining
            ) {
                "Not enough ${input.ingredient.displayName} in Pantry."
            }

            candidates.forEach { item ->
                if (remaining <= EPSILON) {
                    return@forEach
                }

                val availableInTarget =
                    PantryRecipeMatchingLogic.convert(
                        value = item.quantity,
                        from = item.unit,
                        to = input.ingredient.unit
                    ) ?: return@forEach

                val usedInTarget =
                    minOf(
                        remaining,
                        availableInTarget
                    )

                val usedInPantryUnit =
                    requireNotNull(
                        PantryRecipeMatchingLogic
                            .convert(
                                value = usedInTarget,
                                from =
                                    input.ingredient.unit,
                                to = item.unit
                            )
                    )

                val next =
                    (
                        item.quantity -
                            usedInPantryUnit
                        ).coerceAtLeast(0.0)

                working[item.id] =
                    item.copy(
                        quantity = next,
                        updatedAtEpochMillis =
                            nowEpochMillis
                    )

                val source =
                    provenance
                        .filter {
                            it.pantryItemId ==
                                item.id
                        }
                        .minWithOrNull(
                            compareBy<PantryCostProvenanceRow> {
                                it.purchasedAtEpochDay
                            }.thenBy {
                                it.purchaseItemId
                            }
                        )

                val unitCost =
                    source?.let {
                        unitCost(
                            source = it,
                            pantryUnit = item.unit
                        )
                    }

                consumptions +=
                    PantryConsumptionDraft(
                        pantryItemId = item.id,
                        purchaseId =
                            source?.purchaseId,
                        purchaseItemId =
                            source?.purchaseItemId,
                        ingredientKey =
                            input.ingredient
                                .productKey,
                        ingredientName =
                            input.ingredient
                                .displayName,
                        quantity =
                            usedInPantryUnit,
                        unit = item.unit,
                        unitCost = unitCost,
                        cost =
                            unitCost?.times(
                                usedInPantryUnit
                            )
                    )

                remaining -= usedInTarget
            }
        }

        val changedIds =
            consumptions.map {
                it.pantryItemId
            }.toSet()

        val changed =
            changedIds.mapNotNull {
                working[it]
            }

        val deletes =
            changed.filter {
                it.quantity <= EPSILON
            }.map {
                it.id
            }

        val updates =
            changed.filter {
                it.quantity > EPSILON
            }

        val complete =
            consumptions.isNotEmpty() &&
                consumptions.all {
                    it.cost != null
                }

        return MealCookingPlan(
            pantryUpdates = updates,
            pantryDeletes = deletes,
            consumptions = consumptions,
            actualCost =
                if (complete) {
                    consumptions.sumOf {
                        requireNotNull(it.cost)
                    }
                } else {
                    null
                },
            costComplete = complete
        )
    }

    private fun unitCost(
        source: PantryCostProvenanceRow,
        pantryUnit: PantryUnit
    ): Double? {
        val price =
            source.linePrice ?: return null

        if (
            price < 0.0 ||
            source.purchaseQuantity <= 0.0
        ) {
            return null
        }

        val sourceUnit =
            PantryUnit.entries.firstOrNull {
                it.name.equals(
                    source.purchaseUnit,
                    ignoreCase = true
                ) ||
                    it.abbreviation.equals(
                        source.purchaseUnit,
                        ignoreCase = true
                    )
            } ?: return null

        val quantity =
            PantryRecipeMatchingLogic.convert(
                value =
                    source.purchaseQuantity,
                from = sourceUnit,
                to = pantryUnit
            ) ?: return null

        if (quantity <= 0.0) {
            return null
        }

        return price / quantity
    }
}
