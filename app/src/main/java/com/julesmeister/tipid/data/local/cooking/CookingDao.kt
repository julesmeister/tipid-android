package com.julesmeister.tipid.data.local.cooking

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CookingDao {

    @Insert
    suspend fun insertCookedMeal(
        meal: CookedMealEntity
    )

    @Insert
    suspend fun insertConsumptions(
        rows: List<PantryConsumptionEntity>
    )

    @Query(
        """
        SELECT
            purchase_items.pantryItemId AS pantryItemId,
            purchases.id AS purchaseId,
            purchase_items.id AS purchaseItemId,
            purchases.purchasedAtEpochDay AS purchasedAtEpochDay,
            purchase_items.quantity AS purchaseQuantity,
            purchase_items.unit AS purchaseUnit,
            purchase_items.linePrice AS linePrice
        FROM purchase_items
        INNER JOIN purchases
            ON purchases.id = purchase_items.purchaseId
        WHERE purchase_items.pantryItemId IN (:pantryItemIds)
        ORDER BY purchases.purchasedAtEpochDay ASC,
                 purchases.createdAtEpochMillis ASC
        """
    )
    suspend fun getCostProvenance(
        pantryItemIds: List<String>
    ): List<PantryCostProvenanceRow>

    @Query(
        """
        SELECT *
        FROM cooked_meals
        WHERE mealPlanId = :mealPlanId
        ORDER BY cookedAtEpochMillis DESC
        """
    )
    fun observeForMealPlan(
        mealPlanId: String
    ): Flow<List<CookedMealEntity>>
    @Query(
        """
        SELECT *
        FROM cooked_meals
        ORDER BY cookedAtEpochMillis DESC
        """
    )
    fun observeCookingHistory():
        Flow<List<CookedMealEntity>>

    @Query(
        """
        SELECT *
        FROM pantry_consumptions
        ORDER BY cookedMealId ASC,
                 ingredientName COLLATE NOCASE ASC
        """
    )
    fun observeAllConsumptions():
        Flow<List<PantryConsumptionEntity>>

    @Query(
        """
        SELECT *
        FROM pantry_consumptions
        WHERE pantryItemId = :pantryItemId
        ORDER BY rowid DESC
        """
    )
    fun observeUsageForPantryItem(
        pantryItemId: String
    ): Flow<List<PantryConsumptionEntity>>

    @Query(
        """
        SELECT *
        FROM pantry_consumptions
        WHERE cookedMealId = :cookedMealId
        ORDER BY ingredientName COLLATE NOCASE ASC
        """
    )
    fun observeConsumptionsForMeal(
        cookedMealId: String
    ): Flow<List<PantryConsumptionEntity>>
}
