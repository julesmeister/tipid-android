package com.julesmeister.tipid.data.local.mealplan

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "meal_plans",
    indices = [
        Index(value = ["dateEpochDay"]),
        Index(value = ["dateEpochDay", "slot"])
    ]
)
data class MealPlanEntity(
    @PrimaryKey
    val id: String,
    val dateEpochDay: Long,
    val slot: String,
    val title: String,
    val servings: Int,
    val note: String?,
    val createdAtEpochMilli: Long,
    val updatedAtEpochMilli: Long,
    val recipeId: String? = null,
    val pantryCoverageAtPlanning: Int? = null,
    val missingIngredientCountAtPlanning: Int? = null
)
