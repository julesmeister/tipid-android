package com.julesmeister.tipid.feature.planner
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import android.widget.Toast
import android.content.ClipboardManager
import android.content.ClipData

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.ui.components.TipidEyebrow
import java.time.LocalDate

private class CalendarScreenActions(
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onToday: () -> Unit,
    val onSelect: (LocalDate) -> Unit,
    val onMode: (CalendarViewMode) -> Unit,
    val onAdd: (CalendarMealSlot) -> Unit,
    val onOpenMeal: (CalendarPlannedMeal) -> Unit,
    val onOpenDay: (LocalDate) -> Unit,
    val onPlan: (PantryItem) -> Unit,
    val onRemove: (CalendarPlannedMeal) -> Unit,
    val onCopy: (CalendarAiScope) -> Unit,
    val onPaste: (CalendarAiScope) -> Unit
)

/**
 * Calendar: Day, Week, and Month views on phones; a two-pane month + agenda
 * layout on tablets (840dp and wider). Swipe the strip or grid to move in time.
 */
@Composable
fun PlannerScreen(
    viewModel: CalendarViewModel = hiltViewModel(),
    historyViewModel:
        CookingHistoryViewModel =
        hiltViewModel()
) {
    val calendarState by viewModel.uiState.collectAsStateWithLifecycle()
    val readinessFlow = remember(viewModel, calendarState.meals, calendarState.today) {
        viewModel.observeCalendarReadiness(calendarState.meals, calendarState.today)
    }
    val readinessByMeal by readinessFlow.collectAsStateWithLifecycle(initialValue = emptyMap())
    val state = remember(calendarState, readinessByMeal) {
        calendarState.copy(
            meals = calendarState.meals.map { meal ->
                meal.copy(liveReadiness = readinessByMeal[meal.id])
            }
        )
    }

    val historyState by
        historyViewModel.uiState
            .collectAsStateWithLifecycle()
    val ratingModel: MealRatingViewModel = hiltViewModel()
    val removedMeal by viewModel.removedMeal.collectAsStateWithLifecycle()
    var direction by remember { mutableIntStateOf(1) }
      var recipeViewId by rememberSaveable { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val aiScope = rememberCoroutineScope()
    var aiPaste by remember { mutableStateOf<CalendarAiScope?>(null) }
    var aiClipboard by remember { mutableStateOf("") }
    val copyPlan: (CalendarAiScope) -> Unit = { target ->
        aiScope.launch {
            val items = viewModel.onHandIngredients()
            val dates = if (target == CalendarAiScope.WEEK) CalendarLogic.weekDays(state.selectedDate) else listOf(state.selectedDate)
            if (items.isEmpty()) {
                Toast.makeText(context, "No unexpired ingredients on hand to plan with.", Toast.LENGTH_LONG).show()
            } else {
                val prompt = CalendarAiPlan.prompt(items, dates, state.today, saved = viewModel.savedRecipes.value)
                context.getSystemService(ClipboardManager::class.java)
                    ?.setPrimaryClip(ClipData.newPlainText("Tipid meal plan prompt", prompt))
                Toast.makeText(context, "Prompt copied with " + items.size + " ingredients. Paste it into an AI chat.", Toast.LENGTH_LONG).show()
            }
        }
    }
    val pastePlan: (CalendarAiScope) -> Unit = { target ->
        val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip
        val clipText = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).text?.toString().orEmpty() else ""
        aiClipboard = if (clipText.contains(CalendarAiPlan.HEADER, ignoreCase = true)) clipText else ""
        aiPaste = target
    }

    val actions = CalendarScreenActions(
        onPrevious = { direction = -1; viewModel.shift(-1) },
        onNext = { direction = 1; viewModel.shift(1) },
        onToday = {
            direction = CalendarLogic.direction(state.selectedDate, state.today).takeIf { it != 0 } ?: direction
            viewModel.goToToday()
        },
        onSelect = { date ->
            direction = CalendarLogic.direction(state.selectedDate, date).takeIf { it != 0 } ?: direction
            viewModel.selectDate(date)
        },
        onMode = viewModel::setViewMode,
        onAdd = { slot -> viewModel.openNewMeal(state.selectedDate, slot) },
        onOpenMeal = viewModel::openExistingMeal,
        onOpenDay = { date ->
            direction = CalendarLogic.direction(state.selectedDate, date).takeIf { it != 0 } ?: direction
            viewModel.selectDate(date)
            viewModel.setViewMode(CalendarViewMode.DAY)
        },
        onPlan = { item ->
            val slot = CalendarMealSlot.entries.firstOrNull { candidate ->
                state.meals.none { it.date == state.selectedDate && it.slot == candidate }
            } ?: CalendarMealSlot.DINNER
            viewModel.openNewMeal(state.selectedDate, slot, item.name)
        },
        onRemove = viewModel::removeMealSwipe,
        onCopy = copyPlan,
        onPaste = pastePlan
    )

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            CalendarRemovedBar(
                removed = removedMeal,
                onUndo = viewModel::undoRemoveMeal,
                onDismiss = viewModel::dismissRemovedMeal,
                modifier = Modifier.align(Alignment.BottomCenter).zIndex(1f).padding(16.dp).widthIn(max = 560.dp)
            )
            val viewId = recipeViewId
              if (viewId != null) {
                  CalendarRecipeView(recipeId = viewId, onClose = { recipeViewId = null })
              } else if (maxWidth >= 840.dp) {
                TabletCalendar(
                    state = state,
                    history =
                        historyState.meals,
                    direction = direction,
                    actions = actions
                )
            } else {
                PhoneCalendar(
                    state = state,
                    history =
                        historyState.meals,
                    direction = direction,
                    actions = actions
                )
            }
        }
    }

    aiPaste?.let { target ->
        val aiDates = if (target == CalendarAiScope.WEEK) CalendarLogic.weekDays(state.selectedDate) else listOf(state.selectedDate)
        CalendarAiPasteSheet(
            target = target,
            dates = aiDates,
            initialText = aiClipboard,
            existing = state.meals,
            onAdd = { meals ->
                aiPaste = null
                viewModel.importPlannedMeals(meals) { count ->
                    val message = if (count == 0) "No meals were added." else if (count == 1) "Added 1 meal to your calendar." else "Added " + count + " meals to your calendar."
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
            },
            onDismiss = { aiPaste = null }
        )
    }

    state.editor?.let { editor ->
        val meal =
            editor.mealId?.let { id ->
                state.meals.firstOrNull {
                    it.id == id
                }
            }

        CalendarMealSheet(
            editor = editor,
            readinessMeal = state.meals.firstOrNull { it.id == editor.mealId },
            onTitleChange = viewModel::updateEditorTitle,
            onSlotChange = viewModel::updateEditorSlot,
            onServingsChange = viewModel::updateEditorServings,
            onNoteChange = viewModel::updateEditorNote,
            onSave = viewModel::saveEditor,
            onDelete = {
                editor.mealId?.let(
                    viewModel::removeMeal
                )
            },
            canCook =
                meal?.recipeId != null,
            onCook = {
                meal?.let(
                    viewModel::openCooking
                )
            },
            onViewRecipe = meal?.recipeId?.let { linkedId ->
                  val open: () -> Unit = {
                      recipeViewId = linkedId
                      viewModel.closeEditor()
                  }
                  open
              },
              onDismiss = viewModel::closeEditor
        )
    }

    state.ratingPrompt.takeIf { recipeViewId == null }?.let { prompt ->
        MealRatingSheet(
            mealName = prompt.recipeName,
            initialStars = 0,
            initialReview = "",
            onSave = { stars, review ->
                ratingModel.save(
                    prompt.cookedMealId,
                    prompt.recipeId,
                    prompt.recipeName,
                    stars,
                    review
                )
                viewModel.dismissRatingPrompt()
            },
            onClear = null,
            onDismiss = viewModel::dismissRatingPrompt
        )
    }
    state.cookingEditor.takeIf { recipeViewId == null }?.let { editor ->
        CookMealSheet(
            editor = editor,
            onQuantityChange =
                viewModel::updateCookingQuantity,
            onComplete =
                viewModel::completeCooking,
            onDismiss =
                viewModel::closeCooking
        )
    }
}

