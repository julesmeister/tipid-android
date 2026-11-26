package com.julesmeister.tipid.domain.model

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
    val updatedAtEpochMillis: Long
)
