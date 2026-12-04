package com.julesmeister.tipid.feature.grocery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.feature.planner.CalendarLogic
import com.julesmeister.tipid.ui.components.TipidHeaderPill
import com.julesmeister.tipid.ui.components.TipidHeaderStepper
import com.julesmeister.tipid.ui.components.TipidChip
import com.julesmeister.tipid.ui.components.TipidChipSize
import com.julesmeister.tipid.ui.components.TipidListEmpty
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidScreen
import com.julesmeister.tipid.ui.components.TipidScreenHeader
import com.julesmeister.tipid.ui.components.tipidPageColumnsFor
import com.julesmeister.tipid.ui.components.tipidScreenWidth
import java.time.LocalDate

/** Tablet destination in the bottom bar. */
@Composable
fun NextGroceryScreen() {
    TipidScreen {
        item(key = "next-grocery") { NextGroceryContent(onDashboard = null) }
    }
}

/** Phone entry: shown inside Discover from the header view selector. */
@Composable
internal fun NextGroceryView(onDashboard: () -> Unit) {
    NextGroceryContent(onDashboard = onDashboard)
}

@Composable
private fun NextGroceryContent(
    onDashboard: (() -> Unit)?,
    viewModel: NextGroceryViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val gallery by viewModel.galleryState.collectAsStateWithLifecycle()
    val groceryItems by viewModel.groceryItems.collectAsStateWithLifecycle()
    val prices by viewModel.priceSummary.collectAsStateWithLifecycle()
    val weekPlans by viewModel.weekPlans.collectAsStateWithLifecycle()
    val weekStart by viewModel.weekStartState.collectAsStateWithLifecycle()
    val dayCosts by viewModel.weekDayCosts.collectAsStateWithLifecycle()
    val photoModel: MealPhotosViewModel = hiltViewModel()
    val covers by photoModel.covers.collectAsStateWithLifecycle()
    var photoRecipeId by rememberSaveable { mutableStateOf<String?>(null) }
    val showWeek by viewModel.showWeekState.collectAsStateWithLifecycle()
    var flowMode by rememberSaveable { mutableStateOf(false) }
    var reviewMode by rememberSaveable { mutableStateOf(false) }
    val reviewRows by viewModel.reviewRows.collectAsStateWithLifecycle()
    val reviewMoved by viewModel.reviewMovedState.collectAsStateWithLifecycle()
    val lastMove by viewModel.lastReviewMoveState.collectAsStateWithLifecycle()
    val pantryItems by viewModel.pantryItems.collectAsStateWithLifecycle()
    val flowPriceRows by viewModel.priceObservationsState.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<GroceryItem?>(null) }
    val today = remember { LocalDate.now() }
    val currentWeek = remember { CalendarLogic.weekStart(today) }
    val toBuy = state.toBuy
    val listedTotal = groceryItems.sumOf { it.estimatedPrice ?: 0.0 }
    val breakdown by viewModel.costBreakdown.collectAsStateWithLifecycle()
    val aiUndo by viewModel.aiPriceUndoState.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val tripCard: @Composable () -> Unit = {
        NextGroceryEstimateCard(
            prices, listedTotal, groceryItems.size,
            onCopyPrompt = {
                viewModel.aiPricePrompt()?.let { text ->
                    context.getSystemService(android.content.ClipboardManager::class.java)
                        ?.setPrimaryClip(android.content.ClipData.newPlainText("Tipid price prompt", text))
                    android.widget.Toast.makeText(context, "Prompt copied. Paste it into any AI, then copy its reply.",
                        android.widget.Toast.LENGTH_LONG).show()
                }
            },
            onPastePrices = {
                val clip = context.getSystemService(android.content.ClipboardManager::class.java)?.primaryClip
                val text = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).coerceToText(context).toString() else ""
                if (text.isBlank()) {
                    android.widget.Toast.makeText(context, "Copy the AI reply first.", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.applyAiPrices(text)
                }
            },
            canUndoPrices = aiUndo.isNotEmpty(),
            onUndoPrices = viewModel::undoAiPrices
        )
        NextGroceryCostBreakdownCard(breakdown)
    }
    val wide = tipidPageColumnsFor(tipidScreenWidth()) > 1
    editing?.let { item ->
        GroceryEditSheet(
            item = item,
            onDismiss = { editing = null },
            onSave = {
                viewModel.updateGroceryQuantity(item.id, it)
                editing = null
            },
            onRemove = {
                viewModel.removeGroceryItem(item.id)
                editing = null
            }
        )
    }
    val photoTarget = photoRecipeId?.let { id -> gallery.first.firstOrNull { it.id == id } }
    if (photoTarget != null) {
        MealPhotosPage(recipe = photoTarget, viewModel = photoModel, onBack = { photoRecipeId = null })
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TipidScreenHeader(
            title = if (showWeek) CalendarLogic.weekRangeLabel(weekStart) else "What to buy next",
            eyebrow = "Next grocery",
            actions = {
                if (showWeek) {
                    if (weekStart != currentWeek) {
                        TipidHeaderPill(text = "This week", onClick = viewModel::resetWeek)
                    }
                    TipidHeaderStepper(
                        onPrevious = { viewModel.shiftWeek(-1) },
                        onNext = { viewModel.shiftWeek(1) }
                    )
                } else if (onDashboard != null) {
                    TipidHeaderPill(text = "Dashboard", onClick = onDashboard)
                }
            },
            below = {
                NextGroceryViewSelector(showWeek = showWeek, onChange = viewModel::setShowWeek)
            }
        )
        NextGroceryMealGallery(
            recipes = gallery.first,
            selected = gallery.second,
            onToggle = viewModel::toggleRecipe,
            onServings = viewModel::changeRecipeServings,
            covers = covers,
            onOpenPhotos = { photoRecipeId = it }
        )
        state.message?.let { NextGroceryNotice(message = it, onDismiss = viewModel::clearMessage) }
        if (!showWeek) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TipidChip(label = "Shopping list", selected = !flowMode && !reviewMode, size = TipidChipSize.Medium, onClick = { flowMode = false; reviewMode = false })
                TipidChip(label = "Ingredient flow", selected = flowMode && !reviewMode, size = TipidChipSize.Medium, onClick = { flowMode = true; reviewMode = false })
                TipidChip(label = if (reviewRows.isEmpty()) "Review list" else "Review list \u00B7 " + reviewRows.size, selected = reviewMode, size = TipidChipSize.Medium, onClick = { reviewMode = true; flowMode = false })
            }
        }
        if (showWeek) {
            NextGroceryWeekPlanner(
                weekStart = weekStart,
                today = today,
                plans = weekPlans,
                dayCosts = dayCosts,
                recipes = gallery.first,
                selected = gallery.second,
                onAssign = viewModel::assignWeekMeal,
                onRemove = viewModel::removeWeekMeal
            )
        } else if (reviewMode) {
            NextGroceryReviewView(
                rows = reviewRows, moved = reviewMoved, lastMove = lastMove, onEdit = { editing = it },
                onToPantry = viewModel::moveToPantry, onToBuy = viewModel::moveToBuy, onMoveBack = viewModel::moveBack,
                onRemove = viewModel::removeReviewItems, onUndo = viewModel::undoReviewMove, onDismissUndo = viewModel::dismissReviewMove
            )
        } else if (flowMode) {
            IngredientFlowView(plans = weekPlans, picked = gallery.second, recipes = gallery.first, pantry = pantryItems, onAddToGrocery = { viewModel.add(it) }, prices = flowPriceRows)
        } else if (wide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1.2f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ToBuySection(toBuy, prices, viewModel)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    tripCard()
                    NextGroceryGroceryList(items = groceryItems, onEdit = { editing = it })
                }
            }
        } else {
            tripCard()
            ToBuySection(toBuy, prices, viewModel)
            NextGroceryGroceryList(items = groceryItems, onEdit = { editing = it })
        }
    }
}

@Composable
private fun ToBuySection(
    items: List<NextGrocerySuggestion>,
    prices: NextGroceryPriceSummary,
    viewModel: NextGroceryViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (items.isNotEmpty()) {
            TipidPrimaryButton(
                text = "Add " + items.size + (if (items.size == 1) " item" else " items") + " to Grocery",
                onClick = viewModel::addAll
            )
            NextGroceryToBuyList(items = items, prices = prices, onAdd = { viewModel.add(it) })
        } else {
            TipidListEmpty(
                title = "Nothing to buy yet",
                message = "Pick meals above, or plan recipe meals in Calendar. Missing ingredients appear here."
            )
        }
    }
}
