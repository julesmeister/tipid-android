package com.julesmeister.tipid.feature.grocery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidEyebrow
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What one meal costs: its full ingredients, and the part still to buy after the Pantry. */
internal data class FlowMealCost(val meal: FlowMeal, val total: Double, val toBuy: Double, val priced: Int, val count: Int)

internal fun flowMealCosts(flow: IngredientFlow, priced: Map<String, FlowPrice>): List<FlowMealCost> =
    flow.meals.map { meal ->
        val links = flow.linksFor(meal.id)
        val known = links.mapNotNull { link -> priced[link.ingredientKey]?.let { link to it } }
        FlowMealCost(
            meal = meal,
            total = known.sumOf { (link, price) -> link.amount * price.perUnit },
            toBuy = known.sumOf { (link, price) -> (link.amount - link.fromPantry).coerceAtLeast(0.0) * price.perUnit },
            priced = known.size,
            count = links.size
        )
    }

/** Week total, cost to buy, Pantry savings, and a per-meal list you can open. */
@Composable
internal fun FlowMealCosts(flow: IngredientFlow, priced: Map<String, FlowPrice>, onOpen: (String) -> Unit) {
    if (flow.meals.isEmpty() || priced.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val costs = remember(flow, priced) { flowMealCosts(flow, priced) }
    val total = costs.sumOf { it.total }
    val toBuy = costs.sumOf { it.toBuy }
    var open by rememberSaveable { mutableStateOf(false) }
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = colors.surfaceContainer) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    TipidEyebrow(text = "Meal costs")
                    Text("All meals \u2248 " + flowPeso(total) + "  \u00B7  to buy \u2248 " + flowPeso(toBuy),
                        style = MaterialTheme.typography.titleSmall)
                    if (total - toBuy >= 0.5) {
                        Text("Your Pantry saves \u2248 " + flowPeso(total - toBuy), style = MaterialTheme.typography.bodySmall,
                            color = colors.primary)
                    }
                }
                TextButton(onClick = { open = !open }) { Text(if (open) "Hide" else "Per meal") }
            }
            AnimatedVisibility(visible = open) {
                Column {
                    costs.forEach { c ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(c.meal.id) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.meal.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                                Text(
                                    (c.meal.date?.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())) ?: "Picked") +
                                        " \u00B7 " + c.priced + " of " + c.count + " ingredients priced",
                                    style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(flowPeso(c.total), style = MaterialTheme.typography.titleSmall)
                                if (c.total - c.toBuy >= 0.5) {
                                    Text("buy " + flowPeso(c.toBuy), style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Text("Prices come from your receipts. AI prices on the Grocery list are not used here.",
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
        }
    }
}
