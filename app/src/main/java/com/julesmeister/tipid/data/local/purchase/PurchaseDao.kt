package com.julesmeister.tipid.data.local.purchase

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class PurchaseSummaryRow(
    val id: String,
    val storeName: String?,
    val purchasedAtEpochDay: Long,
    val currency: String,
    val declaredTotal: Double?,
    val source: String,
    val createdAtEpochMillis: Long,
    val itemCount: Int
)

data class PurchaseItemDetailRow(
    val id: String,
    val purchaseId: String,
    val pantryItemId: String?,
    val name: String,
    val normalizedName: String,
    val quantity: Double,
    val unit: String,
    val category: String,
    val linePrice: Double?,
    val estimatedShelfLifeDays: Long?,
    val estimatedExpiryEpochDay: Long?
)

data class PantryPurchaseProvenanceRow(
    val pantryItemId: String,
    val purchaseId: String,
    val purchaseItemId: String,
    val storeName: String?,
    val purchasedAtEpochDay: Long,
    val currency: String,
    val linePrice: Double?,
    val source: String
)

@Dao
interface PurchaseDao {

    @Insert
    suspend fun insertPurchase(purchase: PurchaseEntity)

    @Insert
    suspend fun insertItems(items: List<PurchaseItemEntity>)

    @Insert
    suspend fun insertPriceObservations(
        observations: List<PriceObservationEntity>
    )

    @Transaction
    suspend fun insertPurchaseGraph(
        purchase: PurchaseEntity,
        items: List<PurchaseItemEntity>,
        observations: List<PriceObservationEntity>
    ) {
        insertPurchase(purchase)
        insertItems(items)
        if (observations.isNotEmpty()) {
            insertPriceObservations(observations)
        }
    }

    @Query(
        """
        SELECT
            purchases.id,
            purchases.storeName,
            purchases.purchasedAtEpochDay,
            purchases.currency,
            purchases.declaredTotal,
            purchases.source,
            purchases.createdAtEpochMillis,
            COUNT(purchase_items.id) AS itemCount
        FROM purchases
        LEFT JOIN purchase_items
            ON purchase_items.purchaseId = purchases.id
        GROUP BY purchases.id
        ORDER BY purchases.purchasedAtEpochDay DESC,
                 purchases.createdAtEpochMillis DESC
        """
    )
    fun observePurchaseHistory(): Flow<List<PurchaseSummaryRow>>

    @Query(
        """
        SELECT *
        FROM purchase_items
        WHERE purchaseId = :purchaseId
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    suspend fun getPurchaseItems(
        purchaseId: String
    ): List<PurchaseItemEntity>

    @Query(
        """
        SELECT *
        FROM price_observations
        WHERE purchaseId = :purchaseId
        ORDER BY createdAtEpochMillis ASC
        """
    )
    suspend fun getPurchaseObservations(
        purchaseId: String
    ): List<PriceObservationEntity>

    @Query(
        """
        SELECT *
        FROM purchase_items
        WHERE purchaseId = :purchaseId
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun observePurchaseItems(
        purchaseId: String
    ): Flow<List<PurchaseItemDetailRow>>

    @Query(
        """
        SELECT
            purchase_items.pantryItemId AS pantryItemId,
            purchases.id AS purchaseId,
            purchase_items.id AS purchaseItemId,
            purchases.storeName AS storeName,
            purchases.purchasedAtEpochDay AS purchasedAtEpochDay,
            purchases.currency AS currency,
            purchase_items.linePrice AS linePrice,
            purchases.source AS source
        FROM purchase_items
        INNER JOIN purchases
            ON purchases.id = purchase_items.purchaseId
        WHERE purchase_items.pantryItemId IS NOT NULL
        """
    )
    fun observePantryProvenance():
        Flow<List<PantryPurchaseProvenanceRow>>

    @Query(
        """
        SELECT *
        FROM price_observations
        ORDER BY observedAtEpochDay DESC,
                 createdAtEpochMillis DESC
        """
    )
    fun observePriceObservations(): Flow<List<PriceObservationEntity>>

    @Query(
        """
        SELECT
            purchases.purchasedAtEpochDay AS day,
            COALESCE(
                purchases.declaredTotal,
                (SELECT SUM(purchase_items.linePrice)
                 FROM purchase_items
                 WHERE purchase_items.purchaseId = purchases.id),
                0.0
            ) AS amount
        FROM purchases
        WHERE UPPER(purchases.currency) = 'PHP'
        """
    )
    fun observePurchaseSpend(): Flow<List<PurchaseSpendRow>>

    @Query(
        """
        SELECT *
        FROM price_observations
        WHERE normalizedName = :normalizedName
        ORDER BY observedAtEpochDay DESC,
                 createdAtEpochMillis DESC
        """
    )
    fun observePriceHistory(
        normalizedName: String
    ): Flow<List<PriceObservationEntity>>

    @Query(
        """
        DELETE FROM purchases
        WHERE id = :purchaseId
        """
    )
    suspend fun deletePurchase(purchaseId: String)
    
    @Query("SELECT * FROM purchases WHERE id = :id LIMIT 1")
    suspend fun getPurchase(id: String): PurchaseEntity?
    
    @Query("SELECT * FROM purchase_items WHERE id = :id LIMIT 1")
    suspend fun getPurchaseItem(id: String): PurchaseItemEntity?
    
    @Query("SELECT * FROM price_observations WHERE purchaseItemId = :itemId")
    suspend fun getItemObservations(itemId: String): List<PriceObservationEntity>
    
    @Query("DELETE FROM purchase_items WHERE id = :id")
    suspend fun deletePurchaseItemRow(id: String)
    
    @Query("UPDATE purchases SET declaredTotal = :total WHERE id = :purchaseId")
    suspend fun setDeclaredTotal(purchaseId: String, total: Double?)
    
    /** Removes one receipt line; its price records cascade. Pantry items are kept. */
    @Transaction
    suspend fun deletePurchaseItem(itemId: String, purchaseId: String, newTotal: Double?) {
        setDeclaredTotal(purchaseId, newTotal)
        deletePurchaseItemRow(itemId)
    }
    
    /** Restores a removed line, its price records and the original total. */
    @Transaction
    suspend fun restorePurchaseItem(
        item: PurchaseItemEntity,
        observations: List<PriceObservationEntity>,
        total: Double?
    ) {
        insertItems(listOf(item))
        if (observations.isNotEmpty()) insertPriceObservations(observations)
        setDeclaredTotal(item.purchaseId, total)
    }
}

/** One purchase day and its cost: declared total, else the sum of its line prices. */
data class PurchaseSpendRow(
    val day: Long,
    val amount: Double
)
