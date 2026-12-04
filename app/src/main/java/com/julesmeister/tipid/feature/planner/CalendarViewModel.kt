package com.julesmeister.tipid.feature.planner
import kotlinx.coroutines.flow.StateFlow
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.domain.repository.RecipeSource
import com.julesmeister.tipid.domain.repository.RecipeRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import kotlinx.coroutines.flow.first

import java.util.Locale
import com.julesmeister.tipid.feature.home.PantryRecipeMatchingLogic
import com.julesmeister.tipid.feature.home.DevelopmentRecipeCatalog
import com.julesmeister.tipid.data.mapper.toEntity
import com.julesmeister.tipid.data.mapper.toDomain
import com.julesmeister.tipid.data.local.cooking.PantryConsumptionEntity
import com.julesmeister.tipid.data.local.cooking.CookedMealEntity
import com.julesmeister.tipid.data.local.TipidDatabase
import androidx.room.withTransaction
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.MealSlot
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.repository.MealPlanRange
import com.julesmeister.tipid.domain.repository.MealPlanRepository
import com.julesmeister.tipid.domain.repository.PantryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.asStateFlow

data class CalendarMealEditor(
    val mealId: String? = null,
    val date: LocalDate,
    val slot: CalendarMealSlot,
    val title: String = "",
    val servings: Int = 2,
    val note: String = "",
    val createdAt: Instant? = null,
    val error: String? = null
) {
    val isEditing: Boolean
        get() = mealId != null
}

data class CalendarUiState(
    val today: LocalDate,
    val selectedDate: LocalDate,
    val viewMode: CalendarViewMode = CalendarViewMode.DAY,
    val meals: List<CalendarPlannedMeal> = emptyList(),
    val useSoon: List<PantryItem> = emptyList(),
    val editor: CalendarMealEditor? = null,
    val isSaving: Boolean = false,
    val persistenceError: String? = null,
    val cookingEditor: CookMealEditor? = null,
    val cookingMessage: String? = null,
    val ratingPrompt: CookedRatingPrompt? = null
)

/** Offered right after a meal is cooked so it can be rated. */
data class CookedRatingPrompt(
    val cookedMealId: String,
    val recipeId: String,
    val recipeName: String
)

private data class CalendarSelectionState(
    val selectedDate: LocalDate,
    val viewMode: CalendarViewMode
)

