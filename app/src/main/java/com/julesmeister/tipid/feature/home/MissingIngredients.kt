package com.julesmeister.tipid.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import com.julesmeister.tipid.feature.pantry.PantryFormLogic
import com.julesmeister.tipid.feature.pantry.PantryQuantityStepper
import com.julesmeister.tipid.feature.pantry.PantrySoftField

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.GrocerySource
import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.domain.repository.GroceryRepository
import com.julesmeister.tipid.domain.repository.PantryRepository
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidChip
import com.julesmeister.tipid.ui.components.TipidChipSize
import com.julesmeister.tipid.ui.components.TipidFormField
import com.julesmeister.tipid.ui.components.TipidFormSection
import com.julesmeister.tipid.ui.components.TipidFormStepper
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.toneColor
import com.julesmeister.tipid.ui.components.TipidSheetOrPanel
import com.julesmeister.tipid.ui.components.TipidSheetTitle
import com.julesmeister.tipid.ui.components.tipidUseSidePanel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private val MissingHave = Color(0xFF78966D)
private val MissingEdit = Color(0xFFB89B61)

data class MissingIngredientUndo(val pantryId: String, val groceryId: String?, val name: String)

/** Marks a missing recipe ingredient as available by adding it to Pantry, with an optional price. */
@HiltViewModel
class MissingIngredientViewModel @Inject constructor(
    private val pantryRepository: PantryRepository,
    private val groceryRepository: GroceryRepository
) : ViewModel() {
    private val undoState = MutableStateFlow<MissingIngredientUndo?>(null)
    val undo: StateFlow<MissingIngredientUndo?> = undoState.asStateFlow()
    private var lastKey = ""
    private var lastAt = 0L

    fun markAvailable(name: String, quantity: Double, unit: PantryUnit, price: Double?, recipeName: String) {
        if (!quantity.isFinite() || quantity <= 0.0) return
        val now = System.currentTimeMillis()
        if (name == lastKey && now - lastAt < 1500L) return
        lastKey = name
        lastAt = now
        viewModelScope.launch {
            runCatching {
                val pantryId = UUID.randomUUID().toString()
                pantryRepository.save(
                    PantryItem(
                        id = pantryId, name = name, quantity = quantity, unit = unit,
                        category = PantryCategory.OTHER, expiryDate = null, isFrozen = false,
                        createdAtEpochMillis = now, updatedAtEpochMillis = now,
                        purchaseDate = LocalDate.now()
                    )
                )
                var groceryId: String? = null
                if (price != null && price.isFinite() && price >= 0.0) {
                    val id = UUID.randomUUID().toString()
                    groceryRepository.save(
                        GroceryItem(
                            id = id, name = name, quantity = quantity, unit = unit,
                            estimatedPrice = price, actualPrice = price, store = null,
                            isPurchased = true, addToPantry = false, purchasedAtEpochMillis = now,
                            createdAtEpochMillis = now, updatedAtEpochMillis = now,
                            source = GrocerySource.RECIPE, sourceRecipeName = recipeName
                        )
                    )
                    groceryId = id
                }
                undoState.value = MissingIngredientUndo(pantryId, groceryId, name)
            }
        }
    }

    fun undo() {
        val last = undoState.value ?: return
        undoState.value = null
        viewModelScope.launch {
            runCatching {
                pantryRepository.deleteById(last.pantryId)
                last.groceryId?.let { groceryRepository.deleteById(it) }
            }
        }
    }

    fun dismissUndo() {
        undoState.value = null
    }
}

private fun missingAmount(row: PantryRecipeIngredientMatch): Double {
    val gap = row.requiredQuantity - row.availableQuantity
    return if (gap > 0.0) gap else row.requiredQuantity
}

private fun formatMissingQuantity(value: Double): String =
    BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

private fun needLabel(row: PantryRecipeIngredientMatch): String =
    formatMissingQuantity(missingAmount(row)) + " " + row.displayUnit.abbreviation

