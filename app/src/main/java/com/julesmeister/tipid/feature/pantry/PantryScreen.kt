package com.julesmeister.tipid.feature.pantry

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.feature.home.DiscoverLogic
import com.julesmeister.tipid.feature.home.ExpiryUrgency
import com.julesmeister.tipid.ui.components.TipidEmptyState
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidFullScreenLoading
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidScreen
import com.julesmeister.tipid.ui.components.TipidSearchField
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
    val today = remember { LocalDate.now() }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = uiState.isEditMode) {
        viewModel.exitEditMode()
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

    TipidScreen(
        contentPadding = PaddingValues(
            horizontal = spacing.screenHorizontal,
            vertical = spacing.small
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "pantry-header") {
            PantryHeader(
                summary =
                    if (uiState.isEditMode) {
                        "Tap ingredients to select. Long-press any row to start."
                    } else {
                        DiscoverLogic.pantrySummary(uiState.allItems.size, expiringCount)
                    },
                isEditMode = uiState.isEditMode,
                canEdit = uiState.allItems.isNotEmpty(),
                onAdd = viewModel::showAddDialog,
                onToggleEdit = viewModel::toggleEditMode
            )
        }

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
                groups.forEach { group ->
                    item(key = "group-" + group.title) {
                        CategoryCard(
                            group = group,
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
                initial = editing,
                onDismiss = {
                    if (editing != null) viewModel.stopEditing() else viewModel.hideAddDialog()
                },
                onSave = { name, quantity, unit, category, expiry, frozen ->
                    if (editing != null) {
                        viewModel.updateItem(editing.id, name, quantity, unit, category, expiry, frozen)
                    } else {
                        viewModel.addItem(name, quantity, unit, category, expiry, frozen)
                    }
                }
            )
        }
    }

    val detailItem = detailId?.let { id -> uiState.allItems.firstOrNull { it.id == id } }
    if (detailItem != null) {
        ItemDetailSheet(
            item = detailItem,
            today = today,
            onDismiss = { detailId = null },
            onEdit = {
                detailId = null
                viewModel.startEditing(detailItem)
            },
            onRemove = {
                detailId = null
                viewModel.deleteItems(listOf(detailItem.id))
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

@Composable
private fun PantryHeader(
    summary: String,
    isEditMode: Boolean,
    canEdit: Boolean,
    onAdd: () -> Unit,
    onToggleEdit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TipidEyebrow(text = if (isEditMode) "Editing pantry" else "Pantry")

            Crossfade(targetState = isEditMode, animationSpec = tween(200), label = "pantryTitle") { editing ->
                Text(
                    text = if (editing) "Select items" else "What you have",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (canEdit) {
            EditModePill(active = isEditMode, onClick = onToggleEdit)
        }

        AnimatedVisibility(
            visible = !isEditMode,
            enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.7f),
            exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.7f)
        ) {
            AddCircleButton(onClick = onAdd)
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
private fun AddCircleButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = tween(140),
        label = "pantryAddScale"
    )

    Box(
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onBackground)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClickLabel = "Add ingredient",
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = TipidIcons.Add,
            contentDescription = "Add ingredient",
            tint = MaterialTheme.colorScheme.background,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SelectionBar(
    selectedCount: Int,
    allSelected: Boolean,
    allFrozen: Boolean,
    onToggleAll: () -> Unit,
    onEdit: () -> Unit,
    onFreeze: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.inverseSurface,
        contentColor = colors.inverseOnSurface
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Crossfade(targetState = selectedCount, animationSpec = tween(160), label = "pantrySelectedCount") { count ->
                        Text(
                            text = when (count) {
                                0 -> "Nothing selected"
                                1 -> "1 selected"
                                else -> "$count selected"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inverseOnSurface
                        )
                    }
                    Text(
                        text = if (selectedCount == 0) "Tap ingredients or a category header" else "Choose an action",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inverseOnSurface.copy(alpha = 0.7f)
                    )
                }

                BarPill(
                    text = if (allSelected) "Clear" else "Select all",
                    enabled = true,
                    onClick = onToggleAll
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BarPill(text = "Edit", enabled = selectedCount == 1, onClick = onEdit)
                BarPill(
                    text = if (allFrozen) "Unfreeze" else "Freeze",
                    enabled = selectedCount > 0,
                    onClick = onFreeze
                )
                BarPill(
                    text = if (selectedCount > 1) "Delete $selectedCount" else "Delete",
                    enabled = selectedCount > 0,
                    destructive = true,
                    onClick = onDelete
                )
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
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(pantryCategoryColor(group.title))
                )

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
    onLongClick: () -> Unit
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
        animationSpec = tween(180),
        label = "pantryRowBackground"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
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
                animationSpec = tween(180),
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
                enter = fadeIn(tween(160)),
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
    today: LocalDate,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        dragHandle = {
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
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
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
                    label = "Expires",
                    value = item.expiryDate?.let { DiscoverLogic.expiryLabel(today, it) } ?: "No expiry",
                    supporting = item.expiryDate?.let { PantryLogic.formatDate(it) },
                    modifier = Modifier.weight(1f)
                )

                DetailTile(
                    label = "Storage",
                    value = if (item.isFrozen) "Frozen" else "Pantry or fridge",
                    supporting = null,
                    modifier = Modifier.weight(1f)
                )
            }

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
