package com.julesmeister.tipid.data.mapper

import com.julesmeister.tipid.data.local.entity.GroceryEntity
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.PantryUnit

fun GroceryEntity.toDomain(): GroceryItem {
    return GroceryItem(
        id = id,
        name = name,
        quantity = quantity,
        unit = unit.toPantryUnit(),
        estimatedPrice = estimatedPrice,
        actualPrice = actualPrice,
        store = store,
        isPurchased = isPurchased,
        addToPantry = addToPantry,
        purchasedAtEpochMillis = purchasedAtEpochMillis,
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis
    )
}

fun GroceryItem.toEntity(): GroceryEntity {
    return GroceryEntity(
        id = id,
        name = name,
        quantity = quantity,
        unit = unit.name,
        estimatedPrice = estimatedPrice,
        actualPrice = actualPrice,
        store = store,
        isPurchased = isPurchased,
        addToPantry = addToPantry,
        purchasedAtEpochMillis = purchasedAtEpochMillis,
        createdAtEpochMillis = createdAtEpochMillis,
        updatedAtEpochMillis = updatedAtEpochMillis
    )
}

private fun String.toPantryUnit(): PantryUnit {
    return PantryUnit.entries.firstOrNull { unit ->
        unit.name == this
    } ?: PantryUnit.PIECE
}