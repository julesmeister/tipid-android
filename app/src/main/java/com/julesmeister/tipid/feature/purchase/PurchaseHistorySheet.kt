package com.julesmeister.tipid.feature.purchase
import com.julesmeister.tipid.ui.components.TipidDetailHeader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.Color
import com.julesmeister.tipid.ui.components.TipidArtwork
import java.time.YearMonth
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.data.local.purchase.PurchaseItemDetailRow
import com.julesmeister.tipid.data.local.purchase.PurchaseSummaryRow
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidListBadge
import com.julesmeister.tipid.ui.components.TipidListChevron
import com.julesmeister.tipid.ui.components.TipidListDensity
import com.julesmeister.tipid.ui.components.TipidListEmpty
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListIcon
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidSummaryStrip
import com.julesmeister.tipid.ui.components.tipidSidePanelWidth
import com.julesmeister.tipid.ui.components.tipidUseSidePanel
import com.julesmeister.tipid.ui.icons.TipidIcons
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun PurchaseHistoryView(
    requestedPurchaseId: String? = null,
    onRequestedPurchaseConsumed: () -> Unit = {},
    viewModel: PurchaseHistoryViewModel = hiltViewModel()
) {
    val purchases by viewModel.purchases.collectAsStateWithLifecycle()
    val selectedItems by viewModel.selectedItems.collectAsStateWithLifecycle()
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val removed by viewModel.removed.collectAsStateWithLifecycle()
    val removedLine by viewModel.removedLine.collectAsStateWithLifecycle()
    val removeItem: (PurchaseItemDetailRow) -> Unit = { viewModel.removeItem(it) }
    val lineNotice: @Composable () -> Unit = {
        RemovedLineBar(removed = removedLine, onUndo = viewModel::undoRemoveItem, onDismiss = viewModel::dismissRemovedItem)
    }
    val removeReceipt: (PurchaseSummaryRow) -> Unit = { purchase ->
        if (selectedId == purchase.id) selectedId = null
        viewModel.remove(purchase)
    }
    val notice: @Composable () -> Unit = {
        RemovedReceiptBar(removed = removed, onUndo = viewModel::undoRemove, onDismiss = viewModel::dismissRemoved)
    }

    val selectedPurchase =
        purchases.firstOrNull { purchase ->
            purchase.id == selectedId
        }

    LaunchedEffect(
        requestedPurchaseId,
        purchases
    ) {
        val requested = requestedPurchaseId

        if (
            requested != null &&
            purchases.any { purchase -> purchase.id == requested }
        ) {
            selectedId = requested
            onRequestedPurchaseConsumed()
        }
    }

    LaunchedEffect(selectedId) {
        viewModel.selectPurchase(selectedId)
    }

    BackHandler(enabled = selectedId != null) {
        selectedId = null
    }

    if (tipidUseSidePanel()) {
        PurchaseHistorySplit(
            purchases = purchases,
            selected = selectedPurchase,
            items = selectedItems,
            onSelect = { selectedId = it },
            onRemove = removeReceipt,
            removedNotice = notice,
            onRemoveItem = removeItem,
            itemNotice = lineNotice
        )
        return
    }
    AnimatedContent(
        targetState = selectedPurchase,
        transitionSpec = {
            fadeIn(tween(190)) togetherWith fadeOut(tween(110))
        },
        label = "inlinePurchaseHistoryPage"
    ) { purchase ->
        if (purchase == null) {
            PurchaseHistoryList(
                purchases = purchases,
                onRemove = removeReceipt,
                removedNotice = notice,
                onOpen = { purchaseId ->
                    selectedId = purchaseId
                }
            )
        } else {
            PurchaseDetail(
                onRemove = { removeReceipt(purchase) },
                onRemoveItem = removeItem,
                itemNotice = lineNotice,
                purchase = purchase,
                items = selectedItems,
                onBack = {
                    selectedId = null
                }
            )
        }
    }
}

// Artwork is always light-toned, so overlay text uses fixed ink in both themes.
private val HistoryInk = Color(0xFF1A1A18)
private val HistoryInkSoft = Color(0xFF4A4740)
private val ReceiptPaperColor = Color(0xFFFBF9F4)
private val ReceiptLineColor = Color(0xFFE3DACB)
private val ReceiptHeaderColor = Color(0xFFC9B79A)

private val StoreMonogramPalette = listOf(
    Color(0xFF78966D),
    Color(0xFFB87968),
    Color(0xFFD39A5E),
    Color(0xFF7892AA),
    Color(0xFF9A7AA8),
    Color(0xFF5E9E9A)
)

