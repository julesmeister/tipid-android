package com.julesmeister.tipid.data.local.photo

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import java.io.File
import kotlinx.coroutines.flow.Flow

/** One meal photo. The JPEG lives in app storage; Room keeps the reference for offline use. */
@Entity(tableName = "meal_photos", indices = [Index(value = ["recipeId"])])
data class MealPhotoEntity(
    @PrimaryKey val id: String,
    val recipeId: String,
    val fileName: String,
    val caption: String,
    val position: Int,
    val isCover: Boolean,
    val width: Int,
    val height: Int,
    /** LOCAL until photos sync to the backend. */
    val syncState: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
    /** Household that owns this row. Null until a household exists on this device. */
    val householdId: String? = null,
    /** Household member who last changed this row. Local attribution only. */
    val updatedByMemberId: String? = null,
    /** Bumped on every local change, for conflict resolution once sync exists. */
    @androidx.room.ColumnInfo(defaultValue = "0")
    val revision: Int = 0
)

/** Cover photo and photo count for one meal card. */
data class MealPhotoCover(val file: File, val count: Int, val version: Long)

@Dao
interface MealPhotoDao {
    @Query(
        "SELECT * FROM meal_photos WHERE recipeId = :recipeId " +
            "ORDER BY position ASC, createdAtEpochMillis ASC"
    )
    fun observeForRecipe(recipeId: String): Flow<List<MealPhotoEntity>>

    @Query("SELECT * FROM meal_photos ORDER BY recipeId ASC, position ASC")
    fun observeAll(): Flow<List<MealPhotoEntity>>

    @Query(
        "SELECT * FROM meal_photos WHERE recipeId = :recipeId " +
            "ORDER BY position ASC, createdAtEpochMillis ASC"
    )
    suspend fun listForRecipe(recipeId: String): List<MealPhotoEntity>

    @Query("SELECT * FROM meal_photos WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MealPhotoEntity?

    @Upsert
    suspend fun upsert(entity: MealPhotoEntity)

    @Upsert
    suspend fun upsertAll(entities: List<MealPhotoEntity>)

    @Query("DELETE FROM meal_photos WHERE id = :id")
    suspend fun deleteById(id: String)
}