@Composable
private fun PhoneCalendar(
    state: CalendarUiState,
    history:
        List<CookingHistoryMeal>,
    direction: Int,
    actions: CalendarScreenActions
) {
    val meals = state.meals
    val mealCount = remember(meals) { { date: LocalDate -> CalendarLogic.mealCount(meals, date) } }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            CalendarHeader(
                rangeTitle = CalendarLogic.rangeTitle(state.selectedDate, state.viewMode),
                showToday = state.selectedDate != state.today,
                direction = direction,
                onPrevious = actions.onPrevious,
                onNext = actions.onNext,
                onToday = actions.onToday,
                badge = if (state.viewMode == CalendarViewMode.WEEK) calendarAiBadge({ actions.onCopy(CalendarAiScope.WEEK) }, { actions.onPaste(CalendarAiScope.WEEK) }) else null,
                modifier = Modifier.calendarEntrance("calendar-header", 0)
            )
            CalendarViewModeSelector(
                selected = state.viewMode,
                onSelect = actions.onMode,
                modifier = Modifier.calendarEntrance("calendar-modes", 1)
            )
            AnimatedContent(
                targetState = state.viewMode,
                transitionSpec = { calendarFade() },
                label = "phoneCalendarMode"
            ) { mode ->
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    when (mode) {
                        CalendarViewMode.DAY -> {
                            CalendarWeekStrip(
                                selectedDate = state.selectedDate,
                                today = state.today,
                                mealCount = mealCount,
                                direction = direction,
                                onSelect = actions.onSelect,
                                modifier = Modifier.calendarSwipe(actions.onPrevious, actions.onNext)
                            )
                            CalendarDayAgenda(
                                date = state.selectedDate,
                                today = state.today,
                                meals = meals,
                                onAdd = actions.onAdd,
                                onOpen = actions.onOpenMeal, onCopy = { actions.onCopy(CalendarAiScope.DAY) }, onPaste = { actions.onPaste(CalendarAiScope.DAY) }, onRemove = actions.onRemove
                            )
                        }

                        CalendarViewMode.WEEK -> {
                            CalendarWeekStrip(
                                selectedDate = state.selectedDate,
                                today = state.today,
                                mealCount = mealCount,
                                direction = direction,
                                onSelect = actions.onSelect,
                                modifier = Modifier.calendarSwipe(actions.onPrevious, actions.onNext)
                            )
                            CalendarWeekOverview(
                                selectedDate = state.selectedDate,
                                today = state.today,
                                meals = meals,
                                onOpenDay = actions.onOpenDay
                            )
                        }

                        CalendarViewMode.MONTH -> {
                            CalendarMonthGrid(
                                selectedDate = state.selectedDate,
                                today = state.today,
                                mealCount = mealCount,
                                direction = direction,
                                onSelect = actions.onSelect,
                                cellHeight = 52.dp,
                                modifier = Modifier.calendarSwipe(actions.onPrevious, actions.onNext)
                            )
                            CalendarDayAgenda(
                                date = state.selectedDate,
                                today = state.today,
                                meals = meals,
                                onAdd = actions.onAdd,
                                onOpen = actions.onOpenMeal, onCopy = { actions.onCopy(CalendarAiScope.DAY) }, onPaste = { actions.onPaste(CalendarAiScope.DAY) }, onRemove = actions.onRemove
                            )
                        }
                    }
                    CalendarUseSoonCard(
                        items = state.useSoon,
                        today = state.today,
                        onPlan = actions.onPlan
                    )

                    CookingHistorySection(
                        meals = history
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TabletCalendar(
    state: CalendarUiState,
    history:
        List<CookingHistoryMeal>,
    direction: Int,
    actions: CalendarScreenActions
) {
    val meals = state.meals
    val mealCount = remember(meals) { { date: LocalDate -> CalendarLogic.mealCount(meals, date) } }
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(0.44f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            CalendarHeader(
                rangeTitle = CalendarLogic.rangeTitle(state.selectedDate, state.viewMode),
                showToday = state.selectedDate != state.today,
                direction = direction,
                onPrevious = actions.onPrevious,
                onNext = actions.onNext,
                onToday = actions.onToday,
                titleStyle = MaterialTheme.typography.headlineMedium,
                badge = if (state.viewMode == CalendarViewMode.WEEK) calendarAiBadge({ actions.onCopy(CalendarAiScope.WEEK) }, { actions.onPaste(CalendarAiScope.WEEK) }) else null,
                modifier = Modifier.calendarEntrance("tablet-header", 0)
            )
            CalendarViewModeSelector(
                selected = state.viewMode,
                onSelect = actions.onMode,
                modifier = Modifier.calendarEntrance("tablet-modes", 1)
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .calendarEntrance("tablet-grid", 2),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                CalendarMonthGrid(
                    selectedDate = state.selectedDate,
                    today = state.today,
                    mealCount = mealCount,
                    direction = direction,
                    onSelect = actions.onSelect,
                    cellHeight = 60.dp,
                    modifier = Modifier
                        .padding(16.dp)
                        .calendarSwipe(actions.onPrevious, actions.onNext)
                )
            }
            CalendarUseSoonCard(
                items = state.useSoon,
                today = state.today,
                onPlan = actions.onPlan,
                modifier = Modifier.calendarEntrance("tablet-use-soon", 3)
            )

            CookingHistorySection(
                meals = history,
                modifier =
                    Modifier.calendarEntrance(
                        "tablet-cooking-history",
                        4
                    )
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        Column(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            AnimatedContent(
                targetState = state.viewMode == CalendarViewMode.WEEK,
                transitionSpec = { calendarFade() },
                label = "tabletCalendarDetail"
            ) { showWeek ->
                if (showWeek) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        TipidEyebrow(text = "Week of " + CalendarLogic.weekRangeLabel(state.selectedDate))
                        CalendarWeekOverview(
                            selectedDate = state.selectedDate,
                            today = state.today,
                            meals = meals,
                            onOpenDay = actions.onOpenDay
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        CalendarWeekStrip(
                            selectedDate = state.selectedDate,
                            today = state.today,
                            mealCount = mealCount,
                            direction = direction,
                            onSelect = actions.onSelect,
                            modifier = Modifier.calendarSwipe(actions.onPrevious, actions.onNext)
                        )
                        CalendarDayAgenda(
                            date = state.selectedDate,
                            today = state.today,
                            meals = meals,
                            onAdd = actions.onAdd,
                            onOpen = actions.onOpenMeal, onCopy = { actions.onCopy(CalendarAiScope.DAY) }, onPaste = { actions.onPaste(CalendarAiScope.DAY) }, onRemove = actions.onRemove
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/** Horizontal swipe past ~64dp moves to the previous or next period. */
@Composable
private fun Modifier.calendarSwipe(onPrevious: () -> Unit, onNext: () -> Unit): Modifier {
    val previous by rememberUpdatedState(onPrevious)
    val next by rememberUpdatedState(onNext)
    return pointerInput(Unit) {
        var total = 0f
        detectHorizontalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                val threshold = 64.dp.toPx()
                when {
                    total > threshold -> previous()
                    total < -threshold -> next()
                }
            },
            onHorizontalDrag = { change, amount ->
                change.consume()
                total += amount
            }
        )
    }
}
