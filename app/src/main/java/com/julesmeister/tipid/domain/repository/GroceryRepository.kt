package com.julesmeister.tipid.domain.repository

import com.julesmeister.tipid.domain.model.GroceryItem
import kotlinx.coroutines.flow.Flow

interface GroceryRepository {

    fun observeAll(): Flow<List<GroceryItem>>

    fun observeRemaining(): Flow<List<GroceryItem>>

    fun observePurchased(): Flow<List<GroceryItem>>

    fun search(query: String): Flow<List<GroceryItem>>

    fun observeRemainingEstimatedTotal(): Flow<Double>

    fun observeActualSpentTotal(): Flow<Double>

    suspend fun getById(id: String): GroceryItem?

    suspend fun save(item: GroceryItem)

    suspend fun saveAll(items: List<GroceryItem>)

    suspend fun updatePurchaseStatus(
        id: String,
        isPurchased: Boolean,
        actualPrice: Double?,
        store: String?,
        addToPantry: Boolean,
        purchasedAtEpochMillis: Long?,
        updatedAtEpochMillis: Long
    )

    suspend fun deleteById(id: String)

    suspend fun deletePurchased()

    suspend fun deleteAll()
}