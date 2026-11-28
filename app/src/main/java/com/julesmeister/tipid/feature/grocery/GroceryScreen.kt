package com.julesmeister.tipid.feature.grocery

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.Alignment
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidListBadge
import com.julesmeister.tipid.ui.components.TipidListCheck
import com.julesmeister.tipid.ui.components.TipidListDensity
import com.julesmeister.tipid.ui.components.TipidListEmpty
import com.julesmeister.tipid.ui.components.TipidListFilterBar
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListSkeleton
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidSearchField
import com.julesmeister.tipid.ui.components.TipidSummaryStrip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import java.text.NumberFormat
import java.util.Locale

@Composable
fun GroceryScreen(
    modifier: Modifier = Modifier,
    viewModel: GroceryViewModel = hiltViewModel()
) {
    val uiState by
    viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.seedDevelopmentData()
    }

    GroceryScreenContent(
        uiState = uiState,
        onSearchQueryChanged =
            viewModel::onSearchQueryChanged,
        onFilterSelected =
            viewModel::onFilterSelected,
        onAddClicked =
            viewModel::showAddDialog,
        onDismissAddDialog =
            viewModel::hideAddDialog,
        onAddItem =
            viewModel::addItem,
        onPurchaseClicked =
            viewModel::showPurchaseDialog,
        onDismissPurchaseDialog =
            viewModel::hidePurchaseDialog,
        onMarkPurchased =
            viewModel::markPurchased,
        onMarkRemaining =
            viewModel::markRemaining,
        onDeleteItem =
            viewModel::deleteItem,
        onClearPurchased =
            viewModel::clearPurchased,
        onDismissError =
            viewModel::clearError,
        modifier = modifier
    )
}

