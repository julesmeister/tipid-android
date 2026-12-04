package com.julesmeister.tipid.domain.repository

import com.julesmeister.tipid.feature.home.PantryRecipe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

enum class RecipeSource { CATALOG, AI, USER, REMOTE }

interface RecipeRepository {

    fun observeAll(): Flow<List<PantryRecipe>>

    suspend fun getById(id: String): PantryRecipe?

    fun observeFavoriteIds(): Flow<Set<String>>

    suspend fun toggleFavorite(recipeId: String)

    suspend fun upsertAll(recipes: List<PantryRecipe>, source: RecipeSource)

    /** Archives a user-created recipe. Cooked history keeps its own recipe snapshot. */
    suspend fun archive(recipeId: String) {
        throw UnsupportedOperationException("This repository cannot archive recipes.")
    }

    /** Archived user and AI recipes, newest first. */
    fun observeArchived(): Flow<List<PantryRecipe>> = flowOf(emptyList())
    
    /** Brings an archived recipe back to the library. */
    suspend fun restore(recipeId: String) {
        throw UnsupportedOperationException("This repository cannot restore recipes.")
    }
    
    /** Permanently deletes a user or AI recipe. Built-in recipes are protected. */
    suspend fun delete(recipeId: String) {
        throw UnsupportedOperationException("This repository cannot delete recipes.")
    }
    
    /** Saves how long recipe steps take (step index to seconds). */
    suspend fun setStepSeconds(recipeId: String, seconds: Map<Int, Int>) {}

    /** Seeds the catalog once and imports recipes saved before Room storage existed. */
    suspend fun ensureSeeded(pending: List<PantryRecipe> = emptyList())
}
