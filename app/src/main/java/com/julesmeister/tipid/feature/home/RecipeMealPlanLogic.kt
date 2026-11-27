package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.MealSlot
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class RecipeMealPlanDraft(
    val date: LocalDate,
    val slot: MealSlot,
    val servings: Int
) {
    init {
        require(servings > 0) {
            "Servings must be greater than zero."
        }
    }
}

object RecipeMealPlanLogic {

    fun create(
        match: PantryRecipeMatch,
        draft: RecipeMealPlanDraft,
        now: Instant,
        idFactory: () -> String = {
            UUID.randomUUID().toString()
        }
    ): MealPlan =
        MealPlan(
            id = idFactory(),
            date = draft.date,
            slot = draft.slot,
            title = match.recipe.name,
            servings = draft.servings,
            note = planningNote(match),
            createdAt = now,
            updatedAt = now,
            recipeId = match.recipe.id,
            pantryCoverageAtPlanning =
                match.weightedPantryCoverage,
            missingIngredientCountAtPlanning =
                match.missingIngredientCount
        )

    fun planningNote(
        match: PantryRecipeMatch
    ): String =
        when {
            match.canCookNow ->
                "Ready to cook from Pantry"

            match.missingIngredientCount == 1 ->
                "1 ingredient missing at planning"

            else ->
                "${match.missingIngredientCount} ingredients missing at planning"
        }
}