@Composable
private fun GroceryScreenContent(
    uiState: GroceryUiState,
    onSearchQueryChanged: (String) -> Unit,
    onFilterSelected: (GroceryFilter) -> Unit,
    onAddClicked: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onAddItem: (
        String,
        Double,
        PantryUnit,
        Double?
    ) -> Unit,
    onPurchaseClicked: (GroceryItem) -> Unit,
    onDismissPurchaseDialog: () -> Unit,
    onMarkPurchased: (
        GroceryItem,
        Double?,
        String?,
        Boolean
    ) -> Unit,
    onMarkRemaining: (GroceryItem) -> Unit,
    onDeleteItem: (String) -> Unit,
    onClearPurchased: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Tipid shared grocery list
    val allCount = uiState.allItems.size
    val purchasedCount = uiState.allItems.count { it.isPurchased }
    val remainingCount = allCount - purchasedCount
    val filterOptions = GroceryFilter.entries.toList()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "grocery-header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        TipidEyebrow(text = "Grocery")
                        Text(
                            text = "Shopping list",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (allCount == 0) {
                                "Plan what to buy and move purchases into Pantry."
                            } else {
                                "$remainingCount still needed \u00B7 $purchasedCount purchased"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onAddClicked) {
                        Text("Add item")
                    }
                }
            }

            if (allCount > 0) {
                item(key = "grocery-summary") {
                    TipidSummaryStrip(
                        metrics = listOf(
                            formatCurrency(uiState.remainingEstimatedTotal) to "still needed",
                            formatCurrency(uiState.actualSpentTotal) to "actual spent",
                            allCount.toString() to if (allCount == 1) "item" else "items"
                        )
                    )
                }

                item(key = "grocery-search") {
                    TipidSearchField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChanged,
                        placeholder = "Search grocery items or stores"
                    )
                }

                item(key = "grocery-filters") {
                    TipidListFilterBar(
                        options = filterOptions.map { groceryFilterLabel(it) },
                        selected = groceryFilterLabel(uiState.selectedFilter),
                        onSelect = { label ->
                            filterOptions.firstOrNull { groceryFilterLabel(it) == label }
                                ?.let { onFilterSelected(it) }
                        },
                        counts = filterOptions.associate { filter ->
                            groceryFilterLabel(filter) to when (filter) {
                                GroceryFilter.ALL -> allCount
                                GroceryFilter.PURCHASED -> purchasedCount
                                else -> remainingCount
                            }
                        }
                    )
                }
            }

            uiState.errorMessage?.let { message ->
                item(key = "grocery-error") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissError) {
                            Text("Dismiss")
                        }
                    }
                }
            }

            when {
                uiState.isLoading -> {
                    item(key = "grocery-loading") {
                        TipidListSkeleton(rows = 4, withLeading = true)
                    }
                }

                uiState.visibleItems.isEmpty() -> {
                    item(key = "grocery-empty") {
                        TipidListEmpty(
                            title = if (allCount == 0) "Your grocery list is empty" else "No matching grocery items",
                            message = if (allCount == 0) {
                                "Add an item or send missing ingredients here from Meal ideas."
                            } else {
                                "Try another search or list filter."
                            },
                            actionLabel = if (allCount == 0) "Add item" else null,
                            onAction = if (allCount == 0) onAddClicked else null
                        )
                    }
                }

                else -> {
                    item(key = "grocery-list") {
                        val showClear = uiState.selectedFilter == GroceryFilter.PURCHASED && purchasedCount > 0
                        TipidListGroup(
                            title = groceryFilterGroupTitle(uiState.selectedFilter),
                            count = uiState.visibleItems.size,
                            actionLabel = if (showClear) "Clear purchased" else null,
                            onAction = if (showClear) onClearPurchased else null,
                            footer = if (uiState.selectedFilter == GroceryFilter.PURCHASED) {
                                null
                            } else {
                                "Tap the circle to record the purchase."
                            }
                        ) {
                            uiState.visibleItems.forEachIndexed { index, groceryItem ->
                                GroceryListRow(
                                    item = groceryItem,
                                    showDivider = index < uiState.visibleItems.lastIndex,
                                    onPurchaseClicked = { onPurchaseClicked(groceryItem) },
                                    onMarkRemaining = { onMarkRemaining(groceryItem) },
                                    onDeleteClicked = { onDeleteItem(groceryItem.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.isAddDialogVisible) {
        AddGroceryItemDialog(
            onDismiss = onDismissAddDialog,
            onAddItem = onAddItem
        )
    }

    uiState.purchaseItem?.let { item ->
        PurchaseGroceryItemDialog(
            item = item,
            onDismiss =
                onDismissPurchaseDialog,
            onConfirm = {
                    actualPrice,
                    store,
                    addToPantry ->

                onMarkPurchased(
                    item,
                    actualPrice,
                    store,
                    addToPantry
                )
            }
        )
    }

    uiState.errorMessage?.let { error ->
        AlertDialog(
            onDismissRequest =
                onDismissError,
            confirmButton = {
                TextButton(
                    onClick =
                        onDismissError
                ) {
                    Text("OK")
                }
            },
            title = {
                Text("Unable to continue")
            },
            text = {
                Text(error)
            }
        )
    }
}

@Composable
private fun GroceryListRow(
    item: GroceryItem,
    showDivider: Boolean,
    onPurchaseClicked: () -> Unit,
    onMarkRemaining: () -> Unit,
    onDeleteClicked: () -> Unit
) {
    val actual = if (item.isPurchased) item.actualPrice else null
    val estimate = item.estimatedPrice
    val price = when {
        actual != null -> formatCurrency(actual)
        estimate != null -> "~" + formatCurrency(estimate)
        else -> null
    }
    val source = item.sourceRecipeName?.takeIf { it.isNotBlank() }?.let { "For $it" }
    val bought = if (item.isPurchased) {
        item.store?.takeIf { it.isNotBlank() }?.let { "Bought at $it" } ?: "Purchased"
    } else {
        null
    }
    val supporting = listOfNotNull(formatQuantity(item), source, bought).joinToString(" \u00B7 ")
    val inPantry = item.isPurchased && item.addToPantry

    TipidListItem(
        title = item.name,
        supporting = supporting,
        value = price,
        valueSupporting = when {
            actual != null -> "actual"
            estimate != null -> "estimated"
            else -> "no price"
        },
        tone = if (item.isPurchased) TipidListTone.Positive else TipidListTone.Neutral,
        leading = {
            TipidListCheck(
                checked = item.isPurchased,
                onCheckedChange = { checked ->
                    if (checked) onPurchaseClicked() else onMarkRemaining()
                }
            )
        },
        trailing = {
            if (inPantry) {
                TipidListBadge(text = "Pantry", tone = TipidListTone.Positive)
            } else {
                TextButton(onClick = onDeleteClicked) {
                    Text(text = "Remove", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        selected = item.isPurchased,
        density = TipidListDensity.Compact,
        showDivider = showDivider
    )
}

private fun groceryFilterLabel(filter: GroceryFilter): String =
    when (filter) {
        GroceryFilter.ALL -> "All"
        GroceryFilter.PURCHASED -> "Purchased"
        else -> "To buy"
    }

private fun groceryFilterGroupTitle(filter: GroceryFilter): String =
    when (filter) {
        GroceryFilter.ALL -> "All items"
        GroceryFilter.PURCHASED -> "Purchased"
        else -> "To buy"
    }

@Composable
private fun AddGroceryItemDialog(
    onDismiss: () -> Unit,
    onAddItem: (
        String,
        Double,
        PantryUnit,
        Double?
    ) -> Unit
) {
    var name by remember {
        mutableStateOf("")
    }

    var quantityText by remember {
        mutableStateOf("")
    }

    var estimatedPriceText by remember {
        mutableStateOf("")
    }

    var selectedUnit by remember {
        mutableStateOf(PantryUnit.PIECE)
    }

    var unitMenuExpanded by remember {
        mutableStateOf(false)
    }

    var localError by remember {
        mutableStateOf<String?>(null)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Add grocery item")
        },
        text = {
            Column(
                verticalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        localError = null
                    },
                    modifier =
                        Modifier.fillMaxWidth(),
                    label = {
                        Text("Item name")
                    },
                    placeholder = {
                        Text("Chicken breast")
                    },
                    singleLine = true
                )

                OutlinedTextField(
                    value = quantityText,
                    onValueChange = {
                        quantityText = it
                        localError = null
                    },
                    modifier =
                        Modifier.fillMaxWidth(),
                    label = {
                        Text("Quantity")
                    },
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType =
                                KeyboardType.Decimal
                        ),
                    singleLine = true
                )

                Column {
                    OutlinedButton(
                        onClick = {
                            unitMenuExpanded =
                                true
                        },
                        modifier =
                            Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text =
                                "Unit: " +
                                        selectedUnit
                                            .displayName
                        )
                    }

                    DropdownMenu(
                        expanded =
                            unitMenuExpanded,
                        onDismissRequest = {
                            unitMenuExpanded =
                                false
                        }
                    ) {
                        PantryUnit.entries
                            .forEach { unit ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            unit.displayName
                                        )
                                    },
                                    onClick = {
                                        selectedUnit =
                                            unit

                                        unitMenuExpanded =
                                            false
                                    }
                                )
                            }
                    }
                }

                OutlinedTextField(
                    value =
                        estimatedPriceText,
                    onValueChange = {
                        estimatedPriceText =
                            it

                        localError = null
                    },
                    modifier =
                        Modifier.fillMaxWidth(),
                    label = {
                        Text(
                            "Estimated price"
                        )
                    },
                    prefix = {
                        Text("₱")
                    },
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType =
                                KeyboardType.Decimal
                        ),
                    singleLine = true
                )

                Text(
                    text =
                        "Estimated price is optional.",
                    style =
                        MaterialTheme.typography
                            .bodySmall,
                    color =
                        MaterialTheme.colorScheme
                            .onSurfaceVariant
                )

                localError?.let { message ->
                    Text(
                        text = message,
                        color =
                            MaterialTheme
                                .colorScheme
                                .error,
                        style =
                            MaterialTheme
                                .typography
                                .bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val quantity =
                        quantityText.toDoubleOrNull()

                    val estimatedPrice =
                        estimatedPriceText
                            .toDoubleOrNull()

                    if (name.isBlank()) {
                        localError =
                            "Item name is required."

                        return@TextButton
                    }

                    if (
                        quantity == null ||
                        quantity <= 0.0
                    ) {
                        localError =
                            "Enter a valid quantity."

                        return@TextButton
                    }

                    if (
                        estimatedPriceText
                            .isNotBlank() &&
                        estimatedPrice == null
                    ) {
                        localError =
                            "Enter a valid " +
                                    "estimated price."

                        return@TextButton
                    }

                    if (
                        estimatedPrice != null &&
                        estimatedPrice < 0.0
                    ) {
                        localError =
                            "Estimated price cannot " +
                                    "be negative."

                        return@TextButton
                    }

                    onAddItem(
                        name.trim(),
                        quantity,
                        selectedUnit,
                        estimatedPrice
                    )
                }
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun PurchaseGroceryItemDialog(
    item: GroceryItem,
    onDismiss: () -> Unit,
    onConfirm: (
        Double?,
        String?,
        Boolean
    ) -> Unit
) {
    var actualPriceText by remember(
        item.id
    ) {
        mutableStateOf(
            item.estimatedPrice
                ?.let { price ->
                    if (price % 1.0 == 0.0) {
                        price.toInt().toString()
                    } else {
                        price.toString()
                    }
                }
                .orEmpty()
        )
    }

    var store by remember(item.id) {
        mutableStateOf("")
    }

    var addToPantry by remember(item.id) {
        mutableStateOf(true)
    }

    var localError by remember(item.id) {
        mutableStateOf<String?>(null)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Complete purchase")
        },
        text = {
            Column(
                verticalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = item.name,
                    style =
                        MaterialTheme.typography
                            .titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = formatQuantity(item),
                    style =
                        MaterialTheme.typography
                            .bodyMedium,
                    color =
                        MaterialTheme.colorScheme
                            .onSurfaceVariant
                )

                item.estimatedPrice?.let {
                        estimatedPrice ->

                    Text(
                        text =
                            "Estimated: ${
                                formatCurrency(
                                    estimatedPrice
                                )
                            }",
                        style =
                            MaterialTheme.typography
                                .bodyMedium
                    )
                }

                OutlinedTextField(
                    value = actualPriceText,
                    onValueChange = {
                        actualPriceText = it
                        localError = null
                    },
                    modifier =
                        Modifier.fillMaxWidth(),
                    label = {
                        Text("Actual price")
                    },
                    prefix = {
                        Text("₱")
                    },
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType =
                                KeyboardType.Decimal
                        ),
                    singleLine = true
                )

                OutlinedTextField(
                    value = store,
                    onValueChange = {
                        store = it
                    },
                    modifier =
                        Modifier.fillMaxWidth(),
                    label = {
                        Text("Store")
                    },
                    placeholder = {
                        Text(
                            "Puregold, SM, Robinsons..."
                        )
                    },
                    singleLine = true
                )

                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = addToPantry,
                        onCheckedChange = {
                            addToPantry = it
                        }
                    )

                    Spacer(
                        modifier =
                            Modifier.width(8.dp)
                    )

                    Text(
                        text =
                            "Add this item to Pantry",
                        modifier =
                            Modifier.padding(
                                top = 12.dp
                            )
                    )
                }

                localError?.let { message ->
                    Text(
                        text = message,
                        color =
                            MaterialTheme
                                .colorScheme
                                .error,
                        style =
                            MaterialTheme
                                .typography
                                .bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val actualPrice =
                        actualPriceText
                            .toDoubleOrNull()

                    if (
                        actualPriceText
                            .isNotBlank() &&
                        actualPrice == null
                    ) {
                        localError =
                            "Enter a valid actual price."

                        return@TextButton
                    }

                    if (
                        actualPrice != null &&
                        actualPrice < 0.0
                    ) {
                        localError =
                            "Actual price cannot " +
                                    "be negative."

                        return@TextButton
                    }

                    onConfirm(
                        actualPrice,
                        store
                            .trim()
                            .ifBlank { null },
                        addToPantry
                    )
                }
            ) {
                Text("Complete")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("Cancel")
            }
        }
    )
}

private fun formatQuantity(
    item: GroceryItem
): String {
    val quantityText =
        if (item.quantity % 1.0 == 0.0) {
            item.quantity
                .toInt()
                .toString()
        } else {
            item.quantity.toString()
        }

    return "$quantityText ${item.unit.abbreviation}"
}

private fun formatCurrency(
    amount: Double
): String {
    return CURRENCY_FORMATTER.format(amount)
}

private val CURRENCY_FORMATTER: NumberFormat =
    NumberFormat.getCurrencyInstance(
        Locale.Builder()
            .setLanguage("en")
            .setRegion("PH")
            .build()
    )