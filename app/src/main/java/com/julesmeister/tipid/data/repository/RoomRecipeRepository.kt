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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn
import com.julesmeister.tipid.data.local.household.HouseholdIdentity

@Singleton
class RoomRecipeRepository @Inject constructor(
    private val dao: RecipeDao,
    private val identity: HouseholdIdentity? = null
) : RecipeRepository {

    private val sharedScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** One shared recipe stream for every screen, mapped off the main thread. */
    private val sharedAll: Flow<List<PantryRecipe>> = dao.observeAll()
        .map { rows -> rows.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .shareIn(sharedScope, SharingStarted.WhileSubscribed(5_000L, 0L), replay = 1)

    override fun observeAll(): Flow<List<PantryRecipe>> = sharedAll

    override suspend fun getById(id: String): PantryRecipe? =
        dao.getById(id)?.toDomain()

    override fun observeFavoriteIds(): Flow<Set<String>> =
        dao.observeFavoriteIds().map { it.toSet() }

    override suspend fun toggleFavorite(recipeId: String) {
        dao.toggleFavorite(recipeId, System.currentTimeMillis())
    }

    override suspend fun upsertAll(recipes: List<PantryRecipe>, source: RecipeSource) {
        val now = System.currentTimeMillis()
        val who = if (source == RecipeSource.CATALOG) null else identity?.current()
        for (recipe in recipes) {
            require(recipe.name.isNotBlank()) { "Recipe name cannot be blank." }
            require(recipe.servings > 0) { "Recipe servings must be greater than zero." }
            val created = dao.createdAt(recipe.id) ?: now
            val rows = recipe.toRows(source.name, created, now)
            val row = if (source == RecipeSource.CATALOG) {
                rows.recipe
            } else {
                val previous = dao.getById(recipe.id)?.recipe
                rows.recipe.copy(
                    householdId = who?.householdId ?: previous?.householdId,
                    updatedByMemberId = who?.memberId ?: previous?.updatedByMemberId,
                    revision = (previous?.revision ?: 0) + 1
                )
            }
            val carried = dao.getById(recipe.id)?.steps.orEmpty()
                .filter { it.durationSeconds != null }
                .associate { it.text.trim().lowercase() to it.durationSeconds }
            val keptSteps = rows.steps.map { s ->
                if (s.durationSeconds != null) s else s.copy(durationSeconds = carried[s.text.trim().lowercase()])
            }
            dao.replace(row, rows.ingredients, keptSteps)
        }
    }

    override suspend fun archive(recipeId: String) {
        dao.setArchivedEditable(recipeId, true, System.currentTimeMillis())
    }

    override fun observeArchived(): Flow<List<PantryRecipe>> =
        dao.observeArchived().map { rows -> rows.map { it.toDomain() } }
    
    override suspend fun restore(recipeId: String) {
        dao.setArchivedEditable(recipeId, false, System.currentTimeMillis())
    }
    
    override suspend fun delete(recipeId: String) {
        dao.deleteEditable(recipeId)
    }
    
    override suspend fun setStepSeconds(recipeId: String, seconds: Map<Int, Int>) {
        if (seconds.isEmpty()) return
        dao.saveStepSeconds(recipeId, seconds, System.currentTimeMillis())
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
