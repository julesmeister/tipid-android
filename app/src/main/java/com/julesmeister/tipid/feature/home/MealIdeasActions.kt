package com.julesmeister.tipid.feature.home

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidListCount
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.ui.components.TipidActionTile
import com.julesmeister.tipid.ui.components.TipidChip
import com.julesmeister.tipid.ui.components.TipidChipSize
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidFormField
import com.julesmeister.tipid.ui.components.TipidFormOptions
import com.julesmeister.tipid.ui.components.TipidFormSection
import com.julesmeister.tipid.ui.components.TipidFormStepper
import com.julesmeister.tipid.ui.components.TipidFormTextArea
import com.julesmeister.tipid.ui.components.TipidListBadge
import com.julesmeister.tipid.ui.components.TipidListCheck
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListThumbnail
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidSecondaryButton
import com.julesmeister.tipid.ui.components.TipidSheetOrPanel
import com.julesmeister.tipid.ui.components.TipidSheetTitle
import com.julesmeister.tipid.ui.components.tipidUseSidePanel
import com.julesmeister.tipid.ui.icons.TipidIcons

private fun mealIdeasClipboard(context: Context): String? {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = manager.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()
}

private fun copyMealIdeasPrompt(context: Context, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    manager?.setPrimaryClip(ClipData.newPlainText("Tipid meal ideas prompt", text))
}

private fun countOf(text: String, fallback: Int): Int = (text.toIntOrNull() ?: fallback).coerceIn(1, 12)

private fun stepCount(text: String, delta: Int, fallback: Int): String =
    (countOf(text, fallback) + delta).coerceIn(1, 12).toString()

/** Ask AI, Paste reply and Archived for the Meal ideas page. */
@Composable
internal fun MealIdeasActions(viewModel: MealIdeasViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val archived by viewModel.archived.collectAsStateWithLifecycle()
    val importing by viewModel.importing.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var askOpen by rememberSaveable { mutableStateOf(false) }
    var archivedOpen by rememberSaveable { mutableStateOf(false) }
    var pasteText by rememberSaveable { mutableStateOf<String?>(null) }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IdeaTile("Ask AI", "Copy a prompt", TipidIcons.Copy, Modifier.weight(1f)) { askOpen = true }
            IdeaTile("Paste reply", "Import AI ideas", TipidIcons.Paste, Modifier.weight(1f)) {
                val clip = mealIdeasClipboard(context).orEmpty()
                pasteText = clip
                if (clip.isNotBlank()) viewModel.readImport(clip) else viewModel.clearImport()
            }
        }
        if (archived.isNotEmpty()) {
            TipidChip(label = "Archived", count = archived.size, size = TipidChipSize.Medium,
                onClick = { archivedOpen = true })
        }
        message?.let { note -> IdeasNote(text = note, onDismiss = viewModel::clearMessage) }
    }
    if (askOpen) {
        AskAiSheet(onDismiss = { askOpen = false }, onCopy = { options ->
            viewModel.preparePrompt(options) { prompt ->
                copyMealIdeasPrompt(context, prompt)
                viewModel.notify("Prompt copied. Paste it into any AI, copy its reply, then tap Paste reply.")
                askOpen = false
            }
        })
    }
    pasteText?.let { text ->
        PasteIdeasSheet(
            initial = text,
            state = importing,
            onRead = { pasteText = it; viewModel.readImport(it) },
            onToggle = viewModel::toggleImport,
            onSave = { viewModel.saveImport(); pasteText = null },
            onDismiss = { viewModel.clearImport(); pasteText = null }
        )
    }
    if (archivedOpen) {
        ArchivedIdeasSheet(archived, viewModel::restore, viewModel::delete) { archivedOpen = false }
    }
}

@Composable
private fun IdeaTile(title: String, sub: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    TipidActionTile(label = title, onClick = onClick, modifier = modifier, supportingText = sub) {
        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(colors.primaryContainer),
            contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, tint = colors.onPrimaryContainer,
                modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun IdeasNote(text: String, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
        color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer) {
        Row(modifier = Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text = text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onDismiss) { Text("Dismiss") }
        }
    }
}

