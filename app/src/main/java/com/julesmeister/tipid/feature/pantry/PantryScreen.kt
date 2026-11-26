package com.julesmeister.tipid.feature.pantry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

@Composable
fun PantryScreen(
    modifier: Modifier = Modifier,
    viewModel: PantryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.seedDevelopmentData()
    }

    PantryScreenContent(
        uiState = uiState,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onFilterSelected = viewModel::onFilterSelected,
        onAddClicked = viewModel::showAddDialog,
        onDismissAddDialog = viewModel::hideAddDialog,
        onAddItem = viewModel::addItem,
        onDeleteItem = viewModel::deleteItem,
        onDismissError = viewModel::clearError,
        modifier = modifier
    )
}

@Composable
private fun PantryScreenContent(
    uiState: PantryUiState,
    onSearchQueryChanged: (String) -> Unit,
    onFilterSelected: (PantryFilter) -> Unit,
    onAddClicked: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onAddItem: (
        String,
        Double,
        PantryUnit,
        PantryCategory,
        LocalDate?,
        Boolean
    ) -> Unit,
    onDeleteItem: (String) -> Unit,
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
                    style = MaterialTheme.typography.headlineMedium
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
                text = "Pantry",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 20.dp)
            )

            Text(
                text = "${uiState.allItems.size} ingredients available",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(
                modifier = Modifier.height(20.dp)
            )

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChanged,
                modifier = Modifier.fillMaxWidth(),
                label = {
                    Text("Search ingredients")
                },
                placeholder = {
                    Text("Rice, eggs, chicken...")
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp)
            )

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PantryFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = uiState.selectedFilter == filter,
                        onClick = {
                            onFilterSelected(filter)
                        },
                        label = {
                            Text(filter.displayName)
                        }
                    )
                }
            }

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            when {
                uiState.isLoading -> {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                uiState.visibleItems.isEmpty() -> {
                    EmptyPantryContent(
                        hasSearchOrFilter =
                            uiState.searchQuery.isNotBlank() ||
                                    uiState.selectedFilter != PantryFilter.ALL,
                        onAddClicked = onAddClicked,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = uiState.visibleItems,
                            key = PantryItem::id
                        ) { item ->
                            PantryItemCard(
                                item = item,
                                onDeleteClicked = {
                                    onDeleteItem(item.id)
                                }
                            )
                        }

                        item {
                            Spacer(
                                modifier = Modifier.height(80.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.isAddDialogVisible) {
        AddPantryItemDialog(
            onDismiss = onDismissAddDialog,
            onAddItem = onAddItem
        )
    }

    uiState.errorMessage?.let { error ->
        AlertDialog(
            onDismissRequest = onDismissError,
            confirmButton = {
                TextButton(
                    onClick = onDismissError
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
private fun PantryItemCard(
    item: PantryItem,
    onDeleteClicked: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = formatQuantity(item),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = onDeleteClicked
                ) {
                    Text("Remove")
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = {},
                    label = {
                        Text(item.category.displayName)
                    }
                )

                if (item.isFrozen) {
                    AssistChip(
                        onClick = {},
                        label = {
                            Text("Frozen")
                        }
                    )
                }

                item.expiryDate?.let { expiryDate ->
                    AssistChip(
                        onClick = {},
                        label = {
                            Text(formatExpiry(expiryDate))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyPantryContent(
    hasSearchOrFilter: Boolean,
    onAddClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = 48.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (hasSearchOrFilter) {
                "No matching ingredients"
            } else {
                "Your pantry is empty"
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = if (hasSearchOrFilter) {
                "Try another search or select the All filter."
            } else {
                "Add ingredients to start building affordable meal suggestions."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )

        if (!hasSearchOrFilter) {
            Button(
                onClick = onAddClicked,
                modifier = Modifier.padding(top = 20.dp)
            ) {
                Text("Add ingredient")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPantryItemDialog(
    onDismiss: () -> Unit,
    onAddItem: (
        String,
        Double,
        PantryUnit,
        PantryCategory,
        LocalDate?,
        Boolean
    ) -> Unit
) {
    var name by remember {
        mutableStateOf("")
    }

    var quantityText by remember {
        mutableStateOf("")
    }

    var selectedUnit by remember {
        mutableStateOf(PantryUnit.PIECE)
    }

    var selectedCategory by remember {
        mutableStateOf(PantryCategory.OTHER)
    }

    var expiryDateText by remember {
        mutableStateOf("")
    }

    var isFrozen by remember {
        mutableStateOf(false)
    }

    var unitMenuExpanded by remember {
        mutableStateOf(false)
    }

    var categoryMenuExpanded by remember {
        mutableStateOf(false)
    }

    var localError by remember {
        mutableStateOf<String?>(null)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Add pantry item")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        localError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text("Ingredient name")
                    },
                    singleLine = true
                )

                OutlinedTextField(
                    value = quantityText,
                    onValueChange = {
                        quantityText = it
                        localError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text("Quantity")
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    singleLine = true
                )

                Column {
                    OutlinedButton(
                        onClick = {
                            unitMenuExpanded = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Unit: ${selectedUnit.displayName}"
                        )
                    }

                    DropdownMenu(
                        expanded = unitMenuExpanded,
                        onDismissRequest = {
                            unitMenuExpanded = false
                        }
                    ) {
                        PantryUnit.entries.forEach { unit ->
                            DropdownMenuItem(
                                text = {
                                    Text(unit.displayName)
                                },
                                onClick = {
                                    selectedUnit = unit
                                    unitMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Column {
                    OutlinedButton(
                        onClick = {
                            categoryMenuExpanded = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Category: ${selectedCategory.displayName}"
                        )
                    }

                    DropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = {
                            categoryMenuExpanded = false
                        }
                    ) {
                        PantryCategory.entries.forEach { category ->
                            DropdownMenuItem(
                                text = {
                                    Text(category.displayName)
                                },
                                onClick = {
                                    selectedCategory = category
                                    categoryMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = expiryDateText,
                    onValueChange = {
                        expiryDateText = it
                        localError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text("Expiry date")
                    },
                    placeholder = {
                        Text("YYYY-MM-DD, optional")
                    },
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = isFrozen,
                        onCheckedChange = {
                            isFrozen = it
                        }
                    )

                    Spacer(
                        modifier = Modifier.width(8.dp)
                    )

                    Text(
                        text = "Stored frozen",
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }

                localError?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val quantity = quantityText.toDoubleOrNull()

                    if (name.isBlank()) {
                        localError = "Ingredient name is required."
                        return@TextButton
                    }

                    if (quantity == null || quantity <= 0.0) {
                        localError = "Enter a valid quantity."
                        return@TextButton
                    }

                    val expiryDate = if (expiryDateText.isBlank()) {
                        null
                    } else {
                        try {
                            LocalDate.parse(expiryDateText.trim())
                        } catch (_: DateTimeParseException) {
                            localError =
                                "Use YYYY-MM-DD for the expiry date."
                            return@TextButton
                        }
                    }

                    onAddItem(
                        name.trim(),
                        quantity,
                        selectedUnit,
                        selectedCategory,
                        expiryDate,
                        isFrozen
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

private fun formatQuantity(
    item: PantryItem
): String {
    val quantityText = if (item.quantity % 1.0 == 0.0) {
        item.quantity.toInt().toString()
    } else {
        item.quantity.toString()
    }

    return "$quantityText ${item.unit.abbreviation}"
}

private fun formatExpiry(
    expiryDate: LocalDate
): String {
    val today = LocalDate.now()
    val days = ChronoUnit.DAYS.between(today, expiryDate)

    return when {
        days < 0 -> "Expired"
        days == 0L -> "Expires today"
        days == 1L -> "Expires tomorrow"
        days <= 7L -> "Expires in $days days"
        else -> {
            "Expires ${
                expiryDate.format(
                    DateTimeFormatter.ofPattern("MMM d")
                )
            }"
        }
    }
}