/** Missing ingredients: swipe right or tap the check to mark available; swipe left or tap to edit. */
@Composable
internal fun MissingIngredientsCard(
    match: PantryRecipeMatch,
    viewModel: MissingIngredientViewModel = hiltViewModel()
) {
    val rows = match.missingIngredients
    val undo by viewModel.undo.collectAsStateWithLifecycle()
    var editingKey by remember(match.recipe.id) { mutableStateOf<String?>(null) }
    if (rows.isEmpty() && undo == null) return
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TipidEyebrow(text = "Missing", modifier = Modifier.weight(1f))
            if (rows.isNotEmpty()) {
                Text(
                    text = "Swipe right if you have it",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
        if (rows.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Column {
                    rows.forEachIndexed { index, row ->
                        key(row.ingredient.productKey) {
                            MissingRow(
                                row = row,
                                onHave = {
                                    viewModel.markAvailable(
                                        row.ingredient.displayName, missingAmount(row),
                                        row.displayUnit, null, match.recipe.name
                                    )
                                },
                                onEdit = { editingKey = row.ingredient.productKey }
                            )
                        }
                        if (index < rows.lastIndex) HorizontalDivider(color = colors.outlineVariant)
                    }
                }
            }
        }
        undo?.let { last ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = colors.secondaryContainer,
                contentColor = colors.onSecondaryContainer
            ) {
                Row(modifier = Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Added " + last.name + " to Pantry",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = viewModel::undo) { Text("Undo") }
                    TextButton(onClick = viewModel::dismissUndo) { Text("\u2715") }
                }
            }
        }
    }
    val editing = rows.firstOrNull { it.ingredient.productKey == editingKey }
    if (editing != null) {
        MissingIngredientSheet(
            row = editing,
            onDismiss = { editingKey = null },
            onSave = { quantity, price ->
                viewModel.markAvailable(
                    editing.ingredient.displayName, quantity, editing.displayUnit, price, match.recipe.name
                )
                editingKey = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MissingRow(row: PantryRecipeIngredientMatch, onHave: () -> Unit, onEdit: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> onHave()
                SwipeToDismissBoxValue.EndToStart -> onEdit()
                SwipeToDismissBoxValue.Settled -> Unit
            }
            false
        }
    )
    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            val toStart = state.dismissDirection == SwipeToDismissBoxValue.EndToStart
            val toEnd = state.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (toStart) MissingEdit else if (toEnd) MissingHave else Color.Transparent)
                    .padding(horizontal = 18.dp),
                contentAlignment = if (toStart) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                Text(
                    text = if (toStart) "Edit amount" else "\u2713 I have it",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .clickable(role = Role.Button, onClick = onEdit)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(MissingEdit))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = row.ingredient.displayName, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Need " + needLabel(row) + " \u00B7 have " + formatMissingQuantity(row.availableQuantity),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            row.estimatedMissingSpend?.let { spend ->
                Text(text = "~" + DiscoverLogic.formatPeso(spend), style = MaterialTheme.typography.labelLarge)
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceContainer)
                    .clickable(role = Role.Button, onClickLabel = "I have it", onClick = onHave),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "\u2713", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            }
        }
    }
}