/** Shared sheet frame: title, scrolling body, and a footer pinned above the keyboard. */
/** On landscape tablets the body is two columns when a side block is given. */
@Composable
private fun IdeasSheetFrame(
    eyebrow: String,
    title: String,
    onDismiss: () -> Unit,
    footer: @Composable ColumnScope.() -> Unit,
    side: (@Composable ColumnScope.() -> Unit)? = null,
    sideVisible: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val twoColumns = tipidUseSidePanel() && side != null && sideVisible
    val gutter = if (twoColumns) 28.dp else 20.dp
    TipidSheetOrPanel(asPanel = false, onDismiss = onDismiss, sheetMaxWidth = if (twoColumns) 960.dp else 640.dp) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                .padding(horizontal = gutter).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TipidSheetTitle(eyebrow = eyebrow, title = title, actionLabel = "Cancel", onAction = onDismiss)
            if (twoColumns && side != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) { content() }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) { side() }
                }
            } else {
                content()
                if (side != null) side()
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = gutter)
                .padding(top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = footer
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AskAiSheet(onDismiss: () -> Unit, onCopy: (MealIdeaPromptOptions) -> Unit) {
    var usePantry by rememberSaveable { mutableStateOf(true) }
    var types by remember { mutableStateOf(setOf<String>()) }
    var budget by rememberSaveable { mutableStateOf("Any") }
    var minutes by rememberSaveable { mutableStateOf(0) }
    var count by rememberSaveable { mutableStateOf("5") }
    var servings by rememberSaveable { mutableStateOf("2") }
    var cuisine by rememberSaveable { mutableStateOf("") }
    var diet by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    val sentence = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
    IdeasSheetFrame("Ask AI", "What should I cook?", onDismiss, footer = {
        TipidPrimaryButton(text = "Copy prompt", onClick = {
            onCopy(MealIdeaPromptOptions(usePantry, types, cuisine.trim(), if (budget == "Any") "" else budget,
                minutes.takeIf { it > 0 }, diet.trim(), countOf(count, 5), countOf(servings, 2), note.trim()))
        })
        Text(text = "Paste it into any AI, copy the reply, then tap Paste reply.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }, side = {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                TipidFormStepper(value = count, onValueChange = { count = it.filter { c -> c.isDigit() }.take(2) },
                    unitLabel = "ideas", onDecrement = { count = stepCount(count, -1, 5) },
                    onIncrement = { count = stepCount(count, 1, 5) })
            }
            Box(modifier = Modifier.weight(1f)) {
                TipidFormStepper(value = servings, onValueChange = { servings = it.filter { c -> c.isDigit() }.take(2) },
                    unitLabel = "servings", onDecrement = { servings = stepCount(servings, -1, 2) },
                    onIncrement = { servings = stepCount(servings, 1, 2) })
            }
        }
        TipidFormSection(title = "Preferences", caption = "Optional") {
            TipidFormField(value = cuisine, onValueChange = { cuisine = it.take(40) }, label = "Cuisine",
                placeholder = "e.g. Filipino, Korean", keyboardOptions = sentence)
            TipidFormField(value = diet, onValueChange = { diet = it.take(40) }, label = "Diet",
                placeholder = "e.g. low salt, no pork", keyboardOptions = sentence)
            TipidFormTextArea(value = note, onValueChange = { note = it.take(160) }, label = "Anything else",
                placeholder = "e.g. kid friendly, one pan", minLines = 2, keyboardOptions = sentence)
        }
    }) {
        TipidFormOptions(title = "Ingredients", options = listOf(true, false), selected = usePantry,
            label = { if (it) "Use my Pantry" else "Anything" }, onSelect = { usePantry = it })
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TipidEyebrow(text = "Meal type")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MealIdeaTypes.forEach { t ->
                    TipidChip(label = t, selected = t in types, size = TipidChipSize.Medium,
                        onClick = { types = if (t in types) types - t else types + t })
                }
            }
        }
        TipidFormOptions(title = "Budget", options = listOf("Any") + MealIdeaBudgets, selected = budget,
            label = { it }, onSelect = { budget = it })
        TipidFormOptions(title = "Cooking time", options = listOf(0) + MealIdeaTimes, selected = minutes,
            label = { if (it == 0) "Any" else "\u2264 " + it + " min" }, onSelect = { minutes = it })
    }
}

