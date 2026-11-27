package com.julesmeister.tipid.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "grocery_items")
data class GroceryEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val quantity: Double,
    val unit: String,
    val estimatedPrice: Double?,
    val actualPrice: Double?,
    val store: String?,
    val isPurchased: Boolean,
    val addToPantry: Boolean,
    val purchasedAtEpochMillis: Long?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    @ColumnInfo(defaultValue = "'MANUAL'")
    val source: String = "MANUAL",
    val sourceRecipeId: String? = null,
    val sourceRecipeName: String? = null,
    val requiredQuantity: Double? = null,
    val pantryQuantityAtCreation: Double? = null,
    val suggestedPurchaseQuantity: Double? = null
)
