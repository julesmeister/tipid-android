package com.julesmeister.tipid.data.local.cooking

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "cooked_meal_ratings",
    foreignKeys = [
        ForeignKey(
            entity = CookedMealEntity::class,
            parentColumns = ["id"],
            childColumns = ["cookedMealId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class CookedMealRatingEntity(
    @PrimaryKey val cookedMealId: String,
    val recipeId: String,
    val recipeName: String,
    val stars: Int,
    val review: String?,
    val updatedAtEpochMillis: Long
)
