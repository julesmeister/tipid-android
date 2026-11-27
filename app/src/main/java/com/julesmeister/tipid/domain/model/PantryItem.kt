package com.julesmeister.tipid.domain.model

import java.time.LocalDate

data class PantryItem(
    val id: String,
    val name: String,
    val quantity: Double,
    val unit: PantryUnit,
    val category: PantryCategory,
    val expiryDate: LocalDate?,
    val isFrozen: Boolean,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    val purchaseDate: LocalDate? = null
)
