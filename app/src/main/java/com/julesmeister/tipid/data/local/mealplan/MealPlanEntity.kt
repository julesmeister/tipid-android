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
    val missingIngredientCountAtPlanning: Int? = null,
    /** Household that owns this row. Null until a household exists on this device. */
    val householdId: String? = null,
    /** Household member who last changed this row. Local attribution only. */
    val updatedByMemberId: String? = null,
    /** Bumped on every local change, for conflict resolution once sync exists. */
    @androidx.room.ColumnInfo(defaultValue = "0")
    val revision: Int = 0,
    /** Null until the backend confirms this row. */
    val syncState: String? = null
)
