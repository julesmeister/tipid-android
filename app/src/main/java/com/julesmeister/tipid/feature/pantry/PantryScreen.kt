package com.julesmeister.tipid.feature.pantry
import com.julesmeister.tipid.ui.components.TipidHeaderSize
import com.julesmeister.tipid.ui.components.TipidScreenHeader

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.data.local.purchase.PantryPurchaseProvenanceRow
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.feature.home.DiscoverLogic
import com.julesmeister.tipid.feature.home.ExpiryUrgency
import com.julesmeister.tipid.feature.purchase.PurchaseHistoryView
import com.julesmeister.tipid.ui.components.TipidEmptyState
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidFullScreenLoading
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidScreen
import com.julesmeister.tipid.ui.components.TipidSearchField
import com.julesmeister.tipid.ui.components.TipidSheetOrPanel
import com.julesmeister.tipid.ui.components.tipidUseSidePanel
import com.julesmeister.tipid.ui.components.TipidSecondaryButton
import com.julesmeister.tipid.ui.components.TipidStatusDot
import com.julesmeister.tipid.ui.icons.TipidIcons
import com.julesmeister.tipid.ui.theme.TipidThemeTokens
import java.time.LocalDate
import kotlinx.coroutines.delay

@Composable
fun PantryScreen(
    viewModel: PantryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val provenanceByPantryId by
        viewModel.purchaseProvenance.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    val sidePanel = tipidUseSidePanel()
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var datePickerId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedView by rememberSaveable {
        mutableStateOf(PantryInlineView.PANTRY)
    }
    var requestedPurchaseId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    BackHandler(
        enabled =
            uiState.isEditMode ||
                selectedView != PantryInlineView.PANTRY
    ) {
        if (uiState.isEditMode) {
            viewModel.exitEditMode()
        } else {
            selectedView = PantryInlineView.PANTRY
        }
    }

    LaunchedEffect(uiState.undoMessage) {
        if (uiState.undoMessage != null) {
            delay(6_000L)
            viewModel.dismissUndo()
        }
    }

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
    val selectedItems = remember(uiState.allItems, uiState.selectedIds) {
        uiState.allItems.filter { it.id in uiState.selectedIds }
    }
    val visibleIds = remember(uiState.visibleItems) {
        uiState.visibleItems.map { it.id }.toSet()
    }

    val spacing = TipidThemeTokens.spacing

    Row(modifier = Modifier.fillMaxSize()) {
    TipidScreen(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(
            horizontal = spacing.screenHorizontal,
            vertical = spacing.small
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "pantry-header") {
            PantryHeader(
                selectedView = selectedView,
                summary =
                    when {
                        uiState.isEditMode -> "Tap items to select"
                        selectedView == PantryInlineView.HISTORY ->
                            "Receipts saved on this device"
                        else ->
                            DiscoverLogic.pantrySummary(
                                uiState.allItems.size,
                                expiringCount
                            )
                    },
                isEditMode = uiState.isEditMode,
                canEdit = uiState.allItems.isNotEmpty(),
                onSelectView = { view ->
                    if (uiState.isEditMode) {
                        viewModel.exitEditMode()
                    }
                    selectedView = view
                },
                onAdd = viewModel::showAddDialog,
                onToggleEdit = viewModel::toggleEditMode
            )
        }

        if (selectedView == PantryInlineView.HISTORY) {
            item(key = "purchase-history-inline") {
                PurchaseHistoryView(
                    requestedPurchaseId = requestedPurchaseId,
                    onRequestedPurchaseConsumed = {
                        requestedPurchaseId = null
                    }
                )
            }
        } else {

        item(key = "pantry-selection-bar") {
            AnimatedVisibility(
                visible = uiState.isEditMode,
                enter = fadeIn(tween(200)) + expandVertically(tween(240)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(200))
            ) {
                val allVisibleSelected =
                    visibleIds.isNotEmpty() && uiState.selectedIds.containsAll(visibleIds)
                val allFrozen = selectedItems.isNotEmpty() && selectedItems.all { it.isFrozen }

                SelectionBar(
                    selectedCount = selectedItems.size,
                    allSelected = allVisibleSelected,
                    allFrozen = allFrozen,
                    onToggleAll = {
                        if (allVisibleSelected) {
                            viewModel.setSelection(uiState.selectedIds - visibleIds)
                        } else {
                            viewModel.setSelection(uiState.selectedIds + visibleIds)
                        }
                    },
                    onEdit = {
                        selectedItems.singleOrNull()?.let(viewModel::startEditing)
                    },
                    onFreeze = { viewModel.setFrozenForSelected(!allFrozen) },
                    onDelete = { confirmDelete = true }
                )
            }
        }

        uiState.undoMessage?.let { message ->
            item(key = "pantry-undo") {
                UndoNote(
                    message = message,
                    onUndo = viewModel::undoDelete,
                    onDismiss = viewModel::dismissUndo
                )
            }
        }

        if (uiState.allItems.isNotEmpty()) {
            item(key = "pantry-search") {
                TipidSearchField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::onSearchQueryChanged,
                    placeholder = "Search ingredients or categories",
                    leadingIcon = {
                        Icon(
                            imageVector = TipidIcons.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }

            item(key = "pantry-filters") {
                FilterRail(
                    selected = uiState.selectedFilter,
                    countFor = { filter ->
                        when (filter) {
                            PantryFilter.ALL -> uiState.allItems.size
                            PantryFilter.EXPIRING -> expiringCount
                            PantryFilter.FROZEN -> frozenCount
                        }
                    },
                    onSelect = viewModel::onFilterSelected
                )
            }
        }

        uiState.errorMessage?.let { message ->
            if (uiState.editingItem == null && !uiState.isAddDialogVisible) {
                item(key = "pantry-error") {
                    ErrorNote(message = message, onDismiss = viewModel::clearError)
                }
            }
        }

        when {
            uiState.allItems.isEmpty() -> {
                item(key = "pantry-empty") {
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
                item(key = "pantry-no-match") {
                    Text(
                        text = "No ingredients match this search or filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }

            else -> {
                  item(key = "pantry-masonry") {
                      PantryMasonry(
                          groups = groups,
                          today = today,
                          isEditMode = uiState.isEditMode,
                          selectedIds = uiState.selectedIds,
                          onOpen = { pantryItem -> detailId = pantryItem.id },
                          onToggle = viewModel::toggleSelection,
                          onLongPress = viewModel::enterEditModeWith,
                          onToggleGroup = viewModel::toggleGroup
                      )
                  }
            }
        }

        }
    }

    val editing = uiState.editingItem
    if (uiState.isAddDialogVisible || editing != null) {
        key(editing?.id ?: "new-ingredient") {
            AddIngredientSheet(
                today = today,
                errorMessage = uiState.errorMessage,
                  asPanel = sidePanel,
                initial = editing,
                onDismiss = {
                    if (editing != null) viewModel.stopEditing() else viewModel.hideAddDialog()
                },
                onSave = { name, quantity, unit, category, purchase, expiry, frozen ->
                    if (editing != null) {
                        viewModel.updateItem(
                            editing.id,
                            name,
                            quantity,
                            unit,
                            category,
                            purchase,
                            expiry,
                            frozen
                        )
                    } else {
                        viewModel.addItem(
                            name,
                            quantity,
                            unit,
                            category,
                            purchase,
                            expiry,
                            frozen
                        )
                    }
                }
            )
        }
    }

    val detailItem = detailId?.let { id -> uiState.allItems.firstOrNull { it.id == id } }
    if (detailItem != null && !(sidePanel && (editing != null || uiState.isAddDialogVisible))) {
          ItemDetailSheet(
              asPanel = sidePanel,
            item = detailItem,
            provenance = provenanceByPantryId[detailItem.id],
            today = today,
            onDismiss = { detailId = null },
            onOpenReceipt = { purchaseId ->
                detailId = null
                requestedPurchaseId = purchaseId
                selectedView = PantryInlineView.HISTORY
            },
            onEdit = {
                detailId = null
                viewModel.startEditing(detailItem)
            },
            onPickPurchaseDate = {
                detailId = null
                datePickerId = detailItem.id
            },
            onRemove = {
                detailId = null
                viewModel.deleteItems(listOf(detailItem.id))
            }
        )
    }

    val datePickerItem = datePickerId?.let { id -> uiState.allItems.firstOrNull { it.id == id } }
    if (datePickerItem != null) {
        val expiry = datePickerItem.expiryDate
          PantryDatePickerSheet(
              asPanel = sidePanel,
            title = "When did you buy it?",
            initial = datePickerItem.purchaseDate,
            today = today,
            latest = if (expiry != null && expiry.isBefore(today)) expiry else today,
            onDismiss = {
                datePickerId = null
                detailId = datePickerItem.id
            },
            onConfirm = { date ->
                viewModel.setPurchaseDate(datePickerItem.id, date)
                datePickerId = null
                detailId = datePickerItem.id
            }
        )
    }


    if (confirmDelete) {
        val count = selectedItems.size
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
            title = {
                Text(
                    text =
                        if (count == 1) "Remove ${selectedItems.first().name}?"
                        else "Remove $count ingredients?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "They will be removed from your pantry. You can undo right after.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    enabled = count > 0,
                    onClick = {
                        confirmDelete = false
                        viewModel.deleteSelected()
                    }
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel")
                }
            }
        )
    }
    }
}

private enum class PantryInlineView {
    PANTRY,
    HISTORY
}

@Composable
private fun PantryHeader(
    selectedView: PantryInlineView,
    summary: String,
    isEditMode: Boolean,
    canEdit: Boolean,
    onSelectView: (PantryInlineView) -> Unit,
    onAdd: () -> Unit,
    onToggleEdit: () -> Unit
) {
    TipidScreenHeader(
        modifier = Modifier.padding(top = 4.dp),
        eyebrow = when {
            isEditMode -> "Editing pantry"
            selectedView == PantryInlineView.HISTORY -> "Purchases"
            else -> "Pantry"
        },
        title = when {
            isEditMode -> "Select items"
            selectedView == PantryInlineView.HISTORY -> "Purchase history"
            else -> "What you have"
        },
        supporting = summary,
        size = TipidHeaderSize.Large,
        actions = {
            if (selectedView == PantryInlineView.PANTRY && canEdit) {
                EditModePill(active = isEditMode, onClick = onToggleEdit)
            }
            AnimatedVisibility(
                visible = !isEditMode,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(120))
            ) {
                PantryMoreButton(
                    selectedView = selectedView,
                    onSelectView = onSelectView,
                    onAdd = onAdd
                )
            }
        }
    )
}
@Composable
private fun PantryMoreButton(
    selectedView: PantryInlineView,
    onSelectView: (PantryInlineView) -> Unit,
    onAdd: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (expanded) colors.onBackground else colors.surfaceContainer,
        animationSpec = tween(180),
        label = "pantryMenuTrigger"
    )
    val ink by animateColorAsState(
        targetValue = if (expanded) colors.background else colors.onSurface,
        animationSpec = tween(180),
        label = "pantryMenuTriggerInk"
    )
    val offsetY = with(LocalDensity.current) { 48.dp.roundToPx() }

    Box {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(container)
                .clickable(
                    role = Role.Button,
                    onClickLabel = "Pantry menu"
                ) {
                    expanded = !expanded
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(ink)
                    )
                }
            }
        }

        if (expanded) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, offsetY),
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true)
            ) {
                val visibility = remember { MutableTransitionState(false) }
                visibility.targetState = true

                AnimatedVisibility(
                    visibleState = visibility,
                    enter = fadeIn(tween(160)) + scaleIn(
                        animationSpec = tween(180),
                        initialScale = 0.92f,
                        transformOrigin = TransformOrigin(1f, 0f)
                    )
                ) {
                    PantryMenuCard(
                        selectedView = selectedView,
                        onSelect = { view ->
                            expanded = false
                            onSelectView(view)
                        },
                        onAdd = {
                            expanded = false
                            onAdd()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PantryMenuCard(
    selectedView: PantryInlineView,
    onSelect: (PantryInlineView) -> Unit,
    onAdd: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.width(272.dp),
        shape = MaterialTheme.shapes.large,
        color = colors.background,
        border = BorderStroke(1.dp, colors.outlineVariant),
        shadowElevation = 12.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TipidEyebrow(
                text = "Pantry",
                modifier = Modifier.padding(start = 10.dp, top = 6.dp, bottom = 4.dp)
            )

            PantryMenuRow(
                icon = TipidIcons.Pantry,
                title = "Pantry",
                supporting = "Inventory and freshness",
                current = selectedView == PantryInlineView.PANTRY,
                emphasized = false,
                onClick = { onSelect(PantryInlineView.PANTRY) }
            )

            PantryMenuRow(
                icon = TipidIcons.Receipt,
                title = "Purchase history",
                supporting = "Receipts and imported items",
                current = selectedView == PantryInlineView.HISTORY,
                emphasized = false,
                onClick = { onSelect(PantryInlineView.HISTORY) }
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                thickness = 1.dp,
                color = colors.outlineVariant
            )

            PantryMenuRow(
                icon = TipidIcons.Add,
                title = "Add ingredient",
                supporting = "Record an item manually",
                current = false,
                emphasized = true,
                onClick = onAdd
            )
        }
    }
}

@Composable
private fun PantryMenuRow(
    icon: ImageVector,
    title: String,
    supporting: String,
    current: Boolean,
    emphasized: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val rowColor = if (current) colors.surfaceContainer else Color.Transparent
    val chipColor = when {
        emphasized -> colors.onBackground
        current -> colors.background
        else -> colors.surfaceContainer
    }
    val chipInk = if (emphasized) colors.background else colors.onSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(rowColor)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(chipColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = chipInk,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface,
                maxLines = 1
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (current) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(colors.primary)
            )
        }
    }
}
@Composable
private fun EditModePill(active: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (active) colors.onBackground else colors.surfaceContainer,
        animationSpec = tween(200),
        label = "pantryEditPillContainer"
    )
    val content by animateColorAsState(
        targetValue = if (active) colors.background else colors.onSurface,
        animationSpec = tween(200),
        label = "pantryEditPillContent"
    )

    Box(
        modifier = Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(container)
            .clickable(
                role = Role.Button,
                onClickLabel = if (active) "Finish editing" else "Edit pantry",
                onClick = onClick
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(targetState = active, animationSpec = tween(160), label = "pantryEditPillLabel") { on ->
            Text(
                text = if (on) "Done" else "Edit",
                style = MaterialTheme.typography.labelLarge,
                color = content
            )
        }
    }
}



