package com.julesmeister.tipid.feature.planner

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.feature.pantry.PantryQuantityStepper
import com.julesmeister.tipid.feature.pantry.PantrySoftField
import com.julesmeister.tipid.ui.components.TipidEyebrow
import androidx.compose.material3.Button
import com.julesmeister.tipid.ui.icons.TipidIcons

/** Callbacks for the meal sheet, so the layout pieces stay small. */
internal class MealSheetCallbacks(
    val onTitleChange: (String) -> Unit,
    val onSlotChange: (CalendarMealSlot) -> Unit,
    val onServingsChange: (Int) -> Unit,
    val onNoteChange: (String) -> Unit,
    val onSave: () -> Unit,
    val onDelete: () -> Unit,
    val onCook: () -> Unit,
    val onViewRecipe: (() -> Unit)?,
    val onDismiss: () -> Unit
)

/** Pinned header: date and title on the left, Remove, Save and close on the right, one row. */
@Composable
internal fun MealSheetHeader(editor: CalendarMealEditor, c: MealSheetCallbacks) {
    val colors = MaterialTheme.colorScheme
    var confirmRemove by remember(editor.isEditing) { mutableStateOf(false) }
    LaunchedEffect(confirmRemove) {
        if (confirmRemove) {
            delay(3_000L)
            confirmRemove = false
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().mealSheetEntrance(0),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            TipidEyebrow(text = CalendarLogic.dateLine(editor.date))
            Text(
                text = if (editor.isEditing) "Edit meal" else "Plan a meal",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (editor.isEditing) {
            MealHeaderPill(
                label = if (confirmRemove) "Confirm" else "Remove",
                container = if (confirmRemove) colors.error else colors.errorContainer,
                content = if (confirmRemove) colors.onError else colors.onErrorContainer,
                onClick = {
                    if (confirmRemove) {
                        confirmRemove = false
                        c.onDelete()
                    } else {
                        confirmRemove = true
                    }
                }
            )
        }
        MealHeaderPill(
            label = if (editor.isEditing) "Save" else "Add",
            container = colors.primary,
            content = colors.onPrimary,
            onClick = c.onSave
        )
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.surfaceContainer)
                .clickable(role = Role.Button, onClickLabel = "Close", onClick = c.onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "\u2715", style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
        }
    }
}

@Composable
private fun MealHeaderPill(label: String, container: Color, content: Color, onClick: () -> Unit) {
    val fill by animateColorAsState(container, tween(180), label = "mealHeaderPill")
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = content,
        modifier = Modifier.clip(CircleShape).background(fill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

/** Meal name, slot tiles and servings. */
@Composable
internal fun MealSheetLeft(editor: CalendarMealEditor, c: MealSheetCallbacks, start: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(modifier = Modifier.mealSheetEntrance(start)) {
            PantrySoftField(
                value = editor.title,
                onValueChange = c.onTitleChange,
                label = "Meal",
                placeholder = "e.g. Chicken adobo",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                )
            )
        }
        Box(modifier = Modifier.mealSheetEntrance(start + 1)) {
            MealSlotGrid(selected = editor.slot, onSelect = c.onSlotChange)
        }
        Column(
            modifier = Modifier.mealSheetEntrance(start + 2),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TipidEyebrow(text = "Servings")
            PantryQuantityStepper(
                value = editor.servings.toString(),
                onValueChange = { text ->
                    text.filter { it.isDigit() }.take(2).toIntOrNull()?.let(c.onServingsChange)
                },
                unitLabel = if (editor.servings == 1) "serving" else "servings",
                onDecrement = { c.onServingsChange(editor.servings - 1) },
                onIncrement = { c.onServingsChange(editor.servings + 1) }
            )
        }
    }
}

/** Note, error, readiness and the action tiles. */
@Composable
internal fun MealSheetRight(
    editor: CalendarMealEditor,
    readinessMeal: CalendarPlannedMeal?,
    canCook: Boolean,
    c: MealSheetCallbacks,
    start: Int
) {
    val view = c.onViewRecipe
    val showView = editor.isEditing && view != null
    val showCook = editor.isEditing && canCook
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(modifier = Modifier.mealSheetEntrance(start)) {
            PantrySoftField(
                value = editor.note,
                onValueChange = c.onNoteChange,
                label = "Note",
                placeholder = "Optional, e.g. double the rice"
            )
        }
        AnimatedVisibility(
            visible = editor.error != null,
            enter = fadeIn(tween(CalendarMotion.STANDARD)) +
                expandVertically(tween(CalendarMotion.STANDARD)),
            exit = fadeOut(tween(CalendarMotion.QUICK)) +
                shrinkVertically(tween(CalendarMotion.QUICK))
        ) {
            Text(
                text = editor.error.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        Box(modifier = Modifier.mealSheetEntrance(start + 1)) {
            MealReadinessCard(readinessMeal)
        }
        if (showView || showCook) {
            Row(
                modifier = Modifier.fillMaxWidth().mealSheetEntrance(start + 2),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showView && view != null) {
                    MealActionTile(
                        title = "View recipe",
                        subtitle = "Full recipe page",
                        icon = TipidIcons.Receipt,
                        modifier = Modifier.weight(1f),
                        onClick = view
                    )
                }
                if (showCook) {
                    MealActionTile(
                        title = "Cook meal",
                        subtitle = "Use your pantry",
                        icon = TipidIcons.Pantry,
                        modifier = Modifier.weight(1f),
                        onClick = c.onCook
                    )
                }
                if (!(showView && showCook)) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}
