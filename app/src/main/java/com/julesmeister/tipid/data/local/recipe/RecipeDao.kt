package com.julesmeister.tipid.data.local.recipe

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
    @Query("SELECT * FROM recipes ORDER BY name COLLATE NOCASE ASC")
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
