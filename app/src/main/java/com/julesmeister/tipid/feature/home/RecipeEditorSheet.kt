package com.julesmeister.tipid.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.pantry.PantryFormLogic
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidChip
import com.julesmeister.tipid.ui.components.TipidChipSize
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidFormField
import com.julesmeister.tipid.ui.components.TipidFormOptions
import com.julesmeister.tipid.ui.components.TipidFormSection
import com.julesmeister.tipid.ui.components.TipidFormStepper
import com.julesmeister.tipid.ui.components.TipidFormTextArea
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidSheetOrPanel
import com.julesmeister.tipid.ui.components.TipidSheetTitle
import com.julesmeister.tipid.ui.components.tipidUseSidePanel

/** New and edit recipe form on the shared Tipid form kit. Same draft, validation and save. */
@OptIn(ExperimentalLayoutApi::class)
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
    val servings = draft.servings.trim().toIntOrNull() ?: 0
    val ingredientCount = draft.ingredients.count { it.name.isNotBlank() }
    val stepCount = draft.steps.count { it.isNotBlank() }
    fun setIngredient(index: Int, value: RecipeIngredientDraft) {
        draft = draft.copy(ingredients = draft.ingredients.mapIndexed { i, old -> if (i == index) value else old })
    }
    fun setStep(index: Int, value: String) {
        draft = draft.copy(steps = draft.steps.mapIndexed { i, old -> if (i == index) value else old })
    }
    val wide = tipidUseSidePanel()
    TipidSheetOrPanel(asPanel = false, onDismiss = onDismiss, sheetMaxWidth = if (wide) 960.dp else 640.dp) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TipidSheetTitle(eyebrow = "Meal ideas", title = heading, actionLabel = "Cancel", onAction = onDismiss)
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            RecipeHero(draft, ingredientCount, stepCount)
            TipidFormField(value = draft.name, onValueChange = { draft = draft.copy(name = it.take(60)) },
                label = "Recipe name", placeholder = "e.g. Chicken adobo", keyboardOptions = words)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TipidEyebrow(text = "Category")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MealIdeaTypes.forEach { type ->
                        val on = draft.category.trim().equals(type, ignoreCase = true)
                        TipidChip(label = type, selected = on, size = TipidChipSize.Medium,
                            onClick = { draft = draft.copy(category = if (on) "" else type) })
                    }
                }
                TipidFormField(value = draft.category, onValueChange = { draft = draft.copy(category = it.take(40)) },
                    label = "Or type your own", placeholder = "e.g. Merienda", keyboardOptions = words)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TipidEyebrow(text = "Servings")
                TipidFormStepper(
                    value = draft.servings,
                    onValueChange = { draft = draft.copy(servings = it.filter { c -> c.isDigit() }.take(2)) },
                    unitLabel = "servings",
                    onDecrement = { draft = draft.copy(servings = (servings - 1).coerceAtLeast(1).toString()) },
                    onIncrement = {
                        draft = draft.copy(servings = (servings + 1).coerceAtMost(RecipeDraftLogic.MAX_SERVINGS).toString())
                    }
                )
            }
            TipidFormSection(title = "Method", caption = stepCount.toString() + (if (stepCount == 1) " step" else " steps")) {
                Column {
                    draft.steps.forEachIndexed { index, step ->
                        StepRow(index, step, index == draft.steps.lastIndex, draft.steps.size > 1, { setStep(index, it) }) {
                            draft = draft.copy(steps = draft.steps.filterIndexed { i, _ -> i != index })
                        }
                    }
                }
                TipidChip(label = "+ Add step", size = TipidChipSize.Medium, onClick = { draft = draft.copy(steps = draft.steps + "") })
            }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            TipidFormSection(title = "Ingredients", caption = "Use the same names as your Pantry so matching works.") {
                draft.ingredients.forEachIndexed { index, row ->
                    IngredientBlock(index, row, draft.ingredients.size > 1, { setIngredient(index, it) }) {
                        draft = draft.copy(ingredients = draft.ingredients.filterIndexed { i, _ -> i != index })
                    }
                }
                if (draft.ingredients.size < RecipeDraftLogic.MAX_INGREDIENTS) {
                    TipidChip(label = "+ Add ingredient", size = TipidChipSize.Medium, onClick = {
                        draft = draft.copy(ingredients = draft.ingredients + RecipeIngredientDraft("", "", PantryUnit.GRAM))
                    })
                }
            }
            if (errors.isNotEmpty()) EditorErrors(errors)
                    }
                }
            } else {
            RecipeHero(draft, ingredientCount, stepCount)
            TipidFormField(value = draft.name, onValueChange = { draft = draft.copy(name = it.take(60)) },
                label = "Recipe name", placeholder = "e.g. Chicken adobo", keyboardOptions = words)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TipidEyebrow(text = "Category")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MealIdeaTypes.forEach { type ->
                        val on = draft.category.trim().equals(type, ignoreCase = true)
                        TipidChip(label = type, selected = on, size = TipidChipSize.Medium,
                            onClick = { draft = draft.copy(category = if (on) "" else type) })
                    }
                }
                TipidFormField(value = draft.category, onValueChange = { draft = draft.copy(category = it.take(40)) },
                    label = "Or type your own", placeholder = "e.g. Merienda", keyboardOptions = words)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TipidEyebrow(text = "Servings")
                TipidFormStepper(
                    value = draft.servings,
                    onValueChange = { draft = draft.copy(servings = it.filter { c -> c.isDigit() }.take(2)) },
                    unitLabel = "servings",
                    onDecrement = { draft = draft.copy(servings = (servings - 1).coerceAtLeast(1).toString()) },
                    onIncrement = {
                        draft = draft.copy(servings = (servings + 1).coerceAtMost(RecipeDraftLogic.MAX_SERVINGS).toString())
                    }
                )
            }
            TipidFormSection(title = "Ingredients", caption = "Use the same names as your Pantry so matching works.") {
                draft.ingredients.forEachIndexed { index, row ->
                    IngredientBlock(index, row, draft.ingredients.size > 1, { setIngredient(index, it) }) {
                        draft = draft.copy(ingredients = draft.ingredients.filterIndexed { i, _ -> i != index })
                    }
                }
                if (draft.ingredients.size < RecipeDraftLogic.MAX_INGREDIENTS) {
                    TipidChip(label = "+ Add ingredient", size = TipidChipSize.Medium, onClick = {
                        draft = draft.copy(ingredients = draft.ingredients + RecipeIngredientDraft("", "", PantryUnit.GRAM))
                    })
                }
            }
            TipidFormSection(title = "Method", caption = stepCount.toString() + (if (stepCount == 1) " step" else " steps")) {
                Column {
                    draft.steps.forEachIndexed { index, step ->
                        StepRow(index, step, index == draft.steps.lastIndex, draft.steps.size > 1, { setStep(index, it) }) {
                            draft = draft.copy(steps = draft.steps.filterIndexed { i, _ -> i != index })
                        }
                    }
                }
                TipidChip(label = "+ Add step", size = TipidChipSize.Medium, onClick = { draft = draft.copy(steps = draft.steps + "") })
            }
            if (errors.isNotEmpty()) EditorErrors(errors)
            }
        }
        Column(modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp).padding(top = 4.dp, bottom = 20.dp)) {
            TipidPrimaryButton(text = if (saving) "Saving\u2026" else "Save recipe", onClick = { onSave(draft) }, enabled = !saving)
        }
    }
}

