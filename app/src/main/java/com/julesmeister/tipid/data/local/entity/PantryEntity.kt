package com.julesmeister.tipid.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pantry_items")
data class PantryEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val quantity: Double,
    val unit: String,
    val category: String,
    val expiryDateEpochDay: Long?,
    val isFrozen: Boolean,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val purchaseDateEpochDay: Long? = null
)