@Composable
private fun SelectionBar(selectedCount: Int, allSelected: Boolean, allFrozen: Boolean, onToggleAll: () -> Unit, onEdit: () -> Unit, onFreeze: () -> Unit, onDelete: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = CircleShape, color = colors.inverseSurface, contentColor = colors.inverseOnSurface) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (selectedCount == 0) "Select items" else "$selectedCount selected", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 4.dp))
            BarPill(if (allSelected) "Clear visible" else "Select visible", true, onToggleAll)
            if (selectedCount == 1) BarPill("Edit", true, onEdit)
            if (selectedCount > 0) {
                BarPill(if (allFrozen) "Unfreeze" else "Freeze", true, onFreeze)
                BarPill("Delete", true, onDelete, destructive = true)
            }
        }
    }
}

@Composable
private fun BarPill(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    destructive: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val ink = colors.inverseOnSurface
    val container by animateColorAsState(
        targetValue = when {
            !enabled -> ink.copy(alpha = 0.06f)
            destructive -> colors.error
            else -> ink.copy(alpha = 0.14f)
        },
        animationSpec = tween(180),
        label = "pantryBarPillContainer"
    )
    val content by animateColorAsState(
        targetValue = when {
            !enabled -> ink.copy(alpha = 0.4f)
            destructive -> colors.onError
            else -> ink
        },
        animationSpec = tween(180),
        label = "pantryBarPillContent"
    )

    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = content,
        maxLines = 1,
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun UndoNote(
    message: String,
    onUndo: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onUndo) {
                Text("Undo")
            }
            TextButton(onClick = onDismiss) {
                Text("\u00D7")
            }
        }
    }
}

