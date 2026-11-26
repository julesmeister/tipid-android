package com.julesmeister.tipid.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.julesmeister.tipid.data.local.entity.GroceryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GroceryDao {

    @Query(
        """
        SELECT *
        FROM grocery_items
        ORDER BY isPurchased ASC, createdAtEpochMillis DESC
        """
    )
    fun observeAll(): Flow<List<GroceryEntity>>

    @Query(
        """
        SELECT *
        FROM grocery_items
        WHERE id = :id
        LIMIT 1
        """
    )
    suspend fun getById(id: String): GroceryEntity?

    @Query(
        """
        SELECT *
        FROM grocery_items
        WHERE isPurchased = 0
        ORDER BY createdAtEpochMillis DESC
        """
    )
    fun observeRemaining(): Flow<List<GroceryEntity>>

    @Query(
        """
        SELECT *
        FROM grocery_items
        WHERE isPurchased = 1
        ORDER BY purchasedAtEpochMillis DESC
        """
    )
    fun observePurchased(): Flow<List<GroceryEntity>>

    @Query(
        """
        SELECT *
        FROM grocery_items
        WHERE name LIKE '%' || :query || '%'
           OR store LIKE '%' || :query || '%'
        ORDER BY isPurchased ASC, createdAtEpochMillis DESC
        """
    )
    fun search(query: String): Flow<List<GroceryEntity>>

    @Query(
        """
        SELECT COALESCE(SUM(estimatedPrice), 0.0)
        FROM grocery_items
        WHERE isPurchased = 0
        """
    )
    fun observeRemainingEstimatedTotal(): Flow<Double>

    @Query(
        """
        SELECT COALESCE(SUM(actualPrice), 0.0)
        FROM grocery_items
        WHERE isPurchased = 1
        """
    )
    fun observeActualSpentTotal(): Flow<Double>

    @Upsert
    suspend fun upsert(item: GroceryEntity)

    @Upsert
    suspend fun upsertAll(items: List<GroceryEntity>)

    @Query(
        """
        UPDATE grocery_items
        SET isPurchased = :isPurchased,
            actualPrice = :actualPrice,
            store = :store,
            addToPantry = :addToPantry,
            purchasedAtEpochMillis = :purchasedAtEpochMillis,
            updatedAtEpochMillis = :updatedAtEpochMillis
        WHERE id = :id
        """
    )
    suspend fun updatePurchaseStatus(
        id: String,
        isPurchased: Boolean,
        actualPrice: Double?,
        store: String?,
        addToPantry: Boolean,
        purchasedAtEpochMillis: Long?,
        updatedAtEpochMillis: Long
    )

    @Query(
        """
        DELETE FROM grocery_items
        WHERE id = :id
        """
    )
    suspend fun deleteById(id: String)

    @Query(
        """
        DELETE FROM grocery_items
        WHERE isPurchased = 1
        """
    )
    suspend fun deletePurchased()

    @Query(
        """
        DELETE FROM grocery_items
        """
    )
    suspend fun deleteAll()
}