@Composable
private fun PasteIdeasSheet(
    initial: String,
    state: MealIdeaImportState,
    onRead: (String) -> Unit,
    onToggle: (Int) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var text by remember(initial) { mutableStateOf(initial) }
    val n = state.selected.size
    val ready = state.ideas.isNotEmpty()
    val wide = tipidUseSidePanel()
    val replyMax = if (wide) 16 else if (ready) 3 else 8
    IdeasSheetFrame("Paste from AI", if (ready) "Review meal ideas" else "Paste the AI reply", onDismiss, footer = {
        if (ready) {
            TipidPrimaryButton(
                text = if (state.saving) "Saving\u2026" else if (n == 1) "Save 1 meal idea" else "Save $n meal ideas",
                onClick = onSave, enabled = n > 0 && !state.saving)
        } else {
            TipidPrimaryButton(text = "Read reply", onClick = { onRead(text) }, enabled = text.isNotBlank())
        }
    }, sideVisible = ready, side = {
        if (ready) {
            FoundIdeasList(
                ideas = state.ideas,
                selected = state.selected,
                onToggle = onToggle,
                onSelectAll = { state.ideas.indices.filter { it !in state.selected }.forEach(onToggle) },
                onSelectNone = { state.selected.toList().forEach(onToggle) }
            )
        }
    }) {
        TipidFormTextArea(value = text, onValueChange = { text = it }, label = "AI reply",
            placeholder = "Paste the JSON reply from your AI here",
            minLines = if (ready) 2 else 6, maxLines = replyMax)
        if (text.isNotBlank()) {
            Text(
                text = text.length.toString() + " characters \u00B7 scroll inside the box to see all",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TipidChip(label = "Paste from clipboard", size = TipidChipSize.Medium, onClick = {
                val clip = mealIdeasClipboard(context).orEmpty()
                if (clip.isNotBlank()) { text = clip; onRead(clip) }
            })
            if (ready) TipidChip(label = "Read again", size = TipidChipSize.Medium, onClick = { onRead(text) })
        }
        state.error?.let {
            Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun FoundIdeasList(
    ideas: List<MealIdeaDraft>,
    selected: Set<Int>,
    onToggle: (Int) -> Unit,
    onSelectAll: () -> Unit,
    onSelectNone: () -> Unit
) {
    val all = selected.size == ideas.size
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TipidEyebrow(text = "Found")
            TipidListCount(count = ideas.size)
            Text(
                text = selected.size.toString() + " selected",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TipidChip(label = if (all) "Select none" else "Select all", onClick = if (all) onSelectNone else onSelectAll)
        }
        ideas.forEachIndexed { index, idea ->
            FoundIdeaCard(idea = idea, selected = index in selected, onToggle = { onToggle(index) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoundIdeaCard(idea: MealIdeaDraft, selected: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val ingredients = idea.ingredients.size
    val steps = idea.steps.size
    Surface(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Checkbox, onClick = onToggle),
        shape = MaterialTheme.shapes.large,
        color = if (selected) colors.surface else colors.surfaceContainer,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) colors.onBackground.copy(alpha = 0.5f) else colors.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(modifier = Modifier.size(52.dp).clip(MaterialTheme.shapes.medium)) {
                TipidArtwork(modifier = Modifier.size(52.dp), seed = RecipeDraftLogic.artworkSeed(idea.name))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    TipidEyebrow(text = idea.category)
                    Text(
                        text = idea.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    idea.minutes?.let { TipidListBadge(text = "$it min") }
                    TipidListBadge(text = ingredients.toString() + (if (ingredients == 1) " ingredient" else " ingredients"))
                    TipidListBadge(text = steps.toString() + (if (steps == 1) " step" else " steps"))
                    if (idea.duplicate) TipidListBadge(text = "Already saved", tone = TipidListTone.Warning)
                }
            }
            TipidListCheck(checked = selected, onCheckedChange = { onToggle() })
        }
    }
}


@Composable
private fun ArchivedIdeasSheet(
    archived: List<PantryRecipe>,
    onRestore: (PantryRecipe) -> Unit,
    onDelete: (PantryRecipe) -> Unit,
    onDismiss: () -> Unit
) {
    var confirmId by remember { mutableStateOf<String?>(null) }
    IdeasSheetFrame("Archived", "Archived meal ideas", onDismiss, footer = {
        TipidSecondaryButton(text = "Done", onClick = onDismiss)
    }) {
        if (archived.isEmpty()) {
            Text(text = "Nothing archived.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            TipidListGroup(title = "Meal ideas", count = archived.size) {
                archived.forEachIndexed { index, recipe ->
                    val armed = confirmId == recipe.id
                    TipidListItem(
                        title = recipe.name,
                        supporting = recipe.category,
                        leading = { TipidListThumbnail(seed = recipe.artworkSeed) },
                        trailing = {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TipidChip(label = "Restore", onClick = { onRestore(recipe) })
                                TipidChip(label = if (armed) "Confirm" else "Delete", selected = armed,
                                    tone = TipidListTone.Critical, onClick = {
                                        if (armed) { onDelete(recipe); confirmId = null } else confirmId = recipe.id
                                    })
                            }
                        },
                        showDivider = index < archived.lastIndex
                    )
                }
            }
        }
    }
}
