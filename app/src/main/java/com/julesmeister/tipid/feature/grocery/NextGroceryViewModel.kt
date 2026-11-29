package com.julesmeister.tipid.feature.grocery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.GrocerySource
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.domain.repository.GroceryRepository
import com.julesmeister.tipid.domain.repository.MealPlanRange
import com.julesmeister.tipid.domain.repository.MealPlanRepository
import com.julesmeister.tipid.domain.repository.PantryRepository
import com.julesmeister.tipid.domain.repository.RecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class NextGroceryUiState(
    val loading: Boolean = true,
    val suggestions: List<NextGrocerySuggestion> = emptyList(),
    val message: String? = null
) {
    val toBuy: List<NextGrocerySuggestion>
        get() = suggestions.filter {
            it.priority != NextGroceryPriority.SKIP && it.quantity > 0.0
        }
}

@HiltViewModel
class NextGroceryViewModel @Inject constructor(
    mealPlanRepository: MealPlanRepository,
    recipeRepository: RecipeRepository,
    pantryRepository: PantryRepository,
    private val groceryRepository: GroceryRepository
) : ViewModel() {
    private val today = LocalDate.now()
    private val live = NextGroceryLiveData(
        meals = mealPlanRepository.observeRange(MealPlanRange(today, today.plusDays(7))),
        recipes = recipeRepository.observeAll(),
        pantry = pantryRepository.observeAll(),
        groceries = groceryRepository.observeAll(),
        today = { today }
    )
    private val message = MutableStateFlow<String?>(null)
    private val addLock = Mutex()

    val state: StateFlow<NextGroceryUiState> = combine(live.suggestions, message) { list, note ->
        NextGroceryUiState(loading = false, suggestions = list, message = note)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), NextGroceryUiState())

    fun clearMessage() {
        message.value = null
    }

    fun add(suggestion: NextGrocerySuggestion) {
        save(suggestion.name, suggestion.unit)
    }

    fun addAll() {
        save(null, null)
    }

    /** Re-runs the engine under a lock, so a second tap finds the item already covered. */
    private fun save(name: String?, unit: PantryUnit?) {
        viewModelScope.launch {
            addLock.withLock {
                try {
                    val fresh = live.suggestions.first().filter { s ->
                        s.priority != NextGroceryPriority.SKIP && s.quantity > 0.0 &&
                            (name == null || (s.name.equals(name, ignoreCase = true) && s.unit == unit))
                    }
                    if (fresh.isEmpty()) {
                        message.value = "Already covered. Nothing to add."
                        return@withLock
                    }
                    val now = System.currentTimeMillis()
                    groceryRepository.saveAll(fresh.map { s -> toGroceryItem(s, now) })
                    message.value = if (fresh.size == 1) {
                        "Added " + fresh[0].name + " to Grocery."
                    } else {
                        "Added " + fresh.size + " items to Grocery."
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    message.value = "Could not add to Grocery. Try again."
                }
            }
        }
    }

    private fun toGroceryItem(s: NextGrocerySuggestion, now: Long): GroceryItem = GroceryItem(
        id = UUID.randomUUID().toString(),
        name = s.name,
        quantity = kotlin.math.ceil(s.quantity * 100.0) / 100.0,
        unit = s.unit,
        estimatedPrice = null,
        actualPrice = null,
        store = null,
        isPurchased = false,
        addToPantry = false,
        purchasedAtEpochMillis = null,
        createdAtEpochMillis = now,
        updatedAtEpochMillis = now,
        source = GrocerySource.RECIPE,
        sourceRecipeName = s.recipeNames.joinToString(", ")
    )
}
