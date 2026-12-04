package com.julesmeister.tipid.feature.grocery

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.julesmeister.tipid.feature.home.DiscoverLogic
import com.julesmeister.tipid.feature.pantry.PantryFormLogic
import com.julesmeister.tipid.feature.pantry.PantryQuantityStepper
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.theme.TipidThemeTokens
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.ui.components.TipidListChevron
import com.julesmeister.tipid.ui.components.TipidListDot
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListTone
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

internal fun nextGroceryPeso(value: Double): String =
    "\u20B1" + String.format(Locale.US, "%,.2f", value)

internal fun nextGroceryQuantity(value: Double): String =
    BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

internal fun nextGroceryAmount(quantity: Double, unit: PantryUnit): String =
    nextGroceryQuantity(quantity) + " " + unit.abbreviation

private fun nextGroceryStep(unit: PantryUnit): Double = when (unit) {
    PantryUnit.GRAM, PantryUnit.MILLILITER -> 50.0
    PantryUnit.KILOGRAM, PantryUnit.LITER -> 0.5
    else -> 1.0
}

private fun estimateSubtitle(prices: NextGroceryPriceSummary, listedCount: Int): String {
    if (prices.totalItems == 0 && listedCount == 0) {
        return "Pick meals above to see what a trip could cost."
    }
    val parts = mutableListOf<String>()
    if (prices.totalItems > 0) {
        parts.add(
            if (prices.pricedItems == 0) {
                "No recorded price matches the items still to buy"
            } else {
                prices.pricedItems.toString() + " of " + prices.totalItems +
                    " items to buy have recorded prices"
            }
        )
    }
    if (listedCount > 0) {
        parts.add(listedCount.toString() + (if (listedCount == 1) " item" else " items") + " already on your list")
    }
    val tail = if (prices.totalItems > 0 && prices.pricedItems == 0) {
        " Prices come from receipts saved with a store name."
    } else {
        ""
    }
    return parts.joinToString(". ") + "." + tail
}

