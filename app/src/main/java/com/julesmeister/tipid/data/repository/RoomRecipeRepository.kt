package com.julesmeister.tipid.data.repository

import com.julesmeister.tipid.data.local.recipe.RecipeDao
import com.julesmeister.tipid.data.local.recipe.toDomain
import com.julesmeister.tipid.data.local.recipe.toRows
import com.julesmeister.tipid.domain.repository.RecipeRepository
import com.julesmeister.tipid.domain.repository.RecipeSource
import com.julesmeister.tipid.feature.home.DevelopmentRecipeCatalog
import com.julesmeister.tipid.feature.home.PantryRecipe
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoomRecipeRepository @Inject constructor(
    private val dao: RecipeDao
) : RecipeRepository {

    override fun observeAll(): Flow<List<PantryRecipe>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getById(id: String): PantryRecipe? =
        dao.getById(id)?.toDomain()

    override fun observeFavoriteIds(): Flow<Set<String>> =
        dao.observeFavoriteIds().map { it.toSet() }

    override suspend fun toggleFavorite(recipeId: String) {
        dao.toggleFavorite(recipeId, System.currentTimeMillis())
    }

    override suspend fun upsertAll(recipes: List<PantryRecipe>, source: RecipeSource) {
        val now = System.currentTimeMillis()
        for (recipe in recipes) {
            require(recipe.name.isNotBlank()) { "Recipe name cannot be blank." }
            require(recipe.servings > 0) { "Recipe servings must be greater than zero." }
            val created = dao.createdAt(recipe.id) ?: now
            val rows = recipe.toRows(source.name, created, now)
            dao.replace(rows.recipe, rows.ingredients, rows.steps)
        }
    }

    override suspend fun archive(recipeId: String) {
        dao.setArchived(recipeId, RecipeSource.USER.name, true, System.currentTimeMillis())
    }

    override suspend fun ensureSeeded(pending: List<PantryRecipe>) {
        val catalog = DevelopmentRecipeCatalog.recipes
        if (dao.countBySource(RecipeSource.CATALOG.name) < catalog.size) {
            upsertAll(catalog, RecipeSource.CATALOG)
        }
        if (pending.isNotEmpty()) {
            upsertAll(pending, RecipeSource.AI)
        }
    }
}
