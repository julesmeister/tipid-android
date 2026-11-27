package com.julesmeister.tipid.data.local.mealplan

import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.MealSlot
import java.time.Instant
import java.time.LocalDate

fun MealPlanEntity.toDomain(): MealPlan =
    MealPlan(
        id = id,
        date = LocalDate.ofEpochDay(dateEpochDay),
        slot = MealSlot.valueOf(slot),
        title = title,
        servings = servings,
        note = note,
        createdAt = Instant.ofEpochMilli(createdAtEpochMilli),
        updatedAt = Instant.ofEpochMilli(updatedAtEpochMilli),
        recipeId = recipeId,
        pantryCoverageAtPlanning =
            pantryCoverageAtPlanning,
        missingIngredientCountAtPlanning =
            missingIngredientCountAtPlanning
    )

fun MealPlan.toEntity(): MealPlanEntity =
    MealPlanEntity(
        id = id,
        dateEpochDay = date.toEpochDay(),
        slot = slot.name,
        title = title.trim(),
        servings = servings,
        note = note?.trim()?.takeIf { it.isNotEmpty() },
        createdAtEpochMilli = createdAt.toEpochMilli(),
        updatedAtEpochMilli = updatedAt.toEpochMilli(),
        recipeId = recipeId,
        pantryCoverageAtPlanning =
            pantryCoverageAtPlanning,
        missingIngredientCountAtPlanning =
            missingIngredientCountAtPlanning
    )