/**
 * Filters and the overview counts share one rail:
 * All (total), Expiring (this week), Frozen.
 */
@Composable
private fun FilterRail(
    selected: PantryFilter,
    countFor: (PantryFilter) -> Int,
    onSelect: (PantryFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        PantryFilter.entries.forEach { filter ->
            FilterSegment(
                label = when (filter) {
                    PantryFilter.ALL -> "All"
                    PantryFilter.EXPIRING -> "Expiring"
                    PantryFilter.FROZEN -> "Frozen"
                },
                count = countFor(filter),
                selected = filter == selected,
                onClick = { onSelect(filter) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FilterSegment(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
        animationSpec = tween(200),
        label = "pantryFilterContainer"
    )
    val content by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(200),
        label = "pantryFilterContent"
    )

    Row(
        modifier = modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(container)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = content,
            maxLines = 1
        )

        Text(
            text = "  $count",
            style = MaterialTheme.typography.labelMedium,
            color = content.copy(alpha = 0.6f),
            maxLines = 1
        )
    }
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
            modifier = Modifier.padding(start = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )

            TextButton(onClick = onDismiss) {
                Text("Dismiss")
            }
        }
    }
}

/**
 * Stable, quiet category accents. The colors identify sections without
 * competing with expiry status colors used by individual pantry rows.
 */
