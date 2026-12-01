package com.julesmeister.tipid.feature.planner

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.tipidUseSidePanel

/** Plan or edit a meal. Stacked on phones; two columns on landscape tablets. */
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
    onViewRecipe: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val wide = tipidUseSidePanel()
    val callbacks = MealSheetCallbacks(
        onTitleChange = onTitleChange,
        onSlotChange = onSlotChange,
        onServingsChange = onServingsChange,
        onNoteChange = onNoteChange,
        onSave = onSave,
        onDelete = onDelete,
        onCook = onCook,
        onViewRecipe = onViewRecipe,
        onDismiss = onDismiss
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = if (wide) 960.dp else BottomSheetDefaults.SheetMaxWidth,
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        dragHandle = { MealSheetGrip() }
    ) {
        Column(modifier = Modifier.fillMaxWidth().imePadding()) {
            Box(modifier = Modifier.padding(horizontal = if (wide) 32.dp else 20.dp).padding(bottom = 12.dp)) {
                MealSheetHeader(editor = editor, c = callbacks)
            }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (wide) 32.dp else 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (wide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        MealSheetLeft(editor = editor, c = callbacks, start = 1)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        MealSheetRight(
                            editor = editor,
                            readinessMeal = readinessMeal,
                            canCook = canCook,
                            c = callbacks,
                            start = 2
                        )
                    }
                }
            } else {
                MealSheetLeft(editor = editor, c = callbacks, start = 1)
                MealSheetRight(
                    editor = editor,
                    readinessMeal = readinessMeal,
                    canCook = canCook,
                    c = callbacks,
                    start = 4
                )
            }
        }
        }
    }
}

@Composable
private fun MealSheetGrip() {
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