@Composable
private fun MissingIngredientSheet(
    row: PantryRecipeIngredientMatch,
    onDismiss: () -> Unit,
    onSave: (Double, Double?) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val keyId = row.ingredient.productKey
    val need = missingAmount(row)
    val unitLabel = row.displayUnit.abbreviation
    val step = PantryFormLogic.stepFor(row.displayUnit.name)
    var quantity by remember(keyId) { mutableStateOf(formatMissingQuantity(need)) }
    var price by remember(keyId) { mutableStateOf("") }
    var error by remember(keyId) { mutableStateOf<String?>(null) }
    val amount = quantity.replace(",", ".").toDoubleOrNull()
    val paid = price.replace(",", ".").trim().toDoubleOrNull()
    val required = row.requiredQuantity.coerceAtLeast(0.0001)
    val covered = ((row.availableQuantity + (amount ?: 0.0)) / required).toFloat().coerceIn(0f, 1f)
    val enough = covered >= 0.999f
    val good = TipidListTone.Positive.toneColor()
    val short = TipidListTone.Warning.toneColor()
    val exact = formatMissingQuantity(need)
    val full = formatMissingQuantity(row.requiredQuantity)
    val twice = formatMissingQuantity(need * 2)
    val wide = tipidUseSidePanel()
    TipidSheetOrPanel(asPanel = false, onDismiss = onDismiss, sheetMaxWidth = if (wide) 840.dp else 640.dp) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TipidSheetTitle(eyebrow = "Mark as available", title = row.ingredient.displayName,
                actionLabel = "Cancel", onAction = onDismiss)
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            TipidFormSection(title = "This recipe") {
                Row(modifier = Modifier.fillMaxWidth()) {
                    SheetStat("Needs", needLabel(row), Modifier.weight(1f))
                    SheetStat("You have", formatMissingQuantity(row.availableQuantity) + " " + unitLabel, Modifier.weight(1f))
                    SheetStat("Adding", (amount?.let { formatMissingQuantity(it) } ?: "\u2013") + " " + unitLabel, Modifier.weight(1f))
                }
                LinearProgressIndicator(progress = { covered },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = if (enough) good else short, trackColor = colors.surfaceContainerHigh)
                Text(text = if (enough) "\u2713 Enough for this recipe" else "Still short of what the recipe needs",
                    style = MaterialTheme.typography.labelMedium, color = if (enough) good else colors.onSurfaceVariant)
            }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            TipidEyebrow(text = "How much do you have")
            TipidFormStepper(value = quantity,
                onValueChange = { quantity = PantryFormLogic.sanitizeQuantityInput(it); error = null },
                unitLabel = unitLabel,
                onDecrement = { quantity = PantryFormLogic.adjust(quantity, -step); error = null },
                onIncrement = { quantity = PantryFormLogic.adjust(quantity, step); error = null })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TipidChip(label = "Just enough", selected = quantity == exact, size = TipidChipSize.Medium,
                    onClick = { quantity = exact; error = null })
                TipidChip(label = "Full recipe", selected = quantity == full, size = TipidChipSize.Medium,
                    onClick = { quantity = full; error = null })
                TipidChip(label = "\u00D72", selected = quantity == twice, size = TipidChipSize.Medium,
                    onClick = { quantity = twice; error = null })
            }
            TipidFormField(value = price,
                onValueChange = { input -> price = input.filter { "0123456789.,".contains(it) }.take(9); error = null },
                label = "Price paid, optional", placeholder = "\u20B1 e.g. 45",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done))
            if (paid != null && amount != null && amount > 0.0) {
                Text(text = "\u2248 " + DiscoverLogic.formatPeso(paid / amount) + " per " + unitLabel +
                    " \u00B7 counts toward your spending",
                    style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            }
            error?.let { Text(text = it, style = MaterialTheme.typography.bodySmall, color = colors.error) }
                    }
                }
            } else {
            TipidFormSection(title = "This recipe") {
                Row(modifier = Modifier.fillMaxWidth()) {
                    SheetStat("Needs", needLabel(row), Modifier.weight(1f))
                    SheetStat("You have", formatMissingQuantity(row.availableQuantity) + " " + unitLabel, Modifier.weight(1f))
                    SheetStat("Adding", (amount?.let { formatMissingQuantity(it) } ?: "\u2013") + " " + unitLabel, Modifier.weight(1f))
                }
                LinearProgressIndicator(progress = { covered },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    color = if (enough) good else short, trackColor = colors.surfaceContainerHigh)
                Text(text = if (enough) "\u2713 Enough for this recipe" else "Still short of what the recipe needs",
                    style = MaterialTheme.typography.labelMedium, color = if (enough) good else colors.onSurfaceVariant)
            }
            TipidEyebrow(text = "How much do you have")
            TipidFormStepper(value = quantity,
                onValueChange = { quantity = PantryFormLogic.sanitizeQuantityInput(it); error = null },
                unitLabel = unitLabel,
                onDecrement = { quantity = PantryFormLogic.adjust(quantity, -step); error = null },
                onIncrement = { quantity = PantryFormLogic.adjust(quantity, step); error = null })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TipidChip(label = "Just enough", selected = quantity == exact, size = TipidChipSize.Medium,
                    onClick = { quantity = exact; error = null })
                TipidChip(label = "Full recipe", selected = quantity == full, size = TipidChipSize.Medium,
                    onClick = { quantity = full; error = null })
                TipidChip(label = "\u00D72", selected = quantity == twice, size = TipidChipSize.Medium,
                    onClick = { quantity = twice; error = null })
            }
            TipidFormField(value = price,
                onValueChange = { input -> price = input.filter { "0123456789.,".contains(it) }.take(9); error = null },
                label = "Price paid, optional", placeholder = "\u20B1 e.g. 45",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done))
            if (paid != null && amount != null && amount > 0.0) {
                Text(text = "\u2248 " + DiscoverLogic.formatPeso(paid / amount) + " per " + unitLabel +
                    " \u00B7 counts toward your spending",
                    style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            }
            error?.let { Text(text = it, style = MaterialTheme.typography.bodySmall, color = colors.error) }
            }
        }
        Column(modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp).padding(top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TipidPrimaryButton(text = "Save to Pantry", onClick = {
                val cleanPrice = price.replace(",", ".").trim()
                if (amount == null || !amount.isFinite() || amount <= 0.0) {
                    error = "Enter a quantity greater than zero."
                } else if (cleanPrice.isNotEmpty() && (paid == null || paid < 0.0)) {
                    error = "Enter a valid price or leave it empty."
                } else {
                    onSave(amount, if (cleanPrice.isEmpty()) null else paid)
                }
            })
            Text(text = "Saved to your Pantry, so this recipe stops counting it as missing.",
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SheetStat(label: String, value: String, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.titleMedium)
    }
}
