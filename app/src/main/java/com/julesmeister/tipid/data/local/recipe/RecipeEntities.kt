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
      val archived: Boolean = false,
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
    val text: String,
    /** Optional time this step takes, in seconds. */
    val durationSeconds: Int? = null
)
