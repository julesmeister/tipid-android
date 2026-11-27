package com.julesmeister.tipid.feature.pantry

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import com.julesmeister.tipid.ui.components.TipidScreen
import com.julesmeister.tipid.ui.components.TipidSearchField
import com.julesmeister.tipid.ui.components.TipidSecondaryButton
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

    val spacing = TipidThemeTokens.spacing

    TipidScreen(
        contentPadding = PaddingValues(
            horizontal = spacing.screenHorizontal,
            vertical = spacing.small
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PantryHeader(
                summary = DiscoverLogic.pantrySummary(uiState.allItems.size, expiringCount),
                onAdd = viewModel::showAddDialog
            )
        }

        if (uiState.allItems.isNotEmpty()) {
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
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }

            item {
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
                            onOpen = { pantryItem -> selectedItem = pantryItem }
                        )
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
private fun PantryHeader(
    summary: String,
    onAdd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TipidEyebrow(text = "Pantry")

            Text(
                text = "What you have",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        AddCircleButton(onClick = onAdd)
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

/** One hairline card per category: header row with count, then single-line rows. */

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

            palette[
                (title.hashCode() and Int.MAX_VALUE) % palette.size
            ]
        }
    }
@Composable
private fun CategoryCard(
    group: PantryGroup,
    today: LocalDate,
    onOpen: (PantryItem) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 14.dp)
                .padding(bottom = 4.dp)
                .animateContentSize(tween(220))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 2.dp),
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
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = group.items.size.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            group.items.forEachIndexed { index, pantryItem ->
                PantryCompactRow(
                    item = pantryItem,
                    today = today,
                    showDivider = index < group.items.lastIndex,
                    onClick = { onOpen(pantryItem) }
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

@Composable
private fun PantryCompactRow(
    item: PantryItem,
    today: LocalDate,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    val urgency = DiscoverLogic.urgency(today, item.expiryDate)
    val metaColor = when (urgency) {
        ExpiryUrgency.EXPIRED -> MaterialTheme.colorScheme.error
        ExpiryUrgency.URGENT -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val frozen = if (item.isFrozen) " \u00B7 frozen" else ""

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TipidStatusDot(color = urgencyColor(today, item))

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Text(
                    text = DiscoverLogic.formatQuantity(item.quantity) + " " +
                        DiscoverLogic.formatUnit(item.unit.name) + frozen,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

            Icon(
                imageVector = TipidIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(14.dp)
            )
        }

        if (showDivider) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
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
