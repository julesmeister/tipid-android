package com.julesmeister.tipid.feature.pantry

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.DiscoverLogic
import com.julesmeister.tipid.feature.home.ExpiryUrgency
import com.julesmeister.tipid.ui.components.TipidEmptyState
import com.julesmeister.tipid.ui.components.TipidFilterChip
import com.julesmeister.tipid.ui.components.TipidFullScreenLoading
import com.julesmeister.tipid.ui.components.TipidListRow
import com.julesmeister.tipid.ui.components.TipidMetadata
import com.julesmeister.tipid.ui.components.TipidPageHeader
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidScreen
import com.julesmeister.tipid.ui.components.TipidSearchField
import com.julesmeister.tipid.ui.components.TipidSecondaryButton
import com.julesmeister.tipid.ui.components.TipidSectionTitle
import com.julesmeister.tipid.ui.components.TipidStatusDot
import com.julesmeister.tipid.ui.icons.TipidIcons
import com.julesmeister.tipid.ui.theme.TipidThemeTokens
import java.time.LocalDate

@Composable
fun PantryScreen(
    viewModel: PantryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    var selectedItem by remember { mutableStateOf<PantryItem?>(null) }

    if (uiState.isLoading) {
        TipidFullScreenLoading(message = "Opening your pantry...")
        return
    }

    val groups = remember(uiState.visibleItems) {
        PantryLogic.groupByCategory(uiState.visibleItems)
    }
    val expiringCount = remember(uiState.allItems, today) {
        PantryLogic.expiringCount(uiState.allItems, today)
    }
    val frozenCount = remember(uiState.allItems) {
        uiState.allItems.count { it.isFrozen }
    }

    TipidScreen {
        item {
            TipidPageHeader(
                eyebrow = "Pantry",
                title = "What you have",
                supportingText = DiscoverLogic.pantrySummary(uiState.allItems.size, expiringCount),
                action = { AddCircleButton(onClick = viewModel::showAddDialog) }
            )
        }

        if (uiState.allItems.isNotEmpty()) {
            item {
                OverviewStrip(
                    total = uiState.allItems.size,
                    expiring = expiringCount,
                    frozen = frozenCount
                )
            }

            item {
                TipidSearchField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::onSearchQueryChanged,
                    placeholder = "Search ingredients or categories",
                    leadingIcon = {
                        Icon(
                            imageVector = TipidIcons.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(TipidThemeTokens.spacing.extraSmall)
                ) {
                    PantryFilter.entries.forEach { filter ->
                        TipidFilterChip(
                            label = PantryLogic.enumLabel(filter.name),
                            selected = uiState.selectedFilter == filter,
                            onClick = { viewModel.onFilterSelected(filter) }
                        )
                    }
                }
            }
        }

        uiState.errorMessage?.let { message ->
            item {
                ErrorNote(message = message, onDismiss = viewModel::clearError)
            }
        }

        when {
            uiState.allItems.isEmpty() -> {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TipidEmptyState(
                            title = "Your pantry is empty",
                            message = "Add what you already have at home and Tipid will help you use it before it expires.",
                            actionLabel = "Add an ingredient",
                            onActionClick = viewModel::showAddDialog
                        )

                        TextButton(onClick = viewModel::seedDevelopmentData) {
                            Text("Load sample pantry")
                        }
                    }
                }
            }

            groups.isEmpty() -> {
                item {
                    Text(
                        text = "No ingredients match this search or filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = TipidThemeTokens.spacing.small)
                    )
                }
            }

            else -> {
                groups.forEach { group ->
                    item(key = "group-" + group.title) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(TipidThemeTokens.spacing.micro)
                        ) {
                            TipidSectionTitle(text = group.title + " \u00B7 " + group.items.size)

                            Column {
                                group.items.forEachIndexed { index, pantryItem ->
                                    PantryRow(
                                        item = pantryItem,
                                        today = today,
                                        showDivider = index < group.items.lastIndex,
                                        onClick = { selectedItem = pantryItem }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.isAddDialogVisible) {
        AddIngredientSheet(
            today = today,
            errorMessage = uiState.errorMessage,
            onDismiss = viewModel::hideAddDialog,
            onSave = { name, quantity, unit, category, expiry, frozen ->
                viewModel.addItem(name, quantity, unit, category, expiry, frozen)
            }
        )
    }

    selectedItem?.let { pantryItem ->
        ItemDetailSheet(
            item = pantryItem,
            today = today,
            onDismiss = { selectedItem = null },
            onRemove = {
                viewModel.deleteItem(pantryItem.id)
                selectedItem = null
            }
        )
    }
}

@Composable
private fun AddCircleButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onBackground)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = TipidIcons.Add,
            contentDescription = "Add ingredient",
            tint = MaterialTheme.colorScheme.background,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun OverviewStrip(
    total: Int,
    expiring: Int,
    frozen: Int
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = TipidThemeTokens.spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OverviewCell(value = total, label = "Ingredients", modifier = Modifier.weight(1f))
            OverviewDivider()
            OverviewCell(value = expiring, label = "This week", modifier = Modifier.weight(1f))
            OverviewDivider()
            OverviewCell(value = frozen, label = "Frozen", modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun OverviewCell(
    value: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun OverviewDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(32.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun ErrorNote(
    message: String,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer
    ) {
        Row(
            modifier = Modifier.padding(start = TipidThemeTokens.spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text("Dismiss")
            }
        }
    }
}

@Composable
private fun PantryRow(
    item: PantryItem,
    today: LocalDate,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    val dotColor = when (DiscoverLogic.urgency(today, item.expiryDate)) {
        ExpiryUrgency.EXPIRED -> MaterialTheme.colorScheme.error
        ExpiryUrgency.URGENT -> MaterialTheme.colorScheme.tertiary
        ExpiryUrgency.SOON -> MaterialTheme.colorScheme.secondary
        ExpiryUrgency.NONE -> MaterialTheme.colorScheme.outline
    }

    TipidListRow(
        title = item.name,
        supportingText =
            DiscoverLogic.formatQuantity(item.quantity) + " " +
                DiscoverLogic.formatUnit(item.unit.name) +
                if (item.isFrozen) " \u00B7 frozen" else "",
        metadata = item.expiryDate?.let { DiscoverLogic.expiryLabel(today, it) },
        leading = { TipidStatusDot(color = dotColor) },
        onClick = onClick,
        showDivider = showDivider
    )
}

@Composable
private fun ChipGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(TipidThemeTokens.spacing.extraSmall)) {
        TipidSectionTitle(text = title)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(TipidThemeTokens.spacing.extraSmall)
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemDetailSheet(
    item: PantryItem,
    today: LocalDate,
    onDismiss: () -> Unit,
    onRemove: () -> Unit
) {
    val spacing = TipidThemeTokens.spacing

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.extraLarge),
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            TipidPageHeader(
                eyebrow = item.category.displayName,
                title = item.name
            )

            Column {
                TipidListRow(
                    title = "Quantity",
                    metadata = DiscoverLogic.formatQuantity(item.quantity) + " " +
                        DiscoverLogic.formatUnit(item.unit.name)
                )
                TipidListRow(
                    title = "Expires",
                    metadata = item.expiryDate?.let {
                        DiscoverLogic.expiryLabel(today, it) + " \u00B7 " + PantryLogic.formatDate(it)
                    } ?: "No expiry"
                )
                TipidListRow(
                    title = "Storage",
                    metadata = if (item.isFrozen) "Frozen" else "Pantry or fridge",
                    showDivider = false
                )
            }

            TipidSecondaryButton(
                text = "Remove from pantry",
                onClick = onRemove
            )
        }
    }
}
