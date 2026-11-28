package com.julesmeister.tipid.data.local.cooking

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CookedMealRatingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rating: CookedMealRatingEntity)

    @Query("DELETE FROM cooked_meal_ratings WHERE cookedMealId = :cookedMealId")
    suspend fun delete(cookedMealId: String)

    @Query("SELECT * FROM cooked_meal_ratings ORDER BY updatedAtEpochMillis DESC")
    fun observeAll(): Flow<List<CookedMealRatingEntity>>
}
