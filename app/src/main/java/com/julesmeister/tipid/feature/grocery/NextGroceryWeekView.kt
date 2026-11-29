package com.julesmeister.tipid.feature.grocery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.MealSlot
import com.julesmeister.tipid.feature.home.PantryRecipe
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun NextGroceryWeekView(
    start: LocalDate, plans: List<MealPlan>,
    recipes: List<PantryRecipe>, selected: Map<String, Int>,
    onAssign: (LocalDate, MealSlot, String) -> Unit,
    onRemove: (String) -> Unit
) {
    var pending by remember { mutableStateOf<Pair<LocalDate, MealSlot>?>(null) }
    val available = recipes.filter { it.id in selected }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Plan your week", style = MaterialTheme.typography.titleLarge)
        Text("Fill as many meal slots as you like.",
            style = MaterialTheme.typography.bodySmall)
        (0L..6L).forEach { offset ->
            val date = start.plusDays(offset)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(date.format(DateTimeFormatter.ofPattern("EEE, MMM d")),
                        style = MaterialTheme.typography.titleMedium)
                    MealSlot.entries.forEach { slot ->
                        val meal = plans.firstOrNull { it.date == date && it.slot == slot }
                        Row(modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(slot.name.lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelMedium)
                                Text(meal?.title ?: "Open slot",
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { pending = date to slot }) {
                                Text(if (meal == null) "Add" else "Change")
                            }
                            if (meal != null) {
                                TextButton(onClick = { onRemove(meal.id) }) { Text("Remove") }
                            }
                        }
                    }
                }
            }
        }
    }
    pending?.let { (date, slot) ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Choose a meal") },
            text = {
                Column {
                    if (available.isEmpty()) Text("Select a meal from the gallery first.")
                    available.forEach { recipe ->
                        TextButton(onClick = {
                            onAssign(date, slot, recipe.id)
                            pending = null
                        }) { Text(recipe.name) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pending = null }) { Text("Close") }
            }
        )
    }
}
