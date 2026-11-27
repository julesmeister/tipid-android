package com.julesmeister.tipid.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.julesmeister.tipid.data.local.entity.PantryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PantryDao {

    @Query(
        """
        SELECT *
        FROM pantry_items
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun observeAll(): Flow<List<PantryEntity>>

    @Query(
        """
        SELECT *
        FROM pantry_items
        ORDER BY expiryDateEpochDay ASC,
                 createdAtEpochMillis ASC
        """
    )
    suspend fun getAll(): List<PantryEntity>

    @Query(
        """
        SELECT *
        FROM pantry_items
        WHERE id = :id
        LIMIT 1
        """
    )
    suspend fun getById(id: String): PantryEntity?

    @Query(
        """
        SELECT *
        FROM pantry_items
        WHERE name LIKE '%' || :query || '%'
           OR category LIKE '%' || :query || '%'
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun search(query: String): Flow<List<PantryEntity>>

    @Query(
        """
        SELECT *
        FROM pantry_items
        WHERE expiryDateEpochDay IS NOT NULL
          AND expiryDateEpochDay BETWEEN :startEpochDay AND :endEpochDay
        ORDER BY expiryDateEpochDay ASC
        """
    )
    fun observeExpiringBetween(
        startEpochDay: Long,
        endEpochDay: Long
    ): Flow<List<PantryEntity>>

    @Query(
        """
        SELECT COUNT(*)
        FROM pantry_items
        """
    )
    fun observeItemCount(): Flow<Int>

    @Upsert
    suspend fun upsert(item: PantryEntity)

    @Upsert
    suspend fun upsertAll(items: List<PantryEntity>)

    @Query(
        """
        DELETE FROM pantry_items
        WHERE id = :id
        """
    )
    suspend fun deleteById(id: String)

    @Query(
        """
        DELETE FROM pantry_items
        """
    )
    suspend fun deleteAll()
}