@Composable
private fun RecipeHero(draft: RecipeDraft, ingredients: Int, steps: Int) {
    val colors = MaterialTheme.colorScheme
    val meta = listOfNotNull(draft.category.trim().ifBlank { null },
        draft.servings.trim().toIntOrNull()?.let { "Serves " + it }).joinToString(" \u00B7 ")
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = colors.surfaceContainer) {
        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.medium)) {
                TipidArtwork(modifier = Modifier.size(56.dp), seed = RecipeDraftLogic.artworkSeed(draft.name.ifBlank { "recipe" }))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = draft.name.ifBlank { "Untitled recipe" }, style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = meta.ifBlank { "Pick a category and servings" }, style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant)
                Text(text = ingredients.toString() + " ingredients \u00B7 " + steps + " steps",
                    style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun IngredientBlock(
    index: Int,
    row: RecipeIngredientDraft,
    canRemove: Boolean,
    onChange: (RecipeIngredientDraft) -> Unit,
    onRemove: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TipidEyebrow(text = "Ingredient " + (index + 1), modifier = Modifier.weight(1f))
                TipidChip(label = "Optional", selected = row.optional, onClick = { onChange(row.copy(optional = !row.optional)) })
                if (canRemove) TipidChip(label = "Remove", tone = TipidListTone.Critical, onClick = onRemove)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TipidFormField(value = row.name, onValueChange = { onChange(row.copy(name = it.take(40))) },
                    label = "Name", placeholder = "e.g. Tomatoes",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.weight(1f))
                TipidFormField(value = row.quantity,
                    onValueChange = { onChange(row.copy(quantity = PantryFormLogic.sanitizeQuantityInput(it).take(8))) },
                    label = "Qty", placeholder = "0",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.width(96.dp))
            }
            TipidFormOptions(title = "Unit", options = PantryUnit.entries, selected = row.unit,
                label = { DiscoverLogic.formatUnit(it.name) }, onSelect = { onChange(row.copy(unit = it)) })
        }
    }
}

@Composable
private fun StepRow(
    index: Int,
    step: String,
    last: Boolean,
    canRemove: Boolean,
    onChange: (String) -> Unit,
    onRemove: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val filled = step.isNotBlank()
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Column(modifier = Modifier.width(32.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.padding(top = 8.dp).size(28.dp).clip(CircleShape)
                .background(if (filled) colors.onBackground else colors.surface), contentAlignment = Alignment.Center) {
                Text(text = (index + 1).toString(), style = MaterialTheme.typography.labelLarge,
                    color = if (filled) colors.background else colors.onSurface)
            }
            if (!last) Box(modifier = Modifier.width(2.dp).weight(1f).background(colors.outlineVariant))
        }
        Column(modifier = Modifier.weight(1f).padding(start = 10.dp, bottom = if (last) 0.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TipidFormTextArea(value = step, onValueChange = { onChange(it.take(300)) }, label = "Step " + (index + 1),
                placeholder = if (index == 0) "e.g. Marinate the chicken for 30 minutes." else "What happens next?",
                minLines = 2, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
            if (canRemove) TipidChip(label = "Remove step", tone = TipidListTone.Critical, onClick = onRemove)
        }
    }
}

@Composable
private fun EditorErrors(errors: List<String>) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        color = colors.errorContainer, contentColor = colors.onErrorContainer) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = "Fix these to save", style = MaterialTheme.typography.titleSmall)
            errors.forEach { Text(text = "\u2022 " + it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