private fun pantryCategoryColor(
    title: String
): Color =
    when (title.trim().lowercase()) {
        "protein" -> Color(0xFFB87968)
        "vegetable", "vegetables" -> Color(0xFF78966D)
        "fruit", "fruits" -> Color(0xFFD39A5E)
        "grain", "grains" -> Color(0xFFB89B61)
        "dairy" -> Color(0xFF7892AA)
        "condiment", "condiments" -> Color(0xFF9A7AA8)
        "beverage", "beverages" -> Color(0xFF5E9E9A)
        "snack", "snacks" -> Color(0xFFC4866E)
        "other" -> Color(0xFF8B8A83)
        else -> {
            val palette = listOf(
                Color(0xFF78966D),
                Color(0xFFB87968),
                Color(0xFFD39A5E),
                Color(0xFF7892AA),
                Color(0xFF9A7AA8),
                Color(0xFF5E9E9A)
            )
            palette[(title.hashCode() and Int.MAX_VALUE) % palette.size]
        }
    }

/** One hairline card per category; in edit mode the header selects the whole group. */
@Composable
private fun CategoryCard(
    group: PantryGroup,
    today: LocalDate,
    isEditMode: Boolean,
    selectedIds: Set<String>,
    onOpen: (PantryItem) -> Unit,
    onToggle: (String) -> Unit,
    onLongPress: (String) -> Unit,
    onToggleGroup: (List<String>) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val groupIds = group.items.map { it.id }
    val selectedInGroup = groupIds.count { it in selectedIds }
    val allSelected = isEditMode && groupIds.isNotEmpty() && selectedInGroup == groupIds.size

    val borderColor by animateColorAsState(
        targetValue =
            if (isEditMode && selectedInGroup > 0) colors.onBackground.copy(alpha = 0.45f)
            else colors.outlineVariant,
        animationSpec = tween(200),
        label = "pantryCategoryBorder"
    )
    val badgeContainer by animateColorAsState(
        targetValue = if (allSelected) colors.onBackground else colors.surfaceContainerHigh,
        animationSpec = tween(200),
        label = "pantryBadgeContainer"
    )
    val badgeContent by animateColorAsState(
        targetValue = if (allSelected) colors.background else colors.onSurface,
        animationSpec = tween(200),
        label = "pantryBadgeContent"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .padding(bottom = 4.dp)
                .animateContentSize(tween(220))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clip(MaterialTheme.shapes.small)
                    .then(
                        if (isEditMode) {
                            Modifier.clickable(
                                role = Role.Button,
                                onClickLabel = "Select all in ${group.title}"
                            ) { onToggleGroup(groupIds) }
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .drawBehind {
                            if (!isEditMode && group.items.isNotEmpty()) {
                                val x = size.width / 2f
                                drawLine(
                                    color = pantryCategoryColor(group.title).copy(alpha = 0.45f),
                                    start = Offset(x, size.height / 2f),
                                    end = Offset(x, size.height + 12.dp.toPx()),
                                    strokeWidth = 1.5.dp.toPx()
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(pantryCategoryColor(group.title))
                    )
                }

                TipidEyebrow(
                    text = group.title,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .heightIn(min = 26.dp)
                        .widthIn(min = 26.dp)
                        .clip(CircleShape)
                        .background(badgeContainer)
                        .padding(horizontal = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text =
                            if (isEditMode && selectedInGroup > 0) "$selectedInGroup/${groupIds.size}"
                            else groupIds.size.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeContent
                    )
                }
            }

            group.items.forEachIndexed { index, pantryItem ->
                val selected = pantryItem.id in selectedIds
                PantryCompactRow(
                    item = pantryItem,
                    today = today,
                    showDivider = index < group.items.lastIndex,
                    isLastInTree = index == group.items.lastIndex,
                    treeColor = pantryCategoryColor(group.title).copy(alpha = 0.45f),
                    isEditMode = isEditMode,
                    selected = isEditMode && selected,
                    onClick = {
                        if (isEditMode) onToggle(pantryItem.id) else onOpen(pantryItem)
                    },
                    onLongClick = {
                        if (isEditMode) onToggle(pantryItem.id) else onLongPress(pantryItem.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun urgencyColor(today: LocalDate, item: PantryItem): Color =
    when (DiscoverLogic.urgency(today, item.expiryDate)) {
        ExpiryUrgency.EXPIRED -> MaterialTheme.colorScheme.error
        ExpiryUrgency.URGENT -> MaterialTheme.colorScheme.tertiary
        ExpiryUrgency.SOON -> MaterialTheme.colorScheme.secondary
        ExpiryUrgency.NONE -> MaterialTheme.colorScheme.outline
    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PantryCompactRow(
    item: PantryItem,
    today: LocalDate,
    showDivider: Boolean,
    isEditMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isLastInTree: Boolean = true,
    treeColor: Color = Color.Unspecified
) {
    val colors = MaterialTheme.colorScheme
    val urgency = DiscoverLogic.urgency(today, item.expiryDate)
    val metaColor = when (urgency) {
        ExpiryUrgency.EXPIRED -> colors.error
        ExpiryUrgency.URGENT -> colors.tertiary
        else -> colors.onSurfaceVariant
    }
    val frozen = if (item.isFrozen) " \u00B7 frozen" else ""
    val dotColor = urgencyColor(today, item)

    val rowBackground by animateColorAsState(
        targetValue = if (selected) colors.onBackground.copy(alpha = 0.07f) else Color.Transparent,
        animationSpec = tween(140),
        label = "pantryRowBackground"
    )

    Column(
        modifier = Modifier.fillMaxWidth().drawBehind {
            if (!isEditMode && treeColor != Color.Unspecified) {
                val x = 15.dp.toPx()
                val rowBottom = size.height - (if (showDivider) 1.dp.toPx() else 0f)
                val end = if (isLastInTree) rowBottom / 2f else size.height
                drawLine(treeColor, Offset(x, 0f), Offset(x, end), 1.5.dp.toPx())
            }
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clip(MaterialTheme.shapes.small)
                .background(rowBackground)
                .combinedClickable(
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Crossfade(
                targetState = isEditMode,
                animationSpec = tween(140),
                label = "pantryRowLeading"
            ) { editing ->
                if (editing) {
                    SelectionCircle(selected = selected)
                } else {
                    Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                        TipidStatusDot(color = dotColor)
                    }
                }
            }

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Text(
                    text = DiscoverLogic.formatQuantity(item.quantity) + " " +
                        DiscoverLogic.formatUnit(item.unit.name) + frozen,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1
                )
            }

            item.expiryDate?.let { date ->
                Text(
                    text = DiscoverLogic.expiryLabel(today, date),
                    style = MaterialTheme.typography.labelMedium,
                    color = metaColor
                )
            }

            AnimatedVisibility(
                visible = !isEditMode,
                enter = fadeIn(tween(120)),
                exit = fadeOut(tween(120))
            ) {
                Icon(
                    imageVector = TipidIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.outline,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 30.dp),
                thickness = 1.dp,
                color = colors.outlineVariant
            )
        }
    }
}

@Composable
private fun SelectionCircle(selected: Boolean) {
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        targetValue = if (selected) colors.onBackground else Color.Transparent,
        animationSpec = tween(160),
        label = "pantrySelectFill"
    )
    val ring by animateColorAsState(
        targetValue = if (selected) colors.onBackground else colors.outline,
        animationSpec = tween(160),
        label = "pantrySelectRing"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.4f,
        animationSpec = tween(180),
        label = "pantrySelectCheck"
    )

    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(fill)
            .border(1.5.dp, ring, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Text(
                text = "\u2713",
                style = MaterialTheme.typography.labelMedium,
                color = colors.background,
                modifier = Modifier.graphicsLayer {
                    scaleX = checkScale
                    scaleY = checkScale
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemDetailSheet(
    item: PantryItem,
    provenance: PantryPurchaseProvenanceRow?,
    today: LocalDate,
    onDismiss: () -> Unit,
    onOpenReceipt: (String) -> Unit,
    onEdit: () -> Unit,
    onPickPurchaseDate: () -> Unit,
    onRemove: () -> Unit,
      asPanel: Boolean = false
) {
      TipidSheetOrPanel(asPanel = asPanel, onDismiss = onDismiss, skipPartiallyExpanded = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TipidStatusDot(color = urgencyColor(today, item))

                Column {
                    TipidEyebrow(text = item.category.displayName)

                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailTile(
                    label = "Quantity",
                    value = DiscoverLogic.formatQuantity(item.quantity) + " " +
                        DiscoverLogic.formatUnit(item.unit.name),
                    supporting = null,
                    modifier = Modifier.weight(1f)
                )

                DetailTile(
                    label = "Storage",
                    value = if (item.isFrozen) "Frozen" else "Pantry or fridge",
                    supporting = null,
                    modifier = Modifier.weight(1f)
                )
            }

            FreshnessCard(
                item = item,
                today = today,
                onAddPurchaseDate = onPickPurchaseDate
            )

            PurchaseSourceCard(
                item = item,
                provenance = provenance,
                onOpenReceipt = onOpenReceipt
            )

            TipidPrimaryButton(
                text = "Edit ingredient",
                onClick = onEdit
            )

            TipidSecondaryButton(
                text = "Remove from pantry",
                onClick = onRemove
            )
        }
    }
}

@Composable
private fun PurchaseSourceCard(
    item: PantryItem,
    provenance: PantryPurchaseProvenanceRow?,
    onOpenReceipt: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer,
        border = BorderStroke(
            1.dp,
            colors.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TipidEyebrow(text = "Purchase source")

            if (provenance == null) {
                Text(
                    text = "Added manually",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                Text(
                    text =
                        item.purchaseDate?.let { date ->
                            "Purchase date ${PantryLogic.formatDate(date)}"
                        } ?: "No receipt is linked to this pantry item.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text =
                                provenance.storeName
                                    ?.takeIf { it.isNotBlank() }
                                    ?: "Receipt purchase",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = PantryLogic.formatDate(
                                LocalDate.ofEpochDay(
                                    provenance.purchasedAtEpochDay
                                )
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }

                    provenance.linePrice?.let { price ->
                        Text(
                            text = formatPantryMoney(
                                provenance.currency,
                                price
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface
                        )
                    }
                }

                TextButton(
                    onClick = {
                        onOpenReceipt(provenance.purchaseId)
                    }
                ) {
                    Text("From receipt \u203A")
                }
            }
        }
    }
}

private fun formatPantryMoney(
    currency: String,
    amount: Double
): String {
    val number = String.format(
        java.util.Locale.US,
        "%,.2f",
        amount
    )
    return if (currency.uppercase(java.util.Locale.US) == "PHP") {
        "\u20B1$number"
    } else {
        "${currency.uppercase(java.util.Locale.US)} $number"
    }
}

@Composable
private fun FreshnessCard(item: PantryItem, today: LocalDate, onAddPurchaseDate: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val state = PantryLogic.freshness(purchaseDate = item.purchaseDate, expiryDate = item.expiryDate, today = today)
    val days = state.remainingDays
    val headline = when {
        days == null -> "No expiry set"
        days == -1L -> "Expired yesterday"
        days < 0L -> "Expired ${-days} days ago"
        days == 0L -> "Expires today"
        days == 1L -> "1 day left"
        else -> "$days days left"
    }
    val tone = when {
        days == null -> colors.onSurfaceVariant
        days <= 0L -> colors.error
        days <= 3L -> colors.tertiary
        else -> Color(0xFF78966D)
    }
    val bought = item.purchaseDate
    val expiry = item.expiryDate
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = colors.surfaceContainer, border = BorderStroke(1.dp, tone.copy(alpha = 0.35f))) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TipidEyebrow(text = "Freshness")
            Text(headline, style = MaterialTheme.typography.headlineSmall, color = if (days != null && days <= 0L) colors.error else colors.onSurface)
            if (days != null && days in 1L..3L) Text("Use soon", style = MaterialTheme.typography.labelLarge, color = colors.tertiary)
            state.remainingFraction?.let { fraction ->
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape), color = tone, trackColor = colors.surfaceContainerHighest)
                Text(text = kotlin.math.round(fraction * 100f).toInt().toString() + "% remaining", style = MaterialTheme.typography.labelMedium)
            }
            if (bought != null || expiry != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (bought != null) FreshnessMetric("Purchased", PantryLogic.formatDate(bought), Modifier.weight(1f))
                    if (bought != null && expiry != null) Text("\u2192", color = colors.onSurfaceVariant)
                    if (expiry != null) FreshnessMetric("Expires", PantryLogic.formatDate(expiry), Modifier.weight(1f))
                }
            }
            if (bought == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Purchase date not recorded", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = onAddPurchaseDate) { Text("Add date") }
                }
            }
            if (state.ageDays != null || state.shelfLifeDays != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.ageDays?.let { FreshnessMetric("Age", pantryFreshnessDays(it, "Today"), Modifier.weight(1f)) }
                    state.shelfLifeDays?.let { FreshnessMetric("Shelf life", pantryFreshnessDays(it, "Same day"), Modifier.weight(1f)) }
                }
            }
        }
    }
}

private fun pantryFreshnessDays(days: Long, zeroLabel: String): String = when {
    days < 0L -> "Check dates"
    days == 0L -> zeroLabel
    days == 1L -> "1 day"
    else -> "$days days"
}

@Composable
private fun FreshnessMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        TipidEyebrow(text = label)

        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DetailTile(
    label: String,
    value: String,
    supporting: String?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        TipidEyebrow(text = label)

        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (!supporting.isNullOrBlank()) {
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/** Category cards in a masonry grid; columns follow the list width, so the side panel narrows it. */
@Composable
private fun PantryMasonry(
    groups: List<PantryGroup>,
    today: LocalDate,
    isEditMode: Boolean,
    selectedIds: Set<String>,
    onOpen: (PantryItem) -> Unit,
    onToggle: (String) -> Unit,
    onLongPress: (String) -> Unit,
    onToggleGroup: (List<String>) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 900.dp -> 3
            maxWidth >= 560.dp -> 2
            else -> 1
        }
        val placed = remember(groups, columns) {
            PantryLogic.masonryIndices(
                groups.map { PantryLogic.estimatedCardHeight(it.items.size) },
                columns
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            placed.forEach { indices ->
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    indices.forEach { index ->
                        val group = groups[index]
                        key(group.title) {
                            CategoryCard(
                                group = group,
                                today = today,
                                isEditMode = isEditMode,
                                selectedIds = selectedIds,
                                onOpen = onOpen,
                                onToggle = onToggle,
                                onLongPress = onLongPress,
                                onToggleGroup = onToggleGroup
                            )
                        }
                    }
                }
            }
        }
    }
}
