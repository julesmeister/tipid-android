package com.julesmeister.tipid.domain.repository

import com.julesmeister.tipid.domain.model.PantryItem
import kotlinx.coroutines.flow.Flow

interface PantryRepository {

    fun observeAll(): Flow<List<PantryItem>>

    fun search(query: String): Flow<List<PantryItem>>

    fun observeExpiringBetween(
        startEpochDay: Long,
        endEpochDay: Long
    ): Flow<List<PantryItem>>

    fun observeItemCount(): Flow<Int>

    suspend fun getById(id: String): PantryItem?

    suspend fun save(item: PantryItem)

    suspend fun saveAll(items: List<PantryItem>)

    suspend fun deleteById(id: String)

    suspend fun deleteAll()
}
