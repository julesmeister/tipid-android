package com.julesmeister.tipid.feature.purchase

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.data.local.purchase.PurchaseItemDetailRow
import com.julesmeister.tipid.data.local.purchase.PurchaseSummaryRow
import com.julesmeister.tipid.ui.components.TipidEmptyState
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.icons.TipidIcons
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
    val selectedPurchase =
        purchases.firstOrNull { it.id == selectedId }

    LaunchedEffect(requestedPurchaseId, purchases) {
        val requested = requestedPurchaseId
        if (
            requested != null &&
            purchases.any { it.id == requested }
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
                onOpen = {
                    selectedId = it
                }
            )
        } else {
            PurchaseDetail(
                purchase = purchase,
                items = selectedItems,
                onBack = {
                    selectedId = null
                }
            )
        }
    }
}

@Composable
private fun PurchaseHistoryList(
    purchases: List<PurchaseSummaryRow>,
    onOpen: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            TipidEyebrow(text = "Purchases")
            Text(
                text = "Your grocery history",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Receipts saved on this device appear here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (purchases.isEmpty()) {
            TipidEmptyState(
                title = "No purchases yet",
                message = "Import a receipt and confirm it to create your first purchase.",
                actionLabel = null,
                onActionClick = null
            )
        } else {
            purchases.forEach { purchase ->
                PurchaseHistoryCard(
                    purchase = purchase,
                    onClick = { onOpen(purchase.id) }
                )
            }
        }
    }
}

@Composable
private fun PurchaseHistoryCard(
    purchase: PurchaseSummaryRow,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val date = LocalDate.ofEpochDay(purchase.purchasedAtEpochDay)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(
                role = Role.Button,
                onClickLabel = "Open purchase",
                onClick = onClick
            ),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = purchase.itemCount.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = purchase.storeName ?: "Purchase",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatPurchaseDate(date) + " · " +
                        itemCountLabel(purchase.itemCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                purchase.declaredTotal?.let { total ->
                    Text(
                        text = formatMoney(purchase.currency, total),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurface
                    )
                }
                Text(
                    text = "View",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PurchaseDetail(
    purchase: PurchaseSummaryRow,
    items: List<PurchaseItemDetailRow>,
    onBack: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val purchaseDate = LocalDate.ofEpochDay(
        purchase.purchasedAtEpochDay
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                TipidEyebrow(text = "Purchase")
                Text(
                    text = purchase.storeName ?: "Your purchase",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            TextButton(onClick = onBack) {
                Text("Back")
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.inverseSurface,
            contentColor = colors.inverseOnSurface
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = formatPurchaseDate(purchaseDate),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = itemCountLabel(purchase.itemCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inverseOnSurface.copy(alpha = 0.72f)
                    )
                }

                purchase.declaredTotal?.let { total ->
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "TOTAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inverseOnSurface.copy(alpha = 0.65f)
                        )
                        Text(
                            text = formatMoney(purchase.currency, total),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }
            }
        }

        TipidEyebrow(text = "Items")

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp)
            ) {
                if (items.isEmpty()) {
                    Text(
                        text = "Loading purchase items...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 18.dp)
                    )
                } else {
                    items.forEachIndexed { index, item ->
                        PurchaseItemRow(
                            item = item,
                            currency = purchase.currency
                        )

                        if (index < items.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = colors.outlineVariant
                            )
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = colors.surfaceContainer
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                TipidEyebrow(text = "Saved from")
                Text(
                    text = when (purchase.source) {
                        "PASTED_AI_RECEIPT" -> "Pasted AI receipt summary"
                        else -> purchase.source
                            .lowercase(Locale.US)
                            .replace('_', ' ')
                            .replaceFirstChar { it.uppercase() }
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface
                )
                Text(
                    text = "Purchase items link back to their Pantry entries.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PurchaseItemRow(
    item: PurchaseItemDetailRow,
    currency: String
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(
                    if (item.pantryItemId != null) {
                        colors.tertiary
                    } else {
                        colors.outline
                    }
                )
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatQuantity(item.quantity) + " " +
                    item.unit.lowercase(Locale.US).replace('_', ' '),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Text(
                text = if (item.pantryItemId != null) {
                    "Added to Pantry"
                } else {
                    "Receipt item"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (item.pantryItemId != null) {
                    colors.tertiary
                } else {
                    colors.onSurfaceVariant
                }
            )
        }

        item.linePrice?.let { price ->
            Text(
                text = formatMoney(currency, price),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface
            )
        }
    }
}

private fun formatPurchaseDate(date: LocalDate): String =
    date.format(
        DateTimeFormatter.ofPattern(
            "d MMM yyyy",
            Locale.US
        )
    )

private fun itemCountLabel(count: Int): String =
    if (count == 1) {
        "1 item"
    } else {
        "$count items"
    }

private fun formatMoney(currency: String, value: Double): String {
    val number = String.format(Locale.US, "%,.2f", value)
    return if (currency.uppercase(Locale.US) == "PHP") {
        "\u20B1$number"
    } else {
        "${currency.uppercase(Locale.US)} $number"
    }
}

private fun formatQuantity(value: Double): String =
    if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        java.math.BigDecimal.valueOf(value)
            .stripTrailingZeros()
            .toPlainString()
    }
