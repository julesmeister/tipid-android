package com.julesmeister.tipid.domain.model

enum class GrocerySource { MANUAL, RECIPE, MIXED }

data class GroceryItem(
    val id: String,
    val name: String,
    val quantity: Double,
    val unit: PantryUnit,
    val estimatedPrice: Double?,
    val actualPrice: Double?,
    val store: String?,
    val isPurchased: Boolean,
    val addToPantry: Boolean,
    val purchasedAtEpochMillis: Long?,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val source: GrocerySource = GrocerySource.MANUAL,
    val sourceRecipeId: String? = null,
    val sourceRecipeName: String? = null,
    val requiredQuantity: Double? = null,
    val pantryQuantityAtCreation: Double? = null,
    val suggestedPurchaseQuantity: Double? = null
)
