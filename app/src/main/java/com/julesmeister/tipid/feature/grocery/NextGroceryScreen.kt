package com.julesmeister.tipid.feature.grocery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidListEmpty
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidScreen
import com.julesmeister.tipid.ui.components.tipidPageColumnsFor
import com.julesmeister.tipid.ui.components.tipidScreenWidth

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
    var showWeek by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<GroceryItem?>(null) }
    val toBuy = state.toBuy
    val listedTotal = groceryItems.sumOf { it.estimatedPrice ?: 0.0 }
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
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                TipidEyebrow(text = "Next grocery")
                Text(text = "What to buy next", style = MaterialTheme.typography.titleLarge)
            }
            if (onDashboard != null) {
                TextButton(onClick = onDashboard) { Text("Dashboard") }
            }
        }
        NextGroceryMealGallery(
            recipes = gallery.first,
            selected = gallery.second,
            onToggle = viewModel::toggleRecipe,
            onServings = viewModel::changeRecipeServings
        )
        state.message?.let { NextGroceryNotice(message = it, onDismiss = viewModel::clearMessage) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { showWeek = false }) {
                Text(if (showWeek) "List" else "List \u2713")
            }
            TextButton(onClick = { showWeek = true }) {
                Text(if (showWeek) "Week \u2713" else "Week")
            }
        }
        if (showWeek) {
            NextGroceryWeekView(
                start = java.time.LocalDate.now(),
                plans = weekPlans, recipes = gallery.first, selected = gallery.second,
                onAssign = viewModel::assignWeekMeal,
                onRemove = viewModel::removeWeekMeal
            )
        } else {
        if (wide) {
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
                    NextGroceryEstimateCard(prices, listedTotal, groceryItems.size)
                    NextGroceryGroceryList(items = groceryItems, onEdit = { editing = it })
                }
            }
        } else {
            NextGroceryEstimateCard(prices, listedTotal, groceryItems.size)
            ToBuySection(toBuy, prices, viewModel)
            NextGroceryGroceryList(items = groceryItems, onEdit = { editing = it })
        }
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
