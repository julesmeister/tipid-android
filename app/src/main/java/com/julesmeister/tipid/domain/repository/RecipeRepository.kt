package com.julesmeister.tipid.domain.repository

import com.julesmeister.tipid.feature.home.PantryRecipe
import kotlinx.coroutines.flow.Flow

enum class RecipeSource { CATALOG, AI, USER, REMOTE }

interface RecipeRepository {

    fun observeAll(): Flow<List<PantryRecipe>>

    suspend fun getById(id: String): PantryRecipe?

    fun observeFavoriteIds(): Flow<Set<String>>

    suspend fun toggleFavorite(recipeId: String)

    suspend fun upsertAll(recipes: List<PantryRecipe>, source: RecipeSource)

    /** Seeds the catalog once and imports recipes saved before Room storage existed. */
    suspend fun ensureSeeded(pending: List<PantryRecipe> = emptyList())
}
