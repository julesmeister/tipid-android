package com.julesmeister.tipid.feature.grocery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.MealSlot
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.planner.CalendarLogic
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidListBadge
import com.julesmeister.tipid.ui.components.TipidListChevron
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.theme.TipidThemeTokens
import java.time.LocalDate
import java.util.Locale

internal fun weekSlotName(slot: MealSlot): String =
    slot.name.lowercase(Locale.US).replaceFirstChar { it.uppercase() }

/** Bottom sheet for one meal slot: selected meals first, then every recipe. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WeekMealPicker(
    date: LocalDate,
    slot: MealSlot,
    current: MealPlan?,
    recipes: List<PantryRecipe>,
    selected: Map<String, Int>,
    onPick: (PantryRecipe) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val spacing = TipidThemeTokens.spacing
    val chosen = recipes.filter { it.id in selected }
    val others = recipes.filter { it.id !in selected }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = 640.dp,
        containerColor = colors.background,
        tonalElevation = 0.dp,
        dragHandle = { WeekPickerGrip() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.large),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    TipidEyebrow(text = CalendarLogic.dateLine(date) + " \u00B7 " + weekSlotName(slot))
                    Text(
                        text = "Choose a meal",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onBackground
                    )
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
            if (current != null) {
                Text(
                    text = "Planned now: " + current.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            PickerGroup("Your selected meals", chosen, current, onPick)
            PickerGroup("All recipes", others, current, onPick)
            if (recipes.isEmpty()) {
                Text(
                    text = "No recipes yet. Add one from Discover, Meal ideas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
            if (current != null) {
                TipidListGroup {
                    TipidListItem(
                        title = "Remove from this slot",
                        destructive = true,
                        showDivider = false,
                        onClick = onRemove
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerGroup(
    title: String,
    recipes: List<PantryRecipe>,
    current: MealPlan?,
    onPick: (PantryRecipe) -> Unit
) {
    if (recipes.isEmpty()) return
    TipidListGroup(title = title, count = recipes.size) {
        recipes.forEachIndexed { index, recipe ->
            TipidListItem(
                title = recipe.name,
                overline = recipe.category,
                supporting = recipe.ingredients.size.toString() + " ingredients \u00B7 serves " + recipe.servings,
                leading = {
                    Box(modifier = Modifier.fillMaxSize().clip(MaterialTheme.shapes.medium)) {
                        TipidArtwork(modifier = Modifier.fillMaxSize(), seed = recipe.artworkSeed)
                    }
                },
                trailing = {
                    if (current?.recipeId == recipe.id) {
                        TipidListBadge(text = "Planned", tone = TipidListTone.Positive)
                    } else {
                        TipidListChevron()
                    }
                },
                showDivider = index < recipes.lastIndex,
                onClick = { onPick(recipe) }
            )
        }
    }
}

@Composable
private fun WeekPickerGrip() {
    Box(modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outline)
        )
    }
}
