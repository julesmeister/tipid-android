package com.julesmeister.tipid.feature.planner

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.feature.pantry.PantryOptionGroup
import com.julesmeister.tipid.feature.pantry.PantryQuantityStepper
import com.julesmeister.tipid.feature.pantry.PantrySoftField
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidSecondaryButton

/** Plan or edit a meal. Reuses the soft pantry fields, stepper, and pills. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarMealSheet(
    editor: CalendarMealEditor,
    readinessMeal: CalendarPlannedMeal? = null,
    onTitleChange: (String) -> Unit,
    onSlotChange: (CalendarMealSlot) -> Unit,
    onServingsChange: (Int) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    canCook: Boolean,
    onCook: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        dragHandle = {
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
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    TipidEyebrow(text = CalendarLogic.dateLine(editor.date))
                    Text(
                        text = if (editor.isEditing) "Edit meal" else "Plan a meal",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }

            PantrySoftField(
                value = editor.title,
                onValueChange = onTitleChange,
                label = "Meal",
                placeholder = "e.g. Chicken adobo",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                )
            )

            PantryOptionGroup(
                title = "Slot",
                options = CalendarMealSlot.entries,
                selected = editor.slot,
                label = { it.label },
                onSelect = onSlotChange
            )

            PantryQuantityStepper(
                value = editor.servings.toString(),
                onValueChange = { text ->
                    text.filter { it.isDigit() }.take(2).toIntOrNull()?.let(onServingsChange)
                },
                unitLabel = if (editor.servings == 1) "serving" else "servings",
                onDecrement = { onServingsChange(editor.servings - 1) },
                onIncrement = { onServingsChange(editor.servings + 1) }
            )

            PantrySoftField(
                value = editor.note,
                onValueChange = onNoteChange,
                label = "Note",
                placeholder = "Optional, e.g. double the rice"
            )

            AnimatedVisibility(
                visible = editor.error != null,
                enter = fadeIn(tween(CalendarMotion.STANDARD)) + expandVertically(tween(CalendarMotion.STANDARD)),
                exit = fadeOut(tween(CalendarMotion.QUICK)) + shrinkVertically(tween(CalendarMotion.QUICK))
            ) {
                Text(
                    text = editor.error.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            CalendarPantryReadiness(readinessMeal)

            TipidPrimaryButton(
                text = if (editor.isEditing) "Save changes" else "Add to calendar",
                onClick = onSave
            )

            if (editor.isEditing && canCook) {
                TipidSecondaryButton(
                    text = "Cook meal",
                    onClick = onCook
                )
            }

            if (editor.isEditing) {
                TipidSecondaryButton(
                    text = "Remove meal",
                    onClick = onDelete
                )
            }
        }
    }
}

@Composable
private fun CalendarPantryReadiness(meal: CalendarPlannedMeal?) {
    if (meal?.recipeId == null) return

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Pantry readiness",
            style = MaterialTheme.typography.titleSmall
        )
        val plannedCoverage = meal.pantryCoverageAtPlanning
        val plannedMissing = meal.missingIngredientCountAtPlanning
        if (plannedCoverage != null) {
            Text(
                text = "At planning: $plannedCoverage% coverage" +
                    (plannedMissing?.let { " / $it missing" } ?: ""),
                style = MaterialTheme.typography.bodySmall
            )
        }
        val current = meal.liveReadiness
        Text(
            text = if (current == null) {
                "Now: readiness unavailable"
            } else {
                "Now (${meal.servings} saved servings): ${current.coverage}% / ${current.label}"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (current?.canCookNow == true) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}
