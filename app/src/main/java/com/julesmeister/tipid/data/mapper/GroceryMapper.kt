package com.julesmeister.tipid.data.mapper

import com.julesmeister.tipid.domain.model.GrocerySource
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
        updatedAtEpochMillis = updatedAtEpochMillis,
        source = GrocerySource.entries.firstOrNull { it.name == source } ?: GrocerySource.MANUAL,
        sourceRecipeId = sourceRecipeId,
        sourceRecipeName = sourceRecipeName,
        requiredQuantity = requiredQuantity,
        pantryQuantityAtCreation = pantryQuantityAtCreation,
        suggestedPurchaseQuantity = suggestedPurchaseQuantity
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
        updatedAtEpochMillis = updatedAtEpochMillis,
        source = source.name,
        sourceRecipeId = sourceRecipeId,
        sourceRecipeName = sourceRecipeName,
        requiredQuantity = requiredQuantity,
        pantryQuantityAtCreation = pantryQuantityAtCreation,
        suggestedPurchaseQuantity = suggestedPurchaseQuantity
    )
}

private fun String.toPantryUnit(): PantryUnit {
    return PantryUnit.entries.firstOrNull { unit ->
        unit.name == this
    } ?: PantryUnit.PIECE
}
