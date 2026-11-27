package com.julesmeister.tipid.feature.planner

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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    val persistenceError: String? = null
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
    pantryRepository: PantryRepository
) : ViewModel() {

    private val clock: Clock =
        Clock.systemDefaultZone()

    private val today: LocalDate =
        LocalDate.now(clock)

    private val selection =
        MutableStateFlow(
            CalendarSelectionState(
                selectedDate = today,
                viewMode = CalendarViewMode.DAY
            )
        )

    private val transient =
        MutableStateFlow(
            CalendarUiState(
                today = today,
                selectedDate = today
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
        createdAt = createdAt
    )