@Composable
internal fun NextGroceryEstimateCard(
    prices: NextGroceryPriceSummary,
    listedTotal: Double,
    listedCount: Int,
    onCopyPrompt: (() -> Unit)? = null,
    onPastePrices: (() -> Unit)? = null,
    canUndoPrices: Boolean = false,
    onUndoPrices: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.inverseSurface,
        contentColor = colors.inverseOnSurface
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "TRIP ESTIMATE",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.4.sp,
                    color = colors.inverseOnSurface.copy(alpha = 0.68f),
                    modifier = Modifier.weight(1f)
                )
                if (onCopyPrompt != null) EstimatePill("\u29C9 Copy prompt", onCopyPrompt)
                if (onPastePrices != null) EstimatePill("\u2398 Paste", onPastePrices)
            }
            Text(
                text = nextGroceryPeso(prices.lowestRecordedTotal + listedTotal),
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = estimateSubtitle(prices, listedCount),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inverseOnSurface.copy(alpha = 0.8f)
            )
            if (canUndoPrices) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "Prices updated from the AI reply", style = MaterialTheme.typography.labelMedium,
                        color = colors.inverseOnSurface.copy(alpha = 0.8f), modifier = Modifier.weight(1f))
                    EstimatePill("Undo", onUndoPrices)
                }
            }
            prices.stores.take(3).forEach { store ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = store.store, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (store.complete) {
                                "Covers every item"
                            } else {
                                store.pricedItems.toString() + " of " + store.totalItems + " items priced"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inverseOnSurface.copy(alpha = 0.7f)
                        )
                    }
                    Text(text = nextGroceryPeso(store.total), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
internal fun NextGroceryToBuyList(
    items: List<NextGrocerySuggestion>,
    prices: NextGroceryPriceSummary,
    onAdd: (NextGrocerySuggestion) -> Unit
) {
    TipidListGroup(title = "To buy", count = items.size) {
        items.forEachIndexed { index, item ->
            val line = prices.itemPrices[NextGroceryPricing.keyOf(item)]
            TipidListItem(
                title = item.name,
                overline = item.recipeNames.take(3).joinToString(" \u00B7 "),
                supporting = if (line != null) {
                    line.store + " \u00B7 " + nextGroceryPeso(line.estimatedCost)
                } else {
                    "No recorded price"
                },
                value = nextGroceryAmount(item.quantity, item.unit),
                leading = {
                    TipidListDot(
                        tone = if (item.priority == NextGroceryPriority.BUY_FIRST) {
                            TipidListTone.Warning
                        } else {
                            TipidListTone.Neutral
                        }
                    )
                },
                trailing = { NextGroceryPill(text = "Add", onClick = { onAdd(item) }) },
                showDivider = index < items.lastIndex
            )
        }
    }
}

@Composable
internal fun NextGroceryGroceryList(items: List<GroceryItem>, onEdit: (GroceryItem) -> Unit) {
    if (items.isEmpty()) return
    TipidListGroup(title = "On your Grocery list", count = items.size) {
        items.forEachIndexed { index, item ->
            val detail = listOfNotNull(
                item.sourceRecipeName,
                item.estimatedPrice?.let { nextGroceryPeso(it) }
            ).joinToString(" \u00B7 ")
            TipidListItem(
                title = item.name,
                supporting = detail.ifBlank { "Tap to edit or remove" },
                value = nextGroceryAmount(item.quantity, item.unit),
                trailing = { TipidListChevron() },
                showDivider = index < items.lastIndex,
                onClick = { onEdit(item) }
            )
        }
    }
}

@Composable
internal fun NextGroceryPill(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
internal fun NextGroceryNotice(message: String, onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 2.dp, bottom = 2.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onDismiss) { Text("Dismiss") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GroceryEditSheet(
    item: GroceryItem,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
    onRemove: () -> Unit
) {
    val spacing = TipidThemeTokens.spacing
    val colors = MaterialTheme.colorScheme
    var text by remember(item.id) { mutableStateOf(nextGroceryQuantity(item.quantity)) }
    var confirmRemove by remember(item.id) { mutableStateOf(false) }
    var error by remember(item.id) { mutableStateOf<String?>(null) }
    val step = PantryFormLogic.stepFor(item.unit.name)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = 640.dp,
        containerColor = colors.background,
        tonalElevation = 0.dp,
        dragHandle = { GroceryEditGrip() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.large),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    TipidEyebrow(text = "Grocery")
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        EditStat(
                            label = "On your list",
                            value = nextGroceryAmount(item.quantity, item.unit),
                            modifier = Modifier.weight(1f)
                        )
                        EditStat(
                            label = "Estimated cost",
                            value = item.estimatedPrice?.let { nextGroceryPeso(it) } ?: "Not priced",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    item.sourceRecipeName?.takeIf { it.isNotBlank() }?.let { meals ->
                        Text(
                            text = "For " + meals,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }
            PantryQuantityStepper(
                value = text,
                onValueChange = {
                    text = PantryFormLogic.sanitizeQuantityInput(it)
                    error = null
                    confirmRemove = false
                },
                unitLabel = DiscoverLogic.formatUnit(item.unit.name),
                onDecrement = {
                    text = PantryFormLogic.adjust(text, -step)
                    error = null
                },
                onIncrement = {
                    text = PantryFormLogic.adjust(text, step)
                    error = null
                }
            )
            error?.let { message ->
                Text(text = message, style = MaterialTheme.typography.bodySmall, color = colors.error)
            }
            TipidPrimaryButton(
                text = "Save changes",
                onClick = {
                    val value = text.replace(",", ".").toDoubleOrNull()
                    if (value == null || !value.isFinite() || value <= 0.0) {
                        error = "Enter a quantity greater than zero."
                    } else {
                        onSave(value)
                    }
                },
                enabled = text.isNotBlank()
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable(
                        role = Role.Button,
                        onClick = { if (confirmRemove) onRemove() else confirmRemove = true }
                    ),
                shape = MaterialTheme.shapes.large,
                color = if (confirmRemove) colors.errorContainer else colors.surface,
                border = BorderStroke(1.dp, if (confirmRemove) colors.error else colors.outlineVariant)
            ) {
                Text(
                    text = if (confirmRemove) "Tap again to remove" else "Remove from Grocery",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (confirmRemove) colors.onErrorContainer else colors.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun EditStat(label: String, value: String, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = value, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun GroceryEditGrip() {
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

@Composable
private fun EstimatePill(label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = colors.inverseOnSurface,
        modifier = Modifier.clip(CircleShape).background(colors.inverseOnSurface.copy(alpha = 0.14f))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 5.dp)
    )
}