@Composable
private fun PurchaseHistoryList(
    purchases: List<PurchaseSummaryRow>,
    onOpen: (String) -> Unit,
    onRemove: ((PurchaseSummaryRow) -> Unit)? = null,
    removedNotice: @Composable () -> Unit = {}
) {
    if (purchases.isEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            removedNotice()
            PurchaseHistoryEmpty()
        }
        return
    }

    val months = purchases.groupBy { purchase ->
        YearMonth.from(LocalDate.ofEpochDay(purchase.purchasedAtEpochDay))
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        PurchaseSpendHero(purchases = purchases)
        removedNotice()
        if (onRemove != null) {
            Text(
                text = "Swipe a receipt left to remove it. Open one to take off single items.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        months.forEach { (month, monthPurchases) ->
            TipidListGroup(
                title = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)),
                count = monthPurchases.size,
                footer = monthTotalLabel(monthPurchases)
            ) {
                monthPurchases.forEachIndexed { index, purchase ->
                    key(purchase.id) {
                        SwipeableReceiptRow(
                            purchase = purchase,
                            showDivider = index < monthPurchases.lastIndex,
                            onClick = { onOpen(purchase.id) },
                            onRemove = onRemove
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PurchaseSpendHero(
    purchases: List<PurchaseSummaryRow>
) {
    val colors = MaterialTheme.colorScheme
    val ink = colors.inverseOnSurface
    val knownTotals = purchases.mapNotNull { it.declaredTotal }
    val currency = purchases.firstOrNull { it.declaredTotal != null }?.currency
    val itemCount = purchases.sumOf { it.itemCount }
    val latest = purchases.maxByOrNull { it.purchasedAtEpochDay }
    val topStore = purchases
        .mapNotNull { purchase -> purchase.storeName?.takeIf { it.isNotBlank() } }
        .groupingBy { it }
        .eachCount()
        .maxByOrNull { it.value }
        ?.key
    val average =
        if (knownTotals.isEmpty() || currency == null) {
            null
        } else {
            formatMoney(currency, knownTotals.sum() / knownTotals.size)
        }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.inverseSurface,
        contentColor = ink
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 48.dp, y = (-56).dp)
                    .size(180.dp)
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.06f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 16.dp, y = 36.dp)
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(ink.copy(alpha = 0.05f))
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "KNOWN SPEND",
                        style = MaterialTheme.typography.labelSmall,
                        color = ink.copy(alpha = 0.6f)
                    )
                    Text(
                        text = currency?.let { formatMoney(it, knownTotals.sum()) } ?: "Unavailable",
                        style = MaterialTheme.typography.headlineLarge,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = receiptCountLabel(purchases.size) + " \u00B7 " + itemCountLabel(itemCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = ink.copy(alpha = 0.7f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ink.copy(alpha = 0.12f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HeroStat(
                        label = "Last trip",
                        value = latest?.let {
                            LocalDate.ofEpochDay(it.purchasedAtEpochDay)
                                .format(DateTimeFormatter.ofPattern("d MMM", Locale.US))
                        } ?: "\u2014",
                        modifier = Modifier.weight(1f)
                    )
                    HeroStat(
                        label = "Top store",
                        value = topStore ?: "\u2014",
                        modifier = Modifier.weight(1f)
                    )
                    HeroStat(
                        label = "Avg receipt",
                        value = average ?: "\u2014",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val ink = MaterialTheme.colorScheme.inverseOnSurface

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            color = ink.copy(alpha = 0.55f),
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PurchaseHistoryRow(
    purchase: PurchaseSummaryRow,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    val date = LocalDate.ofEpochDay(purchase.purchasedAtEpochDay)
    val title = purchase.storeName?.takeIf { it.isNotBlank() } ?: "Receipt purchase"
    val total = purchase.declaredTotal?.let { formatMoney(purchase.currency, it) }

    TipidListItem(
        title = title,
        supporting =
            date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.US)) +
                " \u00B7 " + itemCountLabel(purchase.itemCount),
        value = total ?: "\u2014",
        valueSupporting = if (total == null) "no total" else purchaseSourceShortLabel(purchase.source),
        leading = { StoreMonogram(name = title) },
        trailing = { TipidListChevron() },
        density = TipidListDensity.Comfortable,
        showDivider = showDivider,
        onClick = onClick
    )
}

@Composable
private fun StoreMonogram(name: String) {
    val accent = StoreMonogramPalette[(name.hashCode() and Int.MAX_VALUE) % StoreMonogramPalette.size]
    val initials = name
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "?" }

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelLarge,
            color = accent
        )
    }
}

@Composable
private fun PurchaseHistoryEmpty() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(236.dp)
                .clip(MaterialTheme.shapes.extraLarge)
        ) {
            TipidArtwork(
                modifier = Modifier.fillMaxSize(),
                seed = 2
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 20.dp, end = 30.dp)
            ) {
                ReceiptPaper(
                    lines = 3,
                    showTotal = false,
                    modifier = Modifier
                        .offset(x = (-40).dp, y = 14.dp)
                        .rotate(-10f)
                )
                ReceiptPaper(
                    lines = 4,
                    showTotal = false,
                    modifier = Modifier
                        .offset(x = 22.dp, y = 6.dp)
                        .rotate(8f)
                )
                ReceiptPaper(
                    lines = 5,
                    showTotal = true,
                    modifier = Modifier.rotate(-2f)
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.78f)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "NO RECEIPTS YET",
                    style = MaterialTheme.typography.labelSmall,
                    color = HistoryInkSoft
                )
                Text(
                    text = "Your receipts will live here",
                    style = MaterialTheme.typography.headlineSmall,
                    color = HistoryInk
                )
                Text(
                    text = "Every confirmed receipt keeps what you bought, where, and for how much.",
                    style = MaterialTheme.typography.bodySmall,
                    color = HistoryInkSoft,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        TipidListGroup(title = "How it works") {
            TipidListItem(
                title = "Tap + then Receipt",
                supporting = "Snap a photo or paste an AI receipt summary",
                leading = { StepBadge(step = "1") },
                density = TipidListDensity.Compact
            )
            TipidListItem(
                title = "Review the items",
                supporting = "Fix names, quantities, prices, and dates",
                leading = { StepBadge(step = "2") },
                density = TipidListDensity.Compact
            )
            TipidListItem(
                title = "Confirm the purchase",
                supporting = "Items move into Pantry and prices are tracked",
                leading = { StepBadge(step = "3") },
                density = TipidListDensity.Compact,
                showDivider = false
            )
        }

        TipidListGroup(title = "What you will see") {
            TipidListItem(
                title = "Monthly spending",
                supporting = "Totals by month with your top store",
                leading = { TipidListIcon(icon = TipidIcons.Receipt, tone = TipidListTone.Accent) },
                density = TipidListDensity.Compact
            )
            TipidListItem(
                title = "Pantry links",
                supporting = "Every receipt line traced to its Pantry item",
                leading = { TipidListIcon(icon = TipidIcons.Pantry, tone = TipidListTone.Positive) },
                density = TipidListDensity.Compact,
                showDivider = false
            )
        }
    }
}

@Composable
private fun ReceiptPaper(
    lines: Int,
    showTotal: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(width = 78.dp, height = 106.dp),
        shape = MaterialTheme.shapes.small,
        color = ReceiptPaperColor,
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(ReceiptHeaderColor)
            )
            repeat(lines) { index ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (index % 2 == 0) 0.92f else 0.68f)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(ReceiptLineColor)
                )
            }
            if (showTotal) {
                Text(
                    text = "\u20B1 \u2022\u2022\u2022",
                    style = MaterialTheme.typography.labelSmall,
                    color = HistoryInkSoft
                )
            }
        }
    }
}

