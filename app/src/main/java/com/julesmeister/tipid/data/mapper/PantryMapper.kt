package com.julesmeister.tipid.data.mapper

import com.julesmeister.tipid.data.local.entity.PantryEntity
import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import java.time.LocalDate

fun PantryEntity.toDomain(): PantryItem {
    return PantryItem(
        id = id,
        name = name,
        quantity = quantity,
        unit = unit.toPantryUnit(),
        category = category.toPantryCategory(),
        expiryDate = expiryDateEpochDay?.let(LocalDate::ofEpochDay),
        isFrozen = isFrozen,
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
        purchaseDate = purchaseDateEpochDay?.let(LocalDate::ofEpochDay)
    )
}

fun PantryItem.toEntity(): PantryEntity {
    return PantryEntity(
        id = id,
        name = name,
        quantity = quantity,
        unit = unit.name,
        category = category.name,
        expiryDateEpochDay = expiryDate?.toEpochDay(),
        isFrozen = isFrozen,
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis,
        purchaseDateEpochDay = purchaseDate?.toEpochDay()
    )
}

private fun String.toPantryUnit(): PantryUnit {
    return PantryUnit.entries.firstOrNull {
        it.name == this
    } ?: PantryUnit.PIECE
}

private fun String.toPantryCategory(): PantryCategory {
    return PantryCategory.entries.firstOrNull {
        it.name == this
    } ?: PantryCategory.OTHER
}
