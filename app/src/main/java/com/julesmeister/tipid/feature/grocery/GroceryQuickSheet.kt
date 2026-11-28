package com.julesmeister.tipid.feature.grocery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.DiscoverLogic
import com.julesmeister.tipid.feature.pantry.PantryFormLogic
import com.julesmeister.tipid.feature.pantry.PantryOptionGroup
import com.julesmeister.tipid.feature.pantry.PantryQuantityStepper
import com.julesmeister.tipid.feature.pantry.PantrySoftField
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.theme.TipidThemeTokens
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroceryQuickSheet(
    onDismiss: () -> Unit,
    viewModel: GroceryViewModel = hiltViewModel()
) {
    val spacing = TipidThemeTokens.spacing
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by rememberSaveable { mutableStateOf("") }
    var quantityText by rememberSaveable { mutableStateOf("1") }
    var unitName by rememberSaveable { mutableStateOf(PantryUnit.PIECE.name) }
    var estimatedPriceText by rememberSaveable { mutableStateOf("") }
    var localError by rememberSaveable { mutableStateOf<String?>(null) }

    val unit = PantryUnit.entries.firstOrNull { it.name == unitName } ?: PantryUnit.PIECE
    val step = PantryFormLogic.stepFor(unit.name)
    val remaining = state.allItems.filter { !it.isPurchased }
    val boughtCount = state.allItems.count { it.isPurchased }

    fun add() {
        val quantity = quantityText.toDoubleOrNull()
        val estimate = estimatedPriceText
            .trim()
            .replace(',', '.')
            .takeIf { it.isNotEmpty() }
            ?.toDoubleOrNull()

        localError = when {
            name.isBlank() -> "Enter an item name."
            quantity == null || quantity <= 0.0 -> "Enter a quantity greater than zero."
            estimatedPriceText.isNotBlank() && estimate == null ->
                "Enter a valid estimated price or leave it empty."
            estimate != null && estimate < 0.0 ->
                "Estimated price cannot be negative."
            else -> null
        }

        if (localError == null && quantity != null) {
            viewModel.addItem(
                name = name.trim(),
                quantity = quantity,
                unit = unit,
                estimatedPrice = estimate
            )
            name = ""
            quantityText = "1"
            estimatedPriceText = ""
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        dragHandle = { GrocerySheetHandle() }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    TipidEyebrow(text = "Grocery")
                    Text(
                        text = "Add to your list",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }

            PantrySoftField(
                value = name,
                onValueChange = {
                    name = it
                    localError = null
                },
                label = "Item",
                placeholder = "e.g. Eggs",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                )
            )

            PantryQuantityStepper(
                value = quantityText,
                onValueChange = {
                    quantityText = PantryFormLogic.sanitizeQuantityInput(it)
                    localError = null
                },
                unitLabel = DiscoverLogic.formatUnit(unit.name),
                onDecrement = {
                    quantityText = PantryFormLogic.adjust(quantityText, -step)
                    localError = null
                },
                onIncrement = {
                    quantityText = PantryFormLogic.adjust(quantityText, step)
                    localError = null
                }
            )

            PantryOptionGroup(
                title = "Unit",
                options = PantryUnit.entries,
                selected = unit,
                label = { DiscoverLogic.formatUnit(it.name) },
                onSelect = {
                    unitName = it.name
                    localError = null
                }
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TipidEyebrow(text = "Budget")

                    Text(
                        text = "Estimated price",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    GroceryPriceField(
                        value = estimatedPriceText,
                        onValueChange = {
                            estimatedPriceText = sanitizePrice(it)
                            localError = null
                        }
                    )

                    Text(
                        text = "Optional. Leave this blank if you do not know the price yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            (localError ?: state.errorMessage)?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            TipidPrimaryButton(
                text = "Add to grocery",
                onClick = ::add,
                enabled = name.isNotBlank()
            )

            if (remaining.isNotEmpty() || boughtCount > 0) {
                GroceryListPreview(
                    remaining = remaining,
                    boughtCount = boughtCount,
                    onBought = { item ->
                        viewModel.markPurchased(
                            item = item,
                            actualPrice = item.estimatedPrice,
                            store = null,
                            addToPantry = true
                        )
                    },
                    onRemove = { item ->
                        viewModel.deleteItem(item.id)
                    },
                    onClearBought = viewModel::clearPurchased
                )
            }
        }
    }
}

@Composable
private fun GroceryPriceField(
    value: String,
    onValueChange: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "\u20B1",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isBlank()) {
                            Text(
                                text = "0.00",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            )
                        }
                        inner()
                    }
                }
            )
        }
    }
}

@Composable
private fun GroceryListPreview(
    remaining: List<GroceryItem>,
    boughtCount: Int,
    onBought: (GroceryItem) -> Unit,
    onRemove: (GroceryItem) -> Unit,
    onClearBought: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TipidEyebrow(
                text = "On your list \u00B7 ${remaining.size}",
                modifier = Modifier.weight(1f)
            )

            if (boughtCount > 0) {
                TextButton(onClick = onClearBought) {
                    Text("Clear bought")
                }
            }
        }

        if (remaining.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Text(
                    text = "Everything on your list is bought.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    remaining.forEachIndexed { index, item ->
                        GroceryCompactRow(
                            item = item,
                            showDivider = index < remaining.lastIndex,
                            onBought = { onBought(item) },
                            onRemove = { onRemove(item) }
                        )
                    }
                }
            }
        }

        Text(
            text = "Tap the circle when bought. The item will also be added to Pantry.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GroceryCompactRow(
    item: GroceryItem,
    showDivider: Boolean,
    onBought: () -> Unit,
    onRemove: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable(
                        role = Role.Checkbox,
                        onClickLabel = "Mark ${item.name} bought",
                        onClick = onBought
                    )
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = formatGroceryQuantity(item.quantity) +
                        " " + DiscoverLogic.formatUnit(item.unit.name) +
                        item.sourceRecipeName?.let { " \u00B7 $it" }.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            item.estimatedPrice?.let { price ->
                Text(
                    text = "~\u20B1" + formatGroceryQuantity(price),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "\u00D7",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Remove ${item.name}",
                        onClick = onRemove
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }

        if (showDivider) {
            androidx.compose.material3.HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}

@Composable
private fun GrocerySheetHandle() {
    Box(
        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outline)
        )
    }
}

private fun sanitizePrice(value: String): String {
    val normalized = value.replace(',', '.')
    val builder = StringBuilder()
    var decimalSeen = false

    normalized.forEach { character ->
        when {
            character.isDigit() -> builder.append(character)
            character == '.' && !decimalSeen -> {
                decimalSeen = true
                builder.append(character)
            }
        }
    }

    return builder.toString()
}

private fun formatGroceryQuantity(value: Double): String =
    if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        BigDecimal.valueOf(value)
            .stripTrailingZeros()
            .toPlainString()
    }