@Composable
private fun StepBadge(step: String) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onBackground),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = step,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.background
        )
    }
}

private fun monthTotalLabel(
    purchases: List<PurchaseSummaryRow>
): String? {
    val known = purchases.filter { it.declaredTotal != null }
    val currency = known.firstOrNull()?.currency ?: return null
    val total = known.sumOf { it.declaredTotal ?: 0.0 }
    return "Spent " + formatMoney(currency, total) + " this month"
}

private fun receiptCountLabel(
    count: Int
): String =
    if (count == 1) "1 receipt" else "$count receipts"
@Composable
private fun PurchaseDetail(
    purchase: PurchaseSummaryRow,
    items: List<PurchaseItemDetailRow>,
    onBack: () -> Unit,
    onRemove: (() -> Unit)? = null,
    onRemoveItem: ((PurchaseItemDetailRow) -> Unit)? = null,
    itemNotice: @Composable () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val purchaseDate =
        LocalDate.ofEpochDay(
            purchase.purchasedAtEpochDay
        )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TipidDetailHeader(
            eyebrow = "Purchase",
            title = purchase.storeName?.takeIf { it.isNotBlank() } ?: "Your purchase",
            supporting = formatPurchaseDate(purchaseDate),
            onBack = onBack
        )
        TipidSummaryStrip(
            metrics = listOf(
                itemCountLabel(purchase.itemCount) to "saved",
                (
                    purchase.declaredTotal?.let { total ->
                        formatMoney(
                            currency = purchase.currency,
                            value = total
                        )
                    } ?: "Unavailable"
                ) to "total",
                purchaseSourceShortLabel(purchase.source) to "source"
            )
        )

        if (items.isEmpty()) {
            TipidListGroup(
                title = "Items",
                count = purchase.itemCount
            ) {
                TipidListItem(
                    title = "Loading purchase items...",
                    supporting = "The saved receipt lines will appear here.",
                    leading = {
                        TipidListIcon(
                            icon = TipidIcons.Receipt
                        )
                    },
                    enabled = false,
                    showDivider = false
                )
            }
        } else {
            TipidListGroup(
                title = "Items",
                count = items.size,
                footer = linkedItemsFooter(items)
            ) {
                items.forEachIndexed { index, item ->
                    key(item.id) {
                        SwipeableItemRow(item = item, onRemove = if (items.size > 1) onRemoveItem else null) {
                            PurchaseItemListRow(item = item, currency = purchase.currency, showDivider = index < items.lastIndex)
                        }
                    }
                }
            }
        }

        itemNotice()
        if (onRemoveItem != null && items.size > 1) {
            Text(
                text = "Swipe an item left to take it off this receipt.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (onRemove != null) RemoveReceiptButton(onRemove = onRemove)
        PurchaseSourceNote(
            source = purchase.source
        )
    }
}

@Composable
private fun PurchaseItemListRow(
    item: PurchaseItemDetailRow,
    currency: String,
    showDivider: Boolean
) {
    val linkedToPantry =
        item.pantryItemId != null

    val category =
        item.category
            .lowercase(Locale.US)
            .replace('_', ' ')
            .replaceFirstChar { character ->
                character.uppercase()
            }

    val quantity =
        formatQuantity(item.quantity) +
            " " +
            item.unit
                .lowercase(Locale.US)
                .replace('_', ' ')

    val price =
        item.linePrice?.let { value ->
            formatMoney(
                currency = currency,
                value = value
            )
        }

    TipidListItem(
        title = item.name,
        overline = category,
        supporting = quantity,
        value = price,
        valueSupporting =
            if (price == null) {
                "price unavailable"
            } else {
                "line price"
            },
        tone =
            if (linkedToPantry) {
                TipidListTone.Positive
            } else {
                TipidListTone.Neutral
            },
        leading = {
            TipidListIcon(
                icon = TipidIcons.Pantry,
                tone =
                    if (linkedToPantry) {
                        TipidListTone.Positive
                    } else {
                        TipidListTone.Neutral
                    }
            )
        },
        trailing = {
            TipidListBadge(
                text =
                    if (linkedToPantry) {
                        "In Pantry"
                    } else {
                        "Receipt"
                    },
                tone =
                    if (linkedToPantry) {
                        TipidListTone.Positive
                    } else {
                        TipidListTone.Neutral
                    }
            )
        },
        density = TipidListDensity.Comfortable,
        showDivider = showDivider
    )
}

@Composable
private fun PurchaseSourceNote(
    source: String
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = colors.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TipidEyebrow(text = "Saved from")

            Text(
                text = purchaseSourceLabel(source),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface
            )

            Text(
                text = "Purchase items remain linked to their Pantry entries when available.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

private fun linkedItemsFooter(
    items: List<PurchaseItemDetailRow>
): String {
    val linked =
        items.count { item ->
            item.pantryItemId != null
        }

    return when {
        linked == 0 ->
            "No receipt lines are currently linked to Pantry."

        linked == items.size ->
            "Every receipt line is linked to Pantry."

        else ->
            "$linked of ${items.size} receipt lines are linked to Pantry."
    }
}

private fun purchaseSourceShortLabel(
    source: String
): String =
    when (source) {
        "PASTED_AI_RECEIPT" -> "AI summary"
        else ->
            source
                .lowercase(Locale.US)
                .replace('_', ' ')
                .replaceFirstChar { character ->
                    character.uppercase()
                }
    }

private fun purchaseSourceLabel(
    source: String
): String =
    when (source) {
        "PASTED_AI_RECEIPT" ->
            "Pasted AI receipt summary"

        else ->
            source
                .lowercase(Locale.US)
                .replace('_', ' ')
                .replaceFirstChar { character ->
                    character.uppercase()
                }
    }

private fun formatPurchaseDate(
    date: LocalDate
): String =
    date.format(
        DateTimeFormatter.ofPattern(
            "d MMM yyyy",
            Locale.US
        )
    )

private fun itemCountLabel(
    count: Int
): String =
    if (count == 1) {
        "1 item"
    } else {
        "$count items"
    }

private fun formatMoney(
    currency: String,
    value: Double
): String {
    val number =
        String.format(
            Locale.US,
            "%,.2f",
            value
        )

    return if (
        currency.uppercase(Locale.US) == "PHP"
    ) {
        "\u20B1$number"
    } else {
        "${currency.uppercase(Locale.US)} $number"
    }
}

private fun formatQuantity(
    value: Double
): String =
    if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        BigDecimal.valueOf(value)
            .stripTrailingZeros()
            .toPlainString()
    }

/** Landscape tablet: the receipt list on the left, the selected receipt in a right column. */
@Composable
private fun PurchaseHistorySplit(
    purchases: List<PurchaseSummaryRow>,
    selected: PurchaseSummaryRow?,
    items: List<PurchaseItemDetailRow>,
    onSelect: (String?) -> Unit,
    onRemoveItem: ((PurchaseItemDetailRow) -> Unit)? = null,
    itemNotice: @Composable () -> Unit = {},
    onRemove: ((PurchaseSummaryRow) -> Unit)? = null,
    removedNotice: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(modifier = Modifier.weight(1f)) {
            PurchaseHistoryList(purchases = purchases, onOpen = { onSelect(it) }, onRemove = onRemove, removedNotice = removedNotice)
        }
        AnimatedVisibility(
            visible = selected != null,
            enter = expandHorizontally(tween(260), expandFrom = Alignment.End) + fadeIn(tween(200)),
            exit = shrinkHorizontally(tween(200), shrinkTowards = Alignment.End) + fadeOut(tween(120))
        ) {
            Box(modifier = Modifier.width(tipidSidePanelWidth())) {
                if (selected != null) {
                    PurchaseDetail(purchase = selected, items = items, onBack = { onSelect(null) }, onRemove = { onRemove?.invoke(selected) },
                        onRemoveItem = onRemoveItem, itemNotice = itemNotice)
                }
            }
        }
    }
}


@Composable
private fun SwipeableReceiptRow(
    purchase: PurchaseSummaryRow,
    showDivider: Boolean,
    onClick: () -> Unit,
    onRemove: ((PurchaseSummaryRow) -> Unit)?
) {
    if (onRemove == null) {
        PurchaseHistoryRow(purchase = purchase, showDivider = showDivider, onClick = onClick)
        return
    }
    SwipeRemovePill(title = "Remove receipt", sub = "Pantry items stay", onRemove = { onRemove(purchase) }) {
        PurchaseHistoryRow(purchase = purchase, showDivider = showDivider, onClick = onClick)
    }
}

@Composable
private fun SwipeableItemRow(
    item: PurchaseItemDetailRow,
    onRemove: ((PurchaseItemDetailRow) -> Unit)?,
    content: @Composable () -> Unit
) {
    if (onRemove == null) {
        content()
        return
    }
    val sub = if (item.pantryItemId != null) "Pantry item stays" else "Not food? Take it off"
    SwipeRemovePill(title = "Take off receipt", sub = sub, onRemove = { onRemove(item) }, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeRemovePill(title: String, sub: String, onRemove: () -> Unit, content: @Composable () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onRemove()
                true
            } else {
                false
            }
        }
    )
    val armed = state.targetValue == SwipeToDismissBoxValue.EndToStart
    val active = state.dismissDirection == SwipeToDismissBoxValue.EndToStart
    LaunchedEffect(armed) { if (armed) haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
    val corner by animateDpAsState(if (active) 18.dp else 0.dp, tween(160), label = "pillSwipeCorner")
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = { PillSwipeBackground(armed = armed, active = active, title = title, sub = sub) }
    ) {
        Box(modifier = Modifier.clip(RoundedCornerShape(corner)).background(MaterialTheme.colorScheme.surface)) {
            content()
        }
    }
}

