package com.julesmeister.tipid.feature.grocery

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
    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClicked
            ) {
                Text(
                    text = "+",
                    style =
                        MaterialTheme.typography.headlineMedium
                )
            }
        }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = "Grocery list",
                style =
                    MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(
                    top = 20.dp
                )
            )

            Text(
                text = "${uiState.allItems.size} items",
                style =
                    MaterialTheme.typography.bodyLarge,
                color =
                    MaterialTheme.colorScheme
                        .onSurfaceVariant
            )

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            GrocerySummary(
                estimatedTotal =
                    uiState.remainingEstimatedTotal,
                actualTotal =
                    uiState.actualSpentTotal
            )

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange =
                    onSearchQueryChanged,
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text("Search grocery list")
                },
                placeholder = {
                    Text(
                        "Chicken, rice, Puregold..."
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(8.dp)
            ) {
                GroceryFilter.entries.forEach { filter ->
                    FilterChip(
                        selected =
                            uiState.selectedFilter ==
                                    filter,
                        onClick = {
                            onFilterSelected(filter)
                        },
                        label = {
                            Text(filter.displayName)
                        }
                    )
                }
            }

            if (
                uiState.selectedFilter ==
                GroceryFilter.PURCHASED &&
                uiState.visibleItems.isNotEmpty()
            ) {
                TextButton(
                    onClick = onClearPurchased
                ) {
                    Text("Clear purchased")
                }
            }

            Spacer(
                modifier = Modifier.height(8.dp)
            )

            when {
                uiState.isLoading -> {
                    LinearProgressIndicator(
                        modifier =
                            Modifier.fillMaxWidth()
                    )
                }

                uiState.visibleItems.isEmpty() -> {
                    GroceryEmptyContent(
                        onAddClicked = onAddClicked,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement =
                            Arrangement.spacedBy(
                                12.dp
                            )
                    ) {
                        items(
                            items =
                                uiState.visibleItems,
                            key = {
                                    item: GroceryItem ->
                                item.id
                            }
                        ) { item ->

                            GroceryItemCard(
                                item = item,
                                onPurchaseClicked = {
                                    onPurchaseClicked(
                                        item
                                    )
                                },
                                onMarkRemaining = {
                                    onMarkRemaining(
                                        item
                                    )
                                },
                                onDeleteClicked = {
                                    onDeleteItem(
                                        item.id
                                    )
                                }
                            )
                        }

                        item {
                            Spacer(
                                modifier =
                                    Modifier.height(
                                        80.dp
                                    )
                            )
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
private fun GrocerySummary(
    estimatedTotal: Double,
    actualTotal: Double
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement =
            Arrangement.spacedBy(12.dp)
    ) {
        Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor =
                    MaterialTheme.colorScheme
                        .primaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Still needed",
                    style =
                        MaterialTheme.typography
                            .labelLarge
                )

                Text(
                    text =
                        formatCurrency(
                            estimatedTotal
                        ),
                    style =
                        MaterialTheme.typography
                            .titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor =
                    MaterialTheme.colorScheme
                        .secondaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Actual spent",
                    style =
                        MaterialTheme.typography
                            .labelLarge
                )

                Text(
                    text =
                        formatCurrency(
                            actualTotal
                        ),
                    style =
                        MaterialTheme.typography
                            .titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun GroceryItemCard(
    item: GroceryItem,
    onPurchaseClicked: () -> Unit,
    onMarkRemaining: () -> Unit,
    onDeleteClicked: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor =
                MaterialTheme.colorScheme
                    .surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement =
                Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = item.name,
                        style =
                            MaterialTheme.typography
                                .titleMedium,
                        fontWeight =
                            FontWeight.Bold
                    )

                    Text(
                        text =
                            formatQuantity(item),
                        style =
                            MaterialTheme.typography
                                .bodyLarge,
                        color =
                            MaterialTheme
                                .colorScheme
                                .onSurfaceVariant
                    )
                }

                Text(
                    text = when {
                        item.isPurchased &&
                                item.actualPrice != null -> {
                            formatCurrency(
                                item.actualPrice
                            )
                        }

                        item.estimatedPrice != null -> {
                            "~${
                                formatCurrency(
                                    item.estimatedPrice
                                )
                            }"
                        }

                        else -> {
                            "No price"
                        }
                    },
                    style =
                        MaterialTheme.typography
                            .titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (item.isPurchased) {
                Text(
                    text = buildString {
                        append("Purchased")

                        item.store?.let { store ->
                            append(" at ")
                            append(store)
                        }
                    },
                    style =
                        MaterialTheme.typography
                            .bodyMedium,
                    color =
                        MaterialTheme.colorScheme
                            .primary
                )

                if (item.addToPantry) {
                    Text(
                        text = "Added to pantry",
                        style =
                            MaterialTheme.typography
                                .labelMedium,
                        color =
                            MaterialTheme
                                .colorScheme
                                .secondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.End
            ) {
                TextButton(
                    onClick = onDeleteClicked
                ) {
                    Text("Delete")
                }

                if (item.isPurchased) {
                    TextButton(
                        onClick =
                            onMarkRemaining
                    ) {
                        Text("Move back")
                    }
                } else {
                    Button(
                        onClick =
                            onPurchaseClicked
                    ) {
                        Text("Purchased")
                    }
                }
            }
        }
    }
}

@Composable
private fun GroceryEmptyContent(
    onAddClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(
            vertical = 48.dp
        ),
        verticalArrangement =
            Arrangement.Center
    ) {
        Text(
            text = "No grocery items here",
            style =
                MaterialTheme.typography
                    .headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text =
                "Add ingredients you need " +
                        "for your next meals.",
            style =
                MaterialTheme.typography
                    .bodyLarge,
            color =
                MaterialTheme.colorScheme
                    .onSurfaceVariant,
            modifier = Modifier.padding(
                top = 8.dp
            )
        )

        Button(
            onClick = onAddClicked,
            modifier = Modifier.padding(
                top = 20.dp
            )
        ) {
            Text("Add grocery item")
        }
    }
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