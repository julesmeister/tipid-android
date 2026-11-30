package com.julesmeister.tipid.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.repository.MealPlanRange
import com.julesmeister.tipid.domain.repository.MealPlanRepository
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.repository.GroceryRepository
import com.julesmeister.tipid.domain.repository.PantryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class HomeViewModel @Inject constructor(
    pantryRepository: PantryRepository,
    groceryRepository: GroceryRepository,
    private val mealPlanRepository: MealPlanRepository
) : ViewModel() {

    private val today = LocalDate.now()
    private val expiryLimit = today.plusDays(7)

    private val pantryData: Flow<PantryData> = combine(
        pantryRepository.observeItemCount(),
        pantryRepository.observeExpiringBetween(
            startEpochDay = today.toEpochDay(),
            endEpochDay = expiryLimit.toEpochDay()
        )
    ) { pantryCount, expiringItems ->
        PantryData(
            pantryCount = pantryCount,
            expiringItems = expiringItems
        )
    }

    private val groceryItemsData: Flow<GroceryItemsData> = combine(
        groceryRepository.observeRemaining(),
        groceryRepository.observePurchased()
    ) { remainingItems, purchasedItems ->
        GroceryItemsData(
            remainingItems = remainingItems,
            purchasedItems = purchasedItems
        )
    }

    private val groceryTotalsData: Flow<GroceryTotalsData> = combine(
        groceryRepository.observeRemainingEstimatedTotal(),
        groceryRepository.observeActualSpentTotal()
    ) { estimatedTotal, actualTotal ->
        GroceryTotalsData(
            estimatedTotal = estimatedTotal,
            actualTotal = actualTotal
        )
    }

    val uiState = combine(
        pantryData,
        groceryItemsData,
        groceryTotalsData
    ) { pantry, groceryItems, groceryTotals ->
        HomeUiState(
            isLoading = false,
            pantryItemCount = pantry.pantryCount,
            expiringItems = pantry.expiringItems,
            remainingGroceryItems = groceryItems.remainingItems,
            purchasedGroceryItems = groceryItems.purchasedItems,
            estimatedGroceryTotal = groceryTotals.estimatedTotal,
            actualSpentTotal = groceryTotals.actualTotal
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        initialValue = HomeUiState()
    )

    internal fun observeCookToday(date: LocalDate): Flow<CookTodayState> =
        mealPlanRepository.observeRange(MealPlanRange(start = date, endInclusive = date))
            .map<List<MealPlan>, CookTodayState> { meals ->
                CookTodayState.Ready(meals.sortedBy { it.createdAt })
            }
            .catch { emit(CookTodayState.Unavailable) }

    private val removedMealState = MutableStateFlow<MealPlan?>(null)
    internal val removedMeal: StateFlow<MealPlan?> = removedMealState.asStateFlow()
    
    /** Removes a meal from today's schedule. The recipe, photos and ratings stay. */
    internal fun removeTodayMeal(meal: MealPlan) {
        viewModelScope.launch {
            runCatching {
                mealPlanRepository.delete(meal.id)
                removedMealState.value = meal
            }
        }
    }
    
    internal fun undoRemoveTodayMeal() {
        val last = removedMealState.value ?: return
        removedMealState.value = null
        viewModelScope.launch { runCatching { mealPlanRepository.upsert(last) } }
    }
    
    internal fun dismissRemovedTodayMeal() {
        removedMealState.value = null
    }
    
    private data class PantryData(
        val pantryCount: Int,
        val expiringItems: List<PantryItem>
    )

    private data class GroceryItemsData(
        val remainingItems: List<GroceryItem>,
        val purchasedItems: List<GroceryItem>
    )

    private data class GroceryTotalsData(
        val estimatedTotal: Double,
        val actualTotal: Double
    )
}
