package com.julesmeister.tipid.data.local.mealplan

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MealPlanDao {

    @Query(
        """
        SELECT *
        FROM meal_plans
        WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay
        ORDER BY dateEpochDay ASC,
            CASE slot
                WHEN 'BREAKFAST' THEN 0
                WHEN 'LUNCH' THEN 1
                WHEN 'SNACK' THEN 2
                WHEN 'DINNER' THEN 3
                ELSE 4
            END ASC,
            title COLLATE NOCASE ASC
        """
    )
    fun observeRange(
        startEpochDay: Long,
        endEpochDay: Long
    ): Flow<List<MealPlanEntity>>

    @Query(
        """
        SELECT *
        FROM meal_plans
        WHERE id = :id
        LIMIT 1
        """
    )
    fun observeById(
        id: String
    ): Flow<MealPlanEntity?>

    @Query(
        """
        SELECT *
        FROM meal_plans
        WHERE id = :id
        LIMIT 1
        """
    )
    suspend fun getById(
        id: String
    ): MealPlanEntity?

    @Upsert
    suspend fun upsert(
        entity: MealPlanEntity
    )

    @Query("DELETE FROM meal_plans WHERE id = :id")
    suspend fun deleteById(
        id: String
    )

    @Query("DELETE FROM meal_plans")
    suspend fun deleteAll()
}