private data class CalendarPersistentContent(
    val meals: List<CalendarPlannedMeal>,
    val useSoon: List<PantryItem>
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val mealPlanRepository: MealPlanRepository,
    private val pantryRepository: PantryRepository,
    private val database: TipidDatabase,
    private val recipeRepository: RecipeRepository,
    private val cookingSessions: com.julesmeister.tipid.feature.cooking.CookingSessionStore,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val storedRecipes =
        recipeRepository.observeAll().stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList<PantryRecipe>()
        )

    init {
        viewModelScope.launch {
            runCatching {
                val pending = CalendarAiRecipeStore.current(appContext)
                recipeRepository.ensureSeeded(pending)
                if (pending.isNotEmpty()) CalendarAiRecipeStore.clear(appContext)
            }
        }
    }

    internal val savedRecipes: StateFlow<List<PantryRecipe>>
        get() = storedRecipes

    private val clock: Clock =
        Clock.systemDefaultZone()

    private val today: LocalDate =
        LocalDate.now(clock)

    private val restoredView = TipidViewState.loadCalendar(appContext, today)
    
    private val selection =
        MutableStateFlow(
            CalendarSelectionState(
                selectedDate = restoredView.date,
                viewMode = restoredView.mode
            )
        )

    private val persistSelection = viewModelScope.launch {
        selection.collect { TipidViewState.saveCalendar(appContext, it.selectedDate, it.viewMode, today) }
    }
    
    private val transient =
        MutableStateFlow(
            CalendarUiState(
                today = today,
                selectedDate = restoredView.date,
                viewMode = restoredView.mode
            )
        )

    private val visibleMeals:
        Flow<List<CalendarPlannedMeal>> =
        selection
            .map { state ->
                visibleRange(
                    selectedDate = state.selectedDate,
                    viewMode = state.viewMode
                )
            }
            .distinctUntilChanged()
            .flatMapLatest { range ->
                mealPlanRepository
                    .observeRange(range)
                    .map { plans ->
                        plans.map { plan ->
                            plan.toCalendarMeal()
                        }
                    }
            }

    private val useSoon:
        Flow<List<PantryItem>> =
        pantryRepository
            .observeExpiringBetween(
                startEpochDay = today.toEpochDay(),
                endEpochDay =
                    today
                        .plusDays(USE_SOON_WINDOW_DAYS)
                        .toEpochDay()
            )
            .map { expiring ->
                expiring
                    .sortedBy { item ->
                        item.expiryDate?.toEpochDay()
                            ?: Long.MAX_VALUE
                    }
                    .take(USE_SOON_LIMIT)
            }

    private val persistentContent:
        Flow<CalendarPersistentContent> =
        combine(
            visibleMeals,
            useSoon
        ) { meals, pantryItems ->
            CalendarPersistentContent(
                meals = meals,
                useSoon = pantryItems
            )
        }

    val uiState =
        combine(
            transient,
            selection,
            persistentContent
        ) { transientState, selected, content ->
            transientState.copy(
                selectedDate = selected.selectedDate,
                viewMode = selected.viewMode,
                meals = content.meals,
                useSoon = content.useSoon
            )
        }.stateIn(
            scope = viewModelScope,
            started =
                SharingStarted.WhileSubscribed(5_000),
            initialValue = transient.value
        )

    fun selectDate(
        date: LocalDate
    ) {
        selection.update {
            it.copy(selectedDate = date)
        }
    }

    fun setViewMode(
        mode: CalendarViewMode
    ) {
        selection.update {
            it.copy(viewMode = mode)
        }
    }

    fun shift(
        steps: Long
    ) {
        selection.update { current ->
            current.copy(
                selectedDate =
                    CalendarLogic.shift(
                        date = current.selectedDate,
                        mode = current.viewMode,
                        steps = steps
                    )
            )
        }
    }

    fun goToToday() {
        selection.update {
            it.copy(selectedDate = today)
        }
    }

    fun openNewMeal(
        date: LocalDate,
        slot: CalendarMealSlot,
        title: String = ""
    ) {
        transient.update {
            it.copy(
                editor =
                    CalendarMealEditor(
                        date = date,
                        slot = slot,
                        title = title
                    ),
                persistenceError = null
            )
        }
    }

    internal fun observeCalendarReadiness(
        meals: List<CalendarPlannedMeal>,
        today: LocalDate
    ): Flow<Map<String, CalendarLiveReadiness>> =
        combine(pantryRepository.observeAll(), recipeRepository.observeAll()) { pantryItems, storedList ->
            val readinessRecipes = (storedList + DevelopmentRecipeCatalog.recipes).distinctBy { it.id }
            buildMap {
                for (meal in meals) {
                    val readiness = CalendarLiveReadinessLogic.resolve(
                        recipeId = meal.recipeId,
                        plannedServings = meal.servings,
                        pantryItems = pantryItems,
                        today = today,
                        recipes = readinessRecipes
                    )
                    if (readiness != null) put(meal.id, readiness)
                }
            }
        }.flowOn(Dispatchers.Default)

    fun openExistingMeal(
        meal: CalendarPlannedMeal
    ) {
        transient.update {
            it.copy(
                editor =
                    CalendarMealEditor(
                        mealId = meal.id,
                        date = meal.date,
                        slot = meal.slot,
                        title = meal.title,
                        servings = meal.servings,
                        note = meal.note.orEmpty(),
                        createdAt = meal.createdAt
                    ),
                persistenceError = null
            )
        }
    }

    fun updateEditorTitle(
        value: String
    ) {
        transient.update { state ->
            state.copy(
                editor =
                    state.editor?.copy(
                        title =
                            value.take(
                                CalendarLogic.MAX_TITLE_LENGTH + 10
                            ),
                        error = null
                    )
            )
        }
    }

    fun updateEditorSlot(
        slot: CalendarMealSlot
    ) {
        transient.update { state ->
            state.copy(
                editor =
                    state.editor?.copy(slot = slot)
            )
        }
    }

    fun updateEditorServings(
        value: Int
    ) {
        transient.update { state ->
            state.copy(
                editor =
                    state.editor?.copy(
                        servings =
                            CalendarLogic.clampServings(value)
                    )
            )
        }
    }

    fun updateEditorNote(
        value: String
    ) {
        transient.update { state ->
            state.copy(
                editor =
                    state.editor?.copy(
                        note = value.take(NOTE_LIMIT)
                    )
            )
        }
    }

    fun closeEditor() {
        transient.update {
            it.copy(
                editor = null,
                persistenceError = null
            )
        }
    }

    fun saveEditor() {
        val editor =
            transient.value.editor ?: return

        val problem =
            CalendarLogic.validateTitle(editor.title)

        if (problem != null) {
            transient.update {
                it.copy(
                    editor =
                        editor.copy(error = problem)
                )
            }
            return
        }

        transient.update {
            it.copy(
                isSaving = true,
                persistenceError = null
            )
        }

        viewModelScope.launch {
            try {
                val now = clock.instant()

                mealPlanRepository.upsert(
                    MealPlan(
                        id =
                            editor.mealId
                                ?: UUID.randomUUID().toString(),
                        date = editor.date,
                        slot = editor.slot.toDomain(),
                        title = editor.title.trim(),
                        servings =
                            CalendarLogic.clampServings(
                                editor.servings
                            ),
                        note =
                            editor.note
                                .trim()
                                .takeIf { value -> value.isNotEmpty() },
                        createdAt =
                            editor.createdAt ?: now,
                        updatedAt = now
                    )
                )

                selection.update {
                    it.copy(selectedDate = editor.date)
                }

                transient.update {
                    it.copy(
                        editor = null,
                        isSaving = false,
                        persistenceError = null
                    )
                }
            } catch (exception: Exception) {
                transient.update {
                    it.copy(
                        isSaving = false,
                        persistenceError =
                            exception.message
                                ?: "Meal could not be saved."
                    )
                }
            }
        }
    }

    /** Starts cooking mode for a recipe with steps; recipes without steps go straight to the record sheet. */
    fun openCooking(meal: CalendarPlannedMeal) {
        val linkedId = meal.recipeId ?: return
        val linked = (storedRecipes.value + DevelopmentRecipeCatalog.recipes).firstOrNull { it.id == linkedId } ?: return
        if (linked.steps.any { it.isNotBlank() }) {
            transient.update { it.copy(editor = null) }
            cookingSessions.start(meal.id, linked, meal.servings)
        } else {
            openCookingSheet(meal.id, linkedId, meal.servings)
        }
    }
    
    /** Opens the sheet that records the cooked meal and takes ingredients from the Pantry. */
    internal fun openCookingSheet(mealId: String, recipeId: String, plannedServings: Int) {
        val meal = CookingSheetTarget(mealId, plannedServings)
        val recipe =
            (storedRecipes.value + DevelopmentRecipeCatalog.recipes)
                .firstOrNull {
                    it.id == recipeId
                } ?: return

        viewModelScope.launch {
            try {
                val pantryItems =
                    database.pantryDao()
                        .getAll()
                        .map { it.toDomain() }

                val defaults =
                    MealCookingLogic.defaultInputs(
                        recipe = recipe,
                        plannedServings =
                            meal.servings
                    )

                val rows =
                    defaults.map { input ->
                        val available =
                            pantryItems
                                .filter {
                                    PantryRecipeMatchingLogic
                                        .namesMatch(
                                            it.name,
                                            input.ingredient
                                                .productKey
                                        ) &&
                                        PantryRecipeMatchingLogic
                                            .canConvert(
                                                it.unit,
                                                input.ingredient
                                                    .unit
                                            )
                                }
                                .sumOf {
                                    PantryRecipeMatchingLogic
                                        .convert(
                                            it.quantity,
                                            it.unit,
                                            input.ingredient
                                                .unit
                                        ) ?: 0.0
                                }

                        CookingIngredientEditor(
                            ingredient =
                                input.ingredient,
                            quantityText =
                                formatCookingQuantity(
                                    input.quantity
                                ),
                            availableQuantity =
                                available
                        )
                    }

                transient.update {
                    it.copy(
                        editor = null,
                        cookingEditor =
                            CookMealEditor(
                                mealId = meal.id,
                                recipeId = recipe.id,
                                recipeName = recipe.name,
                                servings = meal.servings,
                                ingredients = rows
                            ),
                        persistenceError = null
                    )
                }
            } catch (exception: Exception) {
                transient.update {
                    it.copy(
                        persistenceError =
                            exception.message
                                ?: "Cooking could not be opened."
                    )
                }
            }
        }
    }

    /** Plans the recipe for today in the slot that fits the time of day, then opens cooking. */
    fun cookRecipeNow(recipe: PantryRecipe, servings: Int) {
        viewModelScope.launch {
            try {
                val now = clock.instant()
                val hour = java.time.LocalTime.now(clock).hour
                val slot = when {
                    hour < 11 -> MealSlot.BREAKFAST
                    hour < 15 -> MealSlot.LUNCH
                    hour < 18 -> MealSlot.SNACK
                    else -> MealSlot.DINNER
                }
                val plan = MealPlan(
                    id = UUID.randomUUID().toString(),
                    date = today,
                    slot = slot,
                    title = recipe.name.trim().take(CalendarLogic.MAX_TITLE_LENGTH),
                    servings = CalendarLogic.clampServings(servings),
                    note = null,
                    createdAt = now,
                    updatedAt = now,
                    recipeId = recipe.id,
                    pantryCoverageAtPlanning = 100,
                    missingIngredientCountAtPlanning = 0
                )
                mealPlanRepository.upsert(plan)
                openCooking(plan.toCalendarMeal())
            } catch (exception: Exception) {
                transient.update {
                    it.copy(persistenceError = exception.message ?: "Cooking could not be started.")
                }
            }
        }
    }

    fun dismissRatingPrompt() {
        transient.update { it.copy(ratingPrompt = null) }
    }

    fun consumeCookingMessage() {
        transient.update { it.copy(cookingMessage = null) }
    }

    fun updateCookingQuantity(
        ingredientKey: String,
        value: String
    ) {
        val cleaned =
            value.filter {
                it.isDigit() ||
                    it == '.' ||
                    it == ','
            }.replace(',', '.')
                .take(12)

        transient.update { state ->
            state.copy(
                cookingEditor =
                    state.cookingEditor?.copy(
                        ingredients =
                            state.cookingEditor
                                .ingredients
                                .map { row ->
                                    if (
                                        row.ingredient
                                            .productKey ==
                                        ingredientKey
                                    ) {
                                        row.copy(
                                            quantityText =
                                                cleaned,
                                            error = null
                                        )
                                    } else {
                                        row
                                    }
                                },
                        error = null
                    )
            )
        }
    }

    fun closeCooking() {
        transient.update {
            it.copy(
                cookingEditor = null
            )
        }
    }

    fun completeCooking() {
        val editor =
            transient.value.cookingEditor
                ?: return

        if (editor.isSaving) {
            return
        }

        val inputs =
            editor.ingredients.map { row ->
                val quantity =
                    row.quantityText
                        .trim()
                        .toDoubleOrNull()

                require(
                    quantity != null &&
                        quantity.isFinite() &&
                        quantity >= 0.0
                ) {
                    "Enter valid non-negative usage."
                }

                CookingIngredientInput(
                    ingredient =
                        row.ingredient,
                    quantity =
                        quantity
                )
            }

        transient.update {
            it.copy(
                cookingEditor =
                    editor.copy(
                        isSaving = true,
                        error = null
                    )
            )
        }

        viewModelScope.launch {
            try {
                val cookingId =
                    UUID.randomUUID()
                        .toString()

                val result =
                    database.withTransaction {
                        val pantryEntities =
                            database.pantryDao()
                                .getAll()

                        val pantryItems =
                            pantryEntities.map {
                                it.toDomain()
                            }

                        val provenance =
                            database.cookingDao()
                                .getCostProvenance(
                                    pantryEntities.map {
                                        it.id
                                    }
                                )

                        val plan =
                            MealCookingLogic
                                .planConsumption(
                                    inputs = inputs,
                                    pantryItems =
                                        pantryItems,
                                    provenance =
                                        provenance,
                                    nowEpochMillis =
                                        clock.millis()
                                )

                        if (
                            plan.pantryUpdates
                                .isNotEmpty()
                        ) {
                            database.pantryDao()
                                .upsertAll(
                                    plan.pantryUpdates
                                        .map {
                                            it.toEntity()
                                        }
                                )
                        }

                        plan.pantryDeletes
                            .forEach {
                                database.pantryDao()
                                    .deleteById(it)
                            }

                        database.cookingDao()
                            .insertCookedMeal(
                                CookedMealEntity(
                                    id = cookingId,
                                    mealPlanId =
                                        editor.mealId,
                                    recipeId =
                                        editor.recipeId,
                                    recipeName =
                                        editor.recipeName,
                                    servings =
                                        editor.servings,
                                    cookedAtEpochMillis =
                                        clock.millis(),
                                    actualCost =
                                        plan.actualCost,
                                    costComplete =
                                        plan.costComplete
                                )
                            )

                        database.cookingDao()
                            .insertConsumptions(
                                plan.consumptions
                                    .map { row ->
                                        PantryConsumptionEntity(
                                            id =
                                                UUID.randomUUID()
                                                    .toString(),
                                            cookedMealId =
                                                cookingId,
                                            pantryItemId =
                                                row.pantryItemId,
                                            purchaseId =
                                                row.purchaseId,
                                            purchaseItemId =
                                                row.purchaseItemId,
                                            ingredientKey =
                                                row.ingredientKey,
                                            ingredientName =
                                                row.ingredientName,
                                            quantity =
                                                row.quantity,
                                            unit =
                                                row.unit.name,
                                            unitCost =
                                                row.unitCost,
                                            cost =
                                                row.cost
                                        )
                                    }
                            )

                        plan
                    }

                val cost =
                    if (
                        result.costComplete &&
                        result.actualCost != null
                    ) {
                        " Actual cost: " +
                            String.format(
                                Locale.US,
                                "₱%.2f.",
                                result.actualCost
                            )
                    } else {
                        " Actual cost is partly unknown."
                    }

                transient.update {
                    it.copy(
                        cookingEditor = null,
                          ratingPrompt = CookedRatingPrompt(
                              cookingId,
                              editor.recipeId,
                              editor.recipeName
                          ),
                        cookingMessage =
                            editor.recipeName +
                                " completed." +
                                cost,
                        persistenceError = null
                    )
                }
            } catch (exception: Exception) {
                transient.update {
                    it.copy(
                        cookingEditor =
                            editor.copy(
                                isSaving = false,
                                error =
                                    exception.message
                                        ?: "Cooking could not be completed."
                            )
                    )
                }
            }
        }
    }
    /** Pantry items that still have stock and have not expired, soonest expiry first. */
    internal suspend fun onHandIngredients(): List<PantryItem> {
        val items = pantryRepository.observeAll().first()
        return items
            .filter { item ->
                val expiry = item.expiryDate
                item.quantity > 0.0 && (expiry == null || !expiry.isBefore(today))
            }
            .sortedWith(
                compareBy<PantryItem> { it.expiryDate?.toEpochDay() ?: Long.MAX_VALUE }
                    .thenBy { it.name.lowercase(Locale.US) }
            )
    }

    /** Saves meals produced by an AI plan and reports how many were saved. */
    internal fun importPlannedMeals(meals: List<CalendarAiMeal>, onDone: (Int) -> Unit) {
        if (meals.isEmpty()) {
            onDone(0)
            return
        }
        viewModelScope.launch {
            try {
                val now = clock.instant()
                var saved = 0
                database.withTransaction {
                val fresh = meals.filter { !it.reused }.mapNotNull { it.recipe }.distinctBy { it.id }
                recipeRepository.upsertAll(fresh, RecipeSource.AI)
                for (meal in meals) {
                    mealPlanRepository.upsert(
                        MealPlan(
                            id = UUID.randomUUID().toString(),
                            date = meal.date,
                            slot = meal.slot.toDomain(),
                            title = meal.title.trim(),
                            servings = CalendarLogic.clampServings(meal.servings),
                            note = meal.note?.trim()?.takeIf { value -> value.isNotEmpty() },
                            recipeId = meal.recipe?.id,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                    saved++
                }
                }
                transient.update { it.copy(persistenceError = null) }
                onDone(saved)
            } catch (exception: Exception) {
                transient.update { it.copy(persistenceError = exception.message ?: "Meals could not be saved.") }
                onDone(0)
            }
        }
    }

    fun removeMeal(
        id: String
    ) {
        transient.update { state ->
            state.copy(
                isSaving = true,
                persistenceError = null
            )
        }

        viewModelScope.launch {
            try {
                mealPlanRepository.delete(id)

                transient.update { state ->
                    state.copy(
                        editor =
                            state.editor?.takeIf { editor ->
                                editor.mealId != id
                            },
                        isSaving = false,
                        persistenceError = null
                    )
                }
            } catch (exception: Exception) {
                transient.update { state ->
                    state.copy(
                        isSaving = false,
                        persistenceError =
                            exception.message
                                ?: "Meal could not be removed."
                    )
                }
            }
        }
    }

    private val removedMealState = MutableStateFlow<CalendarPlannedMeal?>(null)
    internal val removedMeal: StateFlow<CalendarPlannedMeal?> = removedMealState.asStateFlow()
    
    /** Swipe removal: deletes the planned meal and keeps it for Undo. Recipe, photos and ratings stay. */
    internal fun removeMealSwipe(meal: CalendarPlannedMeal) {
        viewModelScope.launch {
            try {
                mealPlanRepository.delete(meal.id)
                transient.update { state ->
                    state.copy(editor = state.editor?.takeIf { it.mealId != meal.id }, persistenceError = null)
                }
                removedMealState.value = meal
            } catch (exception: Exception) {
                transient.update { it.copy(persistenceError = exception.message ?: "Meal could not be removed.") }
            }
        }
    }
    
    internal fun undoRemoveMeal() {
        val last = removedMealState.value ?: return
        removedMealState.value = null
        viewModelScope.launch {
            runCatching {
                mealPlanRepository.upsert(
                    MealPlan(
                        id = last.id, date = last.date, slot = last.slot.toDomain(), title = last.title,
                        servings = last.servings, note = last.note, createdAt = last.createdAt,
                        updatedAt = clock.instant(), recipeId = last.recipeId,
                        pantryCoverageAtPlanning = last.pantryCoverageAtPlanning,
                        missingIngredientCountAtPlanning = last.missingIngredientCountAtPlanning
                    )
                )
            }
        }
    }
    
    internal fun dismissRemovedMeal() {
        removedMealState.value = null
    }
    
    private companion object {
        const val USE_SOON_WINDOW_DAYS = 7L
        const val USE_SOON_LIMIT = 5
        const val NOTE_LIMIT = 80
    }
}

internal fun visibleRange(
    selectedDate: LocalDate,
    viewMode: CalendarViewMode
): MealPlanRange =
    when (viewMode) {
        CalendarViewMode.DAY -> {
            val start =
                CalendarLogic.weekStart(selectedDate)

            MealPlanRange(
                start = start,
                endInclusive = start.plusDays(6)
            )
        }

        CalendarViewMode.WEEK -> {
            val start =
                CalendarLogic.weekStart(selectedDate)

            MealPlanRange(
                start = start,
                endInclusive = start.plusDays(6)
            )
        }

        CalendarViewMode.MONTH -> {
            val cells =
                CalendarLogic.monthGrid(
                    YearMonth.from(selectedDate)
                )

            MealPlanRange(
                start = cells.first().date,
                endInclusive = cells.last().date
            )
        }
    }

private fun CalendarMealSlot.toDomain():
    MealSlot =
    MealSlot.valueOf(name)

private fun MealSlot.toPresentation():
    CalendarMealSlot =
    CalendarMealSlot.valueOf(name)

private fun MealPlan.toCalendarMeal():
    CalendarPlannedMeal =
    CalendarPlannedMeal(
        id = id,
        date = date,
        slot = slot.toPresentation(),
        title = title,
        servings = servings,
        note = note,
        createdAt = createdAt,
        recipeId = recipeId,
        pantryCoverageAtPlanning =
            pantryCoverageAtPlanning,
        missingIngredientCountAtPlanning =
            missingIngredientCountAtPlanning
    )

private data class CookingSheetTarget(val id: String, val servings: Int)
