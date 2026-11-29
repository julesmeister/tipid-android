package com.julesmeister.tipid.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.ui.components.TipidEyebrow

private val EditorUnits = listOf(PantryUnit.GRAM, PantryUnit.MILLILITER, PantryUnit.PIECE)

private fun nextUnit(current: PantryUnit): PantryUnit =
    EditorUnits[(EditorUnits.indexOf(current) + 1) % EditorUnits.size]

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecipeEditorSheet(
    heading: String,
    initial: RecipeDraft,
    errors: List<String>,
    saving: Boolean,
    onSave: (RecipeDraft) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf(initial) }
    val words = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
    val decimal = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    val whole = KeyboardOptions(keyboardType = KeyboardType.Number)

    fun setIngredient(index: Int, value: RecipeIngredientDraft) {
        draft = draft.copy(
            ingredients = draft.ingredients.mapIndexed { i, old -> if (i == index) value else old }
        )
    }

    fun setStep(index: Int, value: String) {
        draft = draft.copy(steps = draft.steps.mapIndexed { i, old -> if (i == index) value else old })
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TipidEyebrow(text = heading)
            OutlinedTextField(
                value = draft.name,
                onValueChange = { draft = draft.copy(name = it.take(60)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Recipe name") },
                singleLine = true,
                keyboardOptions = words
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft.category,
                    onValueChange = { draft = draft.copy(category = it.take(40)) },
                    modifier = Modifier.weight(1f),
                    label = { Text("Category") },
                    singleLine = true,
                    keyboardOptions = words
                )
                OutlinedTextField(
                    value = draft.servings,
                    onValueChange = { draft = draft.copy(servings = it.take(2)) },
                    modifier = Modifier.weight(0.6f),
                    label = { Text("Servings") },
                    singleLine = true,
                    keyboardOptions = whole
                )
            }
            TipidEyebrow(text = "Ingredients")
            Text(
                text = "Use the same names as your Pantry so matching works.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            draft.ingredients.forEachIndexed { index, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = row.name,
                        onValueChange = { setIngredient(index, row.copy(name = it.take(40))) },
                        modifier = Modifier.weight(1.5f),
                        label = { Text("Ingredient") },
                        singleLine = true,
                        keyboardOptions = words
                    )
                    OutlinedTextField(
                        value = row.quantity,
                        onValueChange = { setIngredient(index, row.copy(quantity = it.take(8))) },
                        modifier = Modifier.weight(0.9f),
                        label = { Text("Qty") },
                        singleLine = true,
                        keyboardOptions = decimal
                    )
                    TextButton(onClick = { setIngredient(index, row.copy(unit = nextUnit(row.unit))) }) {
                        Text(row.unit.abbreviation.toString())
                    }
                    if (draft.ingredients.size > 1) {
                        TextButton(
                            onClick = {
                                draft = draft.copy(
                                    ingredients = draft.ingredients.filterIndexed { i, _ -> i != index }
                                )
                            }
                        ) { Text("\u2715") }
                    }
                }
            }
            TextButton(
                onClick = {
                    val blank = RecipeIngredientDraft("", "", PantryUnit.GRAM)
                    draft = draft.copy(ingredients = draft.ingredients + blank)
                }
            ) { Text("+ Add ingredient") }
            TipidEyebrow(text = "Method")
            draft.steps.forEachIndexed { index, step ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = step,
                        onValueChange = { setStep(index, it.take(300)) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Step " + (index + 1)) },
                        minLines = 1,
                        maxLines = 4
                    )
                    if (draft.steps.size > 1) {
                        TextButton(
                            onClick = {
                                draft = draft.copy(steps = draft.steps.filterIndexed { i, _ -> i != index })
                            }
                        ) { Text("\u2715") }
                    }
                }
            }
            TextButton(onClick = { draft = draft.copy(steps = draft.steps + "") }) { Text("+ Add step") }
            errors.forEach { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Button(
                onClick = { onSave(draft) },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (saving) "Saving..." else "Save recipe") }
        }
    }
}
