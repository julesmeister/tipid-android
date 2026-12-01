package com.julesmeister.tipid.feature.grocery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.MealSlot
import com.julesmeister.tipid.data.local.purchase.PurchaseDao
import java.time.Instant
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.domain.model.GrocerySource
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.domain.repository.GroceryRepository
import com.julesmeister.tipid.domain.repository.MealPlanRange
import com.julesmeister.tipid.domain.repository.MealPlanRepository
import com.julesmeister.tipid.domain.repository.PantryRepository
import com.julesmeister.tipid.domain.repository.RecipeRepository
import android.content.Context
import com.julesmeister.tipid.feature.planner.TipidViewState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import com.julesmeister.tipid.feature.planner.CalendarLogic
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn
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
    private val mealPlanRepository: MealPlanRepository,
    recipeRepository: RecipeRepository,
    pantryRepository: PantryRepository,
    private val groceryRepository: GroceryRepository,
    purchaseDao: PurchaseDao,
    @ApplicationContext private val appContext: Context
) : ViewModel() {
    private val today = LocalDate.now()
    private val live = NextGroceryLiveData(
        meals = mealPlanRepository.observeRange(MealPlanRange(today, today.plusDays(7))),
        recipes = recipeRepository.observeAll(),
        pantry = pantryRepository.observeAll(),
        groceries = groceryRepository.observeAll(),
        today = { today }
    )
    private val selectedRecipeServings = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val allRecipes = recipeRepository.observeAll()
    private val allPantry = pantryRepository.observeAll()
    private val allGroceries = groceryRepository.observeAll()
    val pantryItems = allPantry.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())
    private val weekStart = MutableStateFlow(TipidViewState.loadGrocery(appContext, today).weekStart)
    val weekStartState: StateFlow<LocalDate> = weekStart

    @OptIn(ExperimentalCoroutinesApi::class)
    val weekPlans = weekStart.flatMapLatest { start ->
        mealPlanRepository.observeRange(
        MealPlanRange(start, start.plusDays(6))
    ) }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList<MealPlan>()
    )
    private val allPlans = mealPlanRepository.observeRange(
        MealPlanRange(today, today.plusDays(7))
    )

    fun toggleRecipe(id: String, defaultServings: Int) {
        selectedRecipeServings.value = selectedRecipeServings.value.toMutableMap().apply {
            if (containsKey(id)) remove(id)
            else put(id, defaultServings.coerceAtLeast(1))
        }
    }

    fun changeRecipeServings(id: String, servings: Int) {
        if (id !in selectedRecipeServings.value) return
        selectedRecipeServings.value = selectedRecipeServings.value +
            (id to servings.coerceIn(1, 50))
    }
    private val priceObservations = purchaseDao.observePriceObservations()
    val priceObservationsState = priceObservations.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())
    private val message = MutableStateFlow<String?>(null)
    private val addLock = Mutex()
    val groceryItems = groceryRepository.observeRemaining().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList()
    )

    fun updateGroceryQuantity(id: String, quantity: Double) {
        if (!quantity.isFinite() || quantity <= 0.0) {
            message.value = "Quantity must be greater than zero."
            return
        }
        viewModelScope.launch {
            addLock.withLock {
                try {
                    val current = groceryRepository.getById(id)
                    if (current == null || current.isPurchased) {
                        message.value = "Grocery item is no longer available."
                        return@withLock
                    }
                    groceryRepository.save(current.copy(
                        quantity = quantity,
                        estimatedPrice = current.estimatedPrice?.let { old ->
                            if (current.quantity > 0.0) {
                                kotlin.math.round(old * quantity / current.quantity * 100.0) / 100.0
                            } else {
                                old
                            }
                        },
                        updatedAtEpochMillis = System.currentTimeMillis()
                    ))
                    message.value = "Grocery quantity updated."
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    message.value = "Could not update Grocery item."
                }
            }
        }
    }

    fun removeGroceryItem(id: String) {
        viewModelScope.launch {
            addLock.withLock {
                try {
                    val current = groceryRepository.getById(id)
                    if (current == null || current.isPurchased) {
                        message.value = "Grocery item is no longer available."
                        return@withLock
                    }
                    groceryRepository.deleteById(id)
                    message.value = "Removed from Grocery."
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    message.value = "Could not remove Grocery item."
                }
            }
        }
    }

    val galleryState = combine(allRecipes, selectedRecipeServings) { recipes, selected ->
        recipes to selected
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L),
        emptyList<PantryRecipe>() to emptyMap())
    private val selectedRecipePlans = combine(
        allRecipes, selectedRecipeServings
    ) { recipes, selected ->
        recipes.filter { it.id in selected }.map { recipe ->
            MealPlan(
                id = "next-grocery:" + recipe.id,
                date = today,
                slot = MealSlot.DINNER,
                title = recipe.name,
                servings = selected[recipe.id] ?: recipe.servings,
                note = null,
                createdAt = Instant.EPOCH,
                updatedAt = Instant.EPOCH,
                recipeId = recipe.id
            )
        }
    }

    private val suggestionsSource = combine(
        weekPlans, selectedRecipePlans, allRecipes, allPantry, allGroceries, weekStart
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val plans = values[0] as List<MealPlan>
        @Suppress("UNCHECKED_CAST")
        val selected = values[1] as List<MealPlan>
        @Suppress("UNCHECKED_CAST")
        val recipes = values[2] as List<PantryRecipe>
        @Suppress("UNCHECKED_CAST")
        val pantry = values[3] as List<com.julesmeister.tipid.domain.model.PantryItem>
        @Suppress("UNCHECKED_CAST")
        val groceries = values[4] as List<GroceryItem>
        val start = values[5] as LocalDate
        val from = maxOf(start, today)
        val to = start.plusDays(6)
        NextGroceryLogic.build(today, plans + selected.map { it.copy(date = from) }, recipes, pantry, groceries, from, to)
    }.flowOn(Dispatchers.Default)

    private val combinedSuggestions = suggestionsSource.shareIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000L), replay = 1
    )

    val priceSummary = combine(combinedSuggestions, priceObservations) { items, prices ->
        NextGroceryPricing.estimate(items, prices)
    }.flowOn(Dispatchers.Default).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000L),
        NextGroceryPricing.estimate(emptyList(), emptyList())
    )

    val state: StateFlow<NextGroceryUiState> = combine(combinedSuggestions, message) { list, note ->
        NextGroceryUiState(loading = false, suggestions = list, message = note)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), NextGroceryUiState())

    fun assignWeekMeal(date: LocalDate, slot: MealSlot, recipeId: String) {
        if (date.isBefore(today)) {
            message.value = "Pick today or a later day."
            return
        }
        viewModelScope.launch {
            try {
                val recipe = allRecipes.first().firstOrNull { it.id == recipeId }
                    ?: return@launch
                val existing = weekPlans.value.firstOrNull { it.date == date && it.slot == slot }
                val now = Instant.now()
                mealPlanRepository.upsert(MealPlan(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    date = date, slot = slot, title = recipe.name,
                    servings = selectedRecipeServings.value[recipeId] ?: recipe.servings,
                    note = existing?.note,
                    createdAt = existing?.createdAt ?: now, updatedAt = now,
                    recipeId = recipeId
                ))
                message.value = "Meal saved to Calendar."
            } catch (failure: Exception) {
                message.value = "Could not save the meal."
            }
        }
    }

    fun removeWeekMeal(id: String) {
        viewModelScope.launch {
            try {
                mealPlanRepository.delete(id)
                message.value = "Meal removed from Calendar."
            } catch (failure: Exception) {
                message.value = "Could not remove the meal."
            }
        }
    }

    private val showWeek = MutableStateFlow(TipidViewState.loadGrocery(appContext, today).showWeek)
    val showWeekState: StateFlow<Boolean> = showWeek
    
    fun setShowWeek(value: Boolean) {
        showWeek.value = value
        TipidViewState.saveGroceryShowWeek(appContext, value)
    }
    
    private fun saveWeek() {
        TipidViewState.saveGroceryWeek(appContext, weekStart.value, today)
    }
    
    fun shiftWeek(steps: Long) {
        weekStart.value = weekStart.value.plusWeeks(steps)
        saveWeek()
    }

    fun resetWeek() {
        weekStart.value = CalendarLogic.weekStart(today)
        saveWeek()
    }

    /** Estimated ingredient cost per planned day, from recorded prices only. */
    val weekDayCosts: StateFlow<Map<LocalDate, Double>> = combine(
        weekPlans, allRecipes, priceObservations
    ) { plans, recipes, prices ->
        val byId = recipes.associateBy { it.id }
        plans.groupBy { it.date }.mapValues { entry ->
            val needs = entry.value.flatMap { plan ->
                val recipe = byId[plan.recipeId] ?: return@flatMap emptyList<NextGrocerySuggestion>()
                val factor = plan.servings.toDouble() / recipe.servings.coerceAtLeast(1)
                recipe.ingredients.filter { !it.optional && it.quantity > 0.0 }.map { ingredient ->
                    NextGrocerySuggestion(
                        name = ingredient.displayName,
                        quantity = ingredient.quantity * factor,
                        unit = ingredient.unit,
                        priority = NextGroceryPriority.MEAL_PLAN,
                        reason = "Planned meal",
                        recipeNames = listOf(recipe.name)
                    )
                }
            }
            NextGroceryPricing.estimate(needs, prices).lowestRecordedTotal
        }
    }.flowOn(Dispatchers.Default).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyMap<LocalDate, Double>()
    )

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
                    val fresh = suggestionsSource.first().filter { s ->
                        s.priority != NextGroceryPriority.SKIP && s.quantity > 0.0 &&
                            (name == null || (s.name.equals(name, ignoreCase = true) && s.unit == unit))
                    }
                    if (fresh.isEmpty()) {
                        message.value = "Already covered. Nothing to add."
                        return@withLock
                    }
                    val now = System.currentTimeMillis()
                    val priced = NextGroceryPricing.estimate(fresh, priceObservations.first())
                    groceryRepository.saveAll(
                        fresh.map { s ->
                            val cost = priced.itemPrices[NextGroceryPricing.keyOf(s)]?.estimatedCost
                            toGroceryItem(s, now, cost)
                        }
                    )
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

    private fun toGroceryItem(s: NextGrocerySuggestion, now: Long, cost: Double?): GroceryItem = GroceryItem(
        id = UUID.randomUUID().toString(),
        name = s.name,
        quantity = kotlin.math.ceil(s.quantity * 100.0) / 100.0,
        unit = s.unit,
        estimatedPrice = cost?.let { kotlin.math.round(it * 100.0) / 100.0 },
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
