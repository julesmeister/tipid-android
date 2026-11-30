package com.julesmeister.tipid.feature.home
import com.julesmeister.tipid.domain.repository.RecipeRepository

import java.time.Instant
import com.julesmeister.tipid.domain.repository.MealPlanRepository
import com.julesmeister.tipid.domain.model.MealSlot
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.CancellationException
import com.julesmeister.tipid.domain.repository.GroceryRepository
import com.julesmeister.tipid.data.local.TipidDatabase
import androidx.room.withTransaction
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.data.local.purchase.PurchaseDao
import com.julesmeister.tipid.domain.repository.PantryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class PantryRecipesUiState(
    val isLoading: Boolean = true,
    val recommendations:
        PantryRecipeRecommendations =
        PantryRecipeRecommendations(
            useTheseFirst = emptyList(),
            cookNow = emptyList(),
            almostThere = emptyList()
        ),
    val pantryItemCount: Int = 0,
    val priceObservationCount: Int = 0,
    val favoriteIds: Set<String> = emptySet()
)

@HiltViewModel
class PantryRecipesViewModel @Inject constructor(
    pantryRepository: PantryRepository,
    purchaseDao: PurchaseDao,
    private val groceryRepository: GroceryRepository,
    private val mealPlanRepository:
        MealPlanRepository,
    private val database: TipidDatabase,
    private val recipeRepository: RecipeRepository
) : ViewModel() {
    init {
        viewModelScope.launch {
            runCatching { recipeRepository.ensureSeeded() }
        }
    }

    private val groceryAction = MutableStateFlow(RecipeGroceryActionState())
    internal val groceryActionState = groceryAction.asStateFlow()

    private val mealPlanAction =
        MutableStateFlow(RecipeMealPlanActionState())

    internal val mealPlanActionState =
        mealPlanAction.asStateFlow()

    internal fun addMissingToGrocery(match: PantryRecipeMatch) {
        if (match.missingIngredients.isEmpty()) return
        if (groceryAction.value.isSaving) return

        groceryAction.value = RecipeGroceryActionState(recipeId = match.recipe.id, isSaving = true)
        viewModelScope.launch {
            var message: String? = null
            try {
                val result = database.withTransaction {
                    val merged = RecipeGroceryMergeLogic.merge(
                        match = match,
                        existingItems = groceryRepository.observeAll().first(),
                        now = System.currentTimeMillis()
                    )
                    if (merged.writes.isNotEmpty()) groceryRepository.saveAll(merged.writes)
                    merged
                }
                message = if (result.writes.isEmpty()) {
                    "Your remaining Grocery list already covers these ingredients."
                } else {
                    "Grocery updated: ${result.createdCount} added, ${result.updatedCount} adjusted."
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                message = "Couldn't update Grocery. Try again."
            } finally {
                groceryAction.value = RecipeGroceryActionState(
                    recipeId = match.recipe.id,
                    message = message
                )
            }
        }
    }

    internal fun planMeal(
        match: PantryRecipeMatch,
        date: LocalDate,
        slot: MealSlot,
        servings: Int
    ) {
        if (mealPlanAction.value.isSaving) {
            return
        }

        mealPlanAction.value =
            RecipeMealPlanActionState(
                recipeId = match.recipe.id,
                isSaving = true
            )

        viewModelScope.launch {
            var message: String? = null

            try {
                val plan =
                    RecipeMealPlanLogic.create(
                        match = match,
                        draft = RecipeMealPlanDraft(
                            date = date,
                            slot = slot,
                            servings = servings
                        ),
                        now = Instant.now()
                    )

                mealPlanRepository.upsert(plan)

                message =
                    "${match.recipe.name} planned for " +
                        "${slot.name.lowercase().replaceFirstChar { it.uppercase() }} " +
                        "on $date."
            } catch (
                cancelled: CancellationException
            ) {
                throw cancelled
            } catch (_: Exception) {
                message =
                    "Couldn't plan this meal. Try again."
            } finally {
                mealPlanAction.value =
                    RecipeMealPlanActionState(
                        recipeId = match.recipe.id,
                        message = message
                    )
            }
        }
    }

    internal fun toggleFavorite(recipeId: String) {
        viewModelScope.launch {
            runCatching { recipeRepository.toggleFavorite(recipeId) }
        }
    }

    internal fun clearMealPlanMessage() {
        mealPlanAction.value =
            mealPlanAction.value.copy(
                message = null
            )
    }
    internal fun clearGroceryMessage() {
        groceryAction.value = groceryAction.value.copy(message = null)
    }

    val uiState: StateFlow<PantryRecipesUiState> =
        combine(
            pantryRepository.observeAll(),
            purchaseDao.observePriceObservations(),
            recipeRepository.observeAll(),
            recipeRepository.observeFavoriteIds()
        ) { pantryItems, priceEntities, storedRecipes, favorites ->
            val prices = StorePricesLogic.build(
                priceEntities
            )

            PantryRecipesUiState(
                isLoading = false,
                recommendations =
                    PantryRecipeMatchingLogic.recommend(
                        recipes =
                            storedRecipes.ifEmpty { DevelopmentRecipeCatalog.recipes },
                        pantryItems = pantryItems,
                        prices = prices,
                        today = LocalDate.now()
                    ),
                pantryItemCount = pantryItems.size,
                favoriteIds = favorites,
                priceObservationCount =
                    priceEntities.size
            )
        }.flowOn(Dispatchers.Default).stateIn(
            scope = viewModelScope,
            started =
                SharingStarted.WhileSubscribed(5_000L),
            initialValue = PantryRecipesUiState()
        )
}

internal data class RecipeGroceryActionState(
    val recipeId: String? = null,
    val isSaving: Boolean = false,
    val message: String? = null
)

internal data class RecipeMealPlanActionState(
    val recipeId: String? = null,
    val isSaving: Boolean = false,
    val message: String? = null
)