@Composable
private fun PillSwipeBackground(armed: Boolean, active: Boolean, title: String, sub: String) {
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        targetValue = if (armed) colors.error else if (active) colors.errorContainer else Color.Transparent,
        animationSpec = tween(180), label = "pillSwipeFill"
    )
    val ink = if (armed) colors.onError else colors.onErrorContainer
    val iconScale by animateFloatAsState(
        targetValue = if (armed) 1.12f else 0.86f, animationSpec = tween(180), label = "pillSwipeIcon"
    )
    Box(
        modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp)).background(fill).padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        if (active) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = if (armed) "Release to remove" else title, style = MaterialTheme.typography.labelLarge, color = ink)
                    Text(text = sub, style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.75f))
                }
                Box(
                    modifier = Modifier.scale(iconScale).size(32.dp).clip(CircleShape).background(ink.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "\u2715", style = MaterialTheme.typography.titleSmall, color = ink)
                }
            }
        }
    }
}

@Composable
private fun RemovedReceiptBar(removed: RemovedPurchase?, onUndo: () -> Unit, onDismiss: () -> Unit) {
    var shown by remember { mutableStateOf<RemovedPurchase?>(null) }
    LaunchedEffect(removed) {
        if (removed != null) {
            shown = removed
            delay(7_000L)
            onDismiss()
        }
    }
    AnimatedVisibility(
        visible = removed != null,
        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
        exit = fadeOut(tween(140)) + shrinkVertically(tween(200))
    ) {
        val last = shown
        if (last != null) {
            val colors = MaterialTheme.colorScheme
            val store = last.summary.storeName?.takeIf { it.isNotBlank() } ?: "Receipt purchase"
            val total = last.summary.declaredTotal?.let { formatMoney(last.summary.currency, it) }
            val prices = last.observations.size
            Surface(
                modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                color = colors.inverseSurface, contentColor = colors.inverseOnSurface
            ) {
                Row(modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(text = "Removed " + store, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = listOfNotNull(total, itemCountLabel(last.summary.itemCount),
                                if (prices == 1) "1 price record" else prices.toString() + " price records").joinToString(" \u00B7 ") +
                                ". Pantry items kept.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inverseOnSurface.copy(alpha = 0.75f)
                        )
                    }
                    TextButton(onClick = onUndo) { Text(text = "Undo", color = colors.inversePrimary) }
                }
            }
        }
    }
}

