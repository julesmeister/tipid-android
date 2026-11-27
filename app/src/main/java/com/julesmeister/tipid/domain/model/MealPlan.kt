package com.julesmeister.tipid.domain.model

import java.time.LocalDate
import java.time.Instant

enum class MealSlot {
    BREAKFAST,
    LUNCH,
    SNACK,
    DINNER
}

data class MealPlan(
    val id: String,
    val date: LocalDate,
    val slot: MealSlot,
    val title: String,
    val servings: Int,
    val note: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
    val recipeId: String? = null,
    val pantryCoverageAtPlanning: Int? = null,
    val missingIngredientCountAtPlanning: Int? = null
)
