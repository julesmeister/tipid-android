package com.julesmeister.tipid.data.local.recipe

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "recipes",
    indices = [
        Index(value = ["source"]),
        Index(value = ["name"])
    ]
)
data class RecipeEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val category: String,
    val servings: Int,
    val artworkSeed: Int,
    val source: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
      @ColumnInfo(defaultValue = "0")
      val archived: Boolean = false
)

@Entity(
    tableName = "recipe_ingredients",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["recipeId"]),
        Index(value = ["productKey"])
    ]
)
data class RecipeIngredientEntity(
    @PrimaryKey
    val id: String,
    val recipeId: String,
    val position: Int,
    val productKey: String,
    val displayName: String,
    val quantity: Double,
    val unit: String,
    val optional: Boolean
)

@Entity(
    tableName = "recipe_steps",
    primaryKeys = ["recipeId", "position"],
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["recipeId"])
    ]
)
data class RecipeStepEntity(
    val recipeId: String,
    val position: Int,
    val text: String
)
