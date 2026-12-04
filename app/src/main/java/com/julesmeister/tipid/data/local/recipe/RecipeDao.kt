package com.julesmeister.tipid.data.local.recipe
import androidx.room.OnConflictStrategy

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class RecipeWithDetails(
    @Embedded
    val recipe: RecipeEntity,
    @Relation(parentColumn = "id", entityColumn = "recipeId")
    val ingredients: List<RecipeIngredientEntity>,
    @Relation(parentColumn = "id", entityColumn = "recipeId")
    val steps: List<RecipeStepEntity>
)

@Dao
interface RecipeDao {

    @Transaction
    @Query("SELECT * FROM recipes WHERE archived = 0 ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<RecipeWithDetails>>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RecipeWithDetails?

    @Query("SELECT createdAtEpochMillis FROM recipes WHERE id = :id LIMIT 1")
    suspend fun createdAt(id: String): Long?

    @Query("SELECT COUNT(*) FROM recipes WHERE source = :source")
    suspend fun countBySource(source: String): Int

    @Upsert
    suspend fun upsertRecipe(entity: RecipeEntity)

    /** Archives a recipe of one source. Cooked history keeps its own snapshot. */
    @Query("UPDATE recipes SET archived = :archived, updatedAtEpochMillis = :now WHERE id = :id AND source = :source")
    suspend fun setArchived(id: String, source: String, archived: Boolean, now: Long)
    
    /** Archived user and AI recipes, newest first. Built-in recipes are never archived. */
    @Transaction
    @Query("SELECT * FROM recipes WHERE archived = 1 AND source != 'CATALOG' " +
        "ORDER BY updatedAtEpochMillis DESC")
    fun observeArchived(): Flow<List<RecipeWithDetails>>
    
    /** Archives or restores any non-catalog recipe. */
    @Query("UPDATE recipes SET archived = :archived, updatedAtEpochMillis = :now " +
        "WHERE id = :id AND source != 'CATALOG'")
    suspend fun setArchivedEditable(id: String, archived: Boolean, now: Long)
    
    @Query("DELETE FROM recipes WHERE id = :id AND source != 'CATALOG'")
    suspend fun deleteEditableRow(id: String)
    
    /** Permanently deletes a non-catalog recipe; ingredients and steps cascade. */
    @Transaction
    suspend fun deleteEditable(id: String) {
        removeFavorite(id)
        deleteEditableRow(id)
    }

    @Insert
    suspend fun insertIngredients(rows: List<RecipeIngredientEntity>)

    @Insert
    suspend fun insertSteps(rows: List<RecipeStepEntity>)

    @Query("DELETE FROM recipe_ingredients WHERE recipeId = :recipeId")
    suspend fun deleteIngredients(recipeId: String)

    @Query("DELETE FROM recipe_steps WHERE recipeId = :recipeId")
    suspend fun deleteSteps(recipeId: String)

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT recipeId FROM recipe_favorites")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM recipe_favorites WHERE recipeId = :id")
    suspend fun favoriteCount(id: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addFavorite(row: RecipeFavoriteEntity)

    @Query("DELETE FROM recipe_favorites WHERE recipeId = :id")
    suspend fun removeFavorite(id: String)

    /** Adds the recipe to favorites, or removes it when already saved. */
    @Transaction
    suspend fun toggleFavorite(id: String, now: Long) {
        if (favoriteCount(id) > 0) {
            removeFavorite(id)
        } else {
            addFavorite(RecipeFavoriteEntity(id, now))
        }
    }

    /** Saves how long a recipe step takes. */
    @Query("UPDATE recipe_steps SET durationSeconds = :seconds WHERE recipeId = :recipeId AND position = :position")
    suspend fun setStepSeconds(recipeId: String, position: Int, seconds: Int?)

    @Query("UPDATE recipes SET revision = revision + 1, updatedAtEpochMillis = :now WHERE id = :recipeId AND source != 'CATALOG'")
    suspend fun touchRecipe(recipeId: String, now: Long)

    /** Saves step times and bumps the recipe revision, atomically. */
    @Transaction
    suspend fun saveStepSeconds(recipeId: String, seconds: Map<Int, Int>, now: Long) {
        seconds.forEach { (position, value) -> setStepSeconds(recipeId, position, value) }
        touchRecipe(recipeId, now)
    }

    /** Replaces one recipe with its ingredients and steps atomically. */
    @Transaction
    suspend fun replace(
        recipe: RecipeEntity,
        ingredients: List<RecipeIngredientEntity>,
        steps: List<RecipeStepEntity>
    ) {
        upsertRecipe(recipe)
        deleteIngredients(recipe.id)
        deleteSteps(recipe.id)
        if (ingredients.isNotEmpty()) insertIngredients(ingredients)
        if (steps.isNotEmpty()) insertSteps(steps)
    }
}
