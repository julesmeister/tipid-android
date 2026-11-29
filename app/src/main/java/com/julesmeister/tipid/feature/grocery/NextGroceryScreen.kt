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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidListEmpty
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidScreen
import com.julesmeister.tipid.ui.components.tipidPageColumnsFor
import com.julesmeister.tipid.ui.components.tipidScreenWidth
import java.util.Locale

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
    val buyFirst = state.suggestions.filter { it.priority == NextGroceryPriority.BUY_FIRST }
    val planned = state.suggestions.filter { it.priority == NextGroceryPriority.MEAL_PLAN }
    val covered = state.suggestions.filter { it.priority == NextGroceryPriority.SKIP }
    val toBuy = state.toBuy.size
    val wide = tipidPageColumnsFor(tipidScreenWidth()) > 1
    val add: (NextGrocerySuggestion) -> Unit = { viewModel.add(it) }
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
        Text(
            text = summaryLine(toBuy, covered.size, state.loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val note = state.message
        if (note != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = viewModel::clearMessage) { Text("Dismiss") }
            }
        }
        if (toBuy > 0) {
            TipidPrimaryButton(text = addAllLabel(toBuy), onClick = viewModel::addAll)
        }
        if (!state.loading && state.suggestions.isEmpty()) {
            TipidListEmpty(
                title = "Nothing to buy yet",
                message = "Plan meals from recipes in Calendar and the missing items appear here."
            )
        }
        if (wide && buyFirst.isNotEmpty() && planned.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) { SuggestionGroup("Buy first", buyFirst, add) }
                Column(modifier = Modifier.weight(1f)) { SuggestionGroup("Needed for meals", planned, add) }
            }
        } else {
            SuggestionGroup("Buy first", buyFirst, add)
            SuggestionGroup("Needed for meals", planned, add)
        }
        SuggestionGroup("Skip this trip", covered, null)
    }
}

@Composable
private fun SuggestionGroup(
    title: String,
    items: List<NextGrocerySuggestion>,
    onAdd: ((NextGrocerySuggestion) -> Unit)?
) {
    if (items.isEmpty()) return
    TipidListGroup(title = title, count = items.size) {
        items.forEachIndexed { index, item ->
            TipidListItem(
                title = item.name,
                overline = item.recipeNames.take(3).joinToString(" \u00B7 "),
                supporting = supportingText(item),
                value = amountLabel(item),
                trailing = {
                    if (onAdd != null) {
                        TextButton(onClick = { onAdd(item) }) { Text("Add") }
                    }
                },
                showDivider = index < items.lastIndex
            )
        }
    }
}

private fun summaryLine(toBuy: Int, covered: Int, loading: Boolean): String = when {
    loading -> "Checking your meals and Pantry..."
    toBuy == 0 && covered == 0 -> "No recipe-based meals planned in the next 7 days."
    toBuy == 0 -> "Everything planned this week is already covered."
    else -> toBuy.toString() + (if (toBuy == 1) " item" else " items") +
        " to buy for the next 7 days" + (if (covered > 0) ", " + covered + " covered." else ".")
}

private fun addAllLabel(count: Int): String =
    "Add " + count + (if (count == 1) " item" else " items") + " to Grocery"

private fun supportingText(item: NextGrocerySuggestion): String = when (item.priority) {
    NextGroceryPriority.BUY_FIRST -> "Needed within 3 days"
    NextGroceryPriority.MEAL_PLAN -> "Needed later this week"
    NextGroceryPriority.SKIP -> "Your Pantry or Grocery list already has enough"
}

private fun amountLabel(item: NextGrocerySuggestion): String {
    if (item.priority == NextGroceryPriority.SKIP) return "Covered"
    val qty = item.quantity
    val shown = if (qty % 1.0 == 0.0) {
        qty.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", qty).trimEnd('0').trimEnd('.')
    }
    return shown + " " + item.unit.abbreviation
}