@Composable
private fun RemoveReceiptButton(onRemove: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    LaunchedEffect(confirm) {
        if (confirm) {
            delay(4_000L)
            confirm = false
        }
    }
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button) { if (confirm) onRemove() else confirm = true },
        shape = MaterialTheme.shapes.large,
        color = if (confirm) colors.errorContainer else colors.surface,
        border = BorderStroke(1.dp, if (confirm) colors.error else colors.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = if (confirm) "Tap again to remove" else "Remove this receipt",
                style = MaterialTheme.typography.titleSmall,
                color = if (confirm) colors.onErrorContainer else colors.error
            )
            Text(
                text = "For non-food purchases. Pantry items stay; this receipt" + "\u2019" + "s recorded prices are removed.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}


@Composable
private fun RemovedLineBar(removed: RemovedPurchaseLine?, onUndo: () -> Unit, onDismiss: () -> Unit) {
    var shown by remember { mutableStateOf<RemovedPurchaseLine?>(null) }
    LaunchedEffect(removed) {
        if (removed != null) {
            shown = removed
            delay(7_000L)
            onDismiss()
        }
    }
    AnimatedVisibility(
        visible = removed != null,
        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
        exit = fadeOut(tween(140)) + shrinkVertically(tween(200))
    ) {
        val last = shown
        if (last != null) {
            val colors = MaterialTheme.colorScheme
            val price = last.item.linePrice?.let { formatMoney(currency = last.currency, value = it) }
            val detail = listOfNotNull(
                price,
                if (price != null && last.previousTotal != null) "total updated" else null,
                if (last.item.pantryItemId != null) "Pantry item kept" else null
            ).joinToString(" \u00B7 ")
            Surface(
                modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                color = colors.inverseSurface, contentColor = colors.inverseOnSurface
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(text = "Took off " + last.item.name, style = MaterialTheme.typography.titleSmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (detail.isNotEmpty()) {
                            Text(text = detail, style = MaterialTheme.typography.bodySmall,
                                color = colors.inverseOnSurface.copy(alpha = 0.75f))
                        }
                    }
                    TextButton(onClick = onUndo) { Text(text = "Undo", color = colors.inversePrimary) }
                }
            }
        }
    }
}
