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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.julesmeister.tipid.ui.components.TipidSidePanel
import com.julesmeister.tipid.ui.components.TipidFormField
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

/** Slides in from the right: what is planned in this slot, then every recipe to choose from. */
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
    var query by remember { mutableStateOf("") }
    val needle = query.trim().lowercase(Locale.getDefault())
    val shown = if (needle.isEmpty()) recipes else recipes.filter { it.name.lowercase(Locale.getDefault()).contains(needle) }
    val chosen = shown.filter { it.id in selected }
    val others = shown.filter { it.id !in selected }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)).clickable(
                    interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss
                )
            )
            TipidSidePanel(onClose = onDismiss, modifier = Modifier.align(Alignment.CenterEnd)) {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = spacing.screenHorizontal).padding(bottom = spacing.large),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column {
                        TipidEyebrow(text = CalendarLogic.dateLine(date) + " \u00B7 " + weekSlotName(slot))
                        Text(
                            text = if (current != null) "Change meal" else "Choose a meal",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onBackground
                        )
                    }
                    if (current != null) {
                        TipidListGroup(title = "In this slot") {
                            TipidListItem(
                                title = current.title,
                                supporting = current.servings.toString() + (if (current.servings == 1) " serving" else " servings"),
                                leading = { MealThumbnail(recipeId = current.recipeId, seed = current.title.hashCode(), size = 40.dp, description = current.title) },
                                trailing = { TipidListBadge(text = "Planned", tone = TipidListTone.Positive) },
                                showDivider = true
                            )
                            TipidListItem(title = "Remove from this slot", destructive = true, showDivider = false, onClick = onRemove)
                        }
                    }
                    TipidFormField(value = query, onValueChange = { query = it.take(40) }, label = "Search recipes", placeholder = "Meal name")
                    PickerGroup("Your selected meals", chosen, current, onPick)
                    PickerGroup(if (chosen.isEmpty()) "Recipes" else "All recipes", others, current, onPick)
                    if (shown.isEmpty()) {
                        Text(
                            text = if (recipes.isEmpty()) "No recipes yet. Add one from Discover, Meal ideas." else "No recipes match.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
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
