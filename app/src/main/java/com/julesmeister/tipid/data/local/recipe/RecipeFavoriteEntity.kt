package com.julesmeister.tipid.data.local.recipe

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recipe_favorites")
data class RecipeFavoriteEntity(
    @PrimaryKey
    val recipeId: String,
    val createdAtEpochMillis: Long
)
