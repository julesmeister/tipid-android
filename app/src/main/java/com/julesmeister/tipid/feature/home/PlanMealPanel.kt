package com.julesmeister.tipid.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.domain.model.MealSlot
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListProgressItem
import com.julesmeister.tipid.ui.components.TipidListSurface
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import java.time.LocalDate

@Composable
internal fun PlanMealPanel(
    match: PantryRecipeMatch,
    action: RecipeMealPlanActionState,
    onPlanMeal: (LocalDate, MealSlot, Int) -> Unit,
    onDismissMessage: () -> Unit
) {
    val today = remember { LocalDate.now() }
    var dateEpochDay by rememberSaveable(match.recipe.id) { mutableStateOf(today.toEpochDay()) }
    var slotName by rememberSaveable(match.recipe.id) { mutableStateOf(MealSlot.DINNER.name) }
    var servings by rememberSaveable(match.recipe.id) {
        mutableStateOf(match.recipe.servings.coerceAtLeast(1))
    }
    val date = LocalDate.ofEpochDay(dateEpochDay)
    val slot = MealSlot.valueOf(slotName)
    val colors = MaterialTheme.colorScheme
    val coverage = match.weightedPantryCoverage
    val tone = when {
        match.canCookNow -> TipidListTone.Positive
        coverage >= 40 -> TipidListTone.Warning
        else -> TipidListTone.Neutral
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PlanMealHeader(match = match)
            PlanDateHero(date = date, today = today, slot = slot, servings = servings)
            PlanDayStrip(
                today = today,
                selected = date,
                onSelect = { dateEpochDay = it.toEpochDay() }
            )
            PlanSlotPicker(selected = slot, onSelect = { slotName = it.name })
            TipidListGroup(surface = TipidListSurface.Filled) {
                TipidListItem(
                    title = "Servings",
                    supporting = "This recipe makes " + match.recipe.servings,
                    trailing = {
                        PlanServingsStepper(value = servings, onChange = { servings = it })
                    },
                    showDivider = false
                )
            }
            TipidListGroup(surface = TipidListSurface.Filled) {
                TipidListProgressItem(
                    title = "Pantry coverage",
                    supporting = if (match.missingIngredientCount == 0) {
                        "Everything is available"
                    } else {
                        match.missingIngredientCount.toString() + " missing at planning"
                    },
                    value = coverage.toString() + "%",
                    progress = coverage / 100f,
                    tone = tone,
                    showDivider = false
                )
            }
            TipidPrimaryButton(
                text = if (action.isSaving) "Planning..." else "Plan meal",
                onClick = { onPlanMeal(date, slot, servings) },
                enabled = !action.isSaving
            )
            if (action.recipeId == match.recipe.id) {
                action.message?.let { message ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = colors.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissMessage) { Text("Dismiss") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanServingsStepper(value: Int, onChange: (Int) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlanStepButton(symbol = "\u2212", enabled = value > 1, onClick = { onChange(value - 1) })
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        PlanStepButton(symbol = "+", enabled = value < 20, onClick = { onChange(value + 1) })
    }
}

@Composable
private fun PlanStepButton(symbol: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.titleLarge,
            color = if (enabled) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.35f)
        )
    }
}
