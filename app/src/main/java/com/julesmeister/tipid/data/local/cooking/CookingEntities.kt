package com.julesmeister.tipid.data.local.cooking

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cooked_meals",
    indices = [
        Index(value = ["mealPlanId"]),
        Index(value = ["recipeId"]),
        Index(value = ["cookedAtEpochMillis"])
    ]
)
data class CookedMealEntity(
    @PrimaryKey
    val id: String,
    val mealPlanId: String,
    val recipeId: String,
    val recipeName: String,
    val servings: Int,
    val cookedAtEpochMillis: Long,
    val actualCost: Double?,
    val costComplete: Boolean
)

@Entity(
    tableName = "pantry_consumptions",
    foreignKeys = [
        ForeignKey(
            entity = CookedMealEntity::class,
            parentColumns = ["id"],
            childColumns = ["cookedMealId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["cookedMealId"]),
        Index(value = ["pantryItemId"]),
        Index(value = ["purchaseId"]),
        Index(value = ["purchaseItemId"])
    ]
)
data class PantryConsumptionEntity(
    @PrimaryKey
    val id: String,
    val cookedMealId: String,
    val pantryItemId: String,
    val purchaseId: String?,
    val purchaseItemId: String?,
    val ingredientKey: String,
    val ingredientName: String,
    val quantity: Double,
    val unit: String,
    val unitCost: Double?,
    val cost: Double?
)

data class PantryCostProvenanceRow(
    val pantryItemId: String,
    val purchaseId: String,
    val purchaseItemId: String,
    val purchasedAtEpochDay: Long,
    val purchaseQuantity: Double,
    val purchaseUnit: String,
    val linePrice: Double?
)
