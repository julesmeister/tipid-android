package com.julesmeister.tipid.data.local.cooking
import androidx.room.Entity
import androidx.room.PrimaryKey
@Entity(tableName = "meal_reactions")
data class MealReactionEntity(
    @PrimaryKey val mealKey: String,
    val title: String,
    val favorite: Boolean,
    val stars: Int,
    val review: String?,
    val updatedAtEpochMillis: Long
)
