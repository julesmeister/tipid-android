package com.julesmeister.tipid.data.local.cooking
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
@Dao
interface MealReactionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reaction: MealReactionEntity)
    @Query("SELECT * FROM meal_reactions WHERE mealKey = :mealKey")
    suspend fun find(mealKey: String): MealReactionEntity?
    @Query("SELECT * FROM meal_reactions")
    fun observeAll(): Flow<List<MealReactionEntity>>
}
