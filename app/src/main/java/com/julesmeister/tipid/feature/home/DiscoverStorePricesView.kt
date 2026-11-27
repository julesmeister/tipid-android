package com.julesmeister.tipid.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.ui.components.TipidEmptyState
import com.julesmeister.tipid.ui.components.TipidEyebrow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val LowerPrice = Color(0xFF78966D)
private val HigherPrice = Color(0xFFB87968)

private enum class StoreTab(
    val label: String
) {
    PRODUCTS("Products"),
    STORES("Stores"),
    WATCH("Price watch")
}

@Composable
internal fun DiscoverStorePricesView(
    onDashboard: () -> Unit,
    viewModel: StorePricesViewModel = hiltViewModel()
) {
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    var tab by rememberSaveable {
        mutableStateOf(StoreTab.PRODUCTS)
    }
    var productKey by rememberSaveable {
        mutableStateOf<String?>(null)
    }
    var storeName by rememberSaveable {
        mutableStateOf<String?>(null)
    }
    var query by rememberSaveable {
        mutableStateOf("")
    }

    BackHandler(
        enabled =
            productKey != null ||
                storeName != null
    ) {
        productKey = null
        storeName = null
    }

    val selectedProduct =
        snapshot.products.firstOrNull {
            it.key == productKey
        }

    val selectedStore =
        snapshot.stores.firstOrNull {
            it.name == storeName
        }

    val page = when {
        selectedProduct != null ->
            "product:${selectedProduct.key}"
        selectedStore != null ->
            "store:${selectedStore.name}"
        else -> "tab:${tab.name}"
    }

    val products = snapshot.products.filter { product ->
        query.isBlank() ||
            product.name.contains(
                query.trim(),
                ignoreCase = true
            ) ||
            product.observations.any { observation ->
                observation.storeName.contains(
                    query.trim(),
                    ignoreCase = true
                )
            }
    }

    val stores = snapshot.stores.filter { store ->
        query.isBlank() ||
            store.name.contains(
                query.trim(),
                ignoreCase = true
            ) ||
            store.observations.any { observation ->
                observation.productName.contains(
                    query.trim(),
                    ignoreCase = true
                )
            }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StoreHero(
            productCount = snapshot.products.size,
            storeCount = snapshot.stores.size,
            observationCount =
                snapshot.observations.size,
            onDashboard = onDashboard
        )

        RealDataNotice()

        if (
            selectedProduct == null &&
            selectedStore == null
        ) {
            DiscoverSearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder =
                    "Search products or stores"
            )

            StoreTabRail(
                selected = tab,
                onSelect = { tab = it }
            )
        }

        AnimatedContent(
            targetState = page,
            transitionSpec = {
                fadeIn(tween(190)) togetherWith
                    fadeOut(tween(110))
            },
            label = "realStorePricesPage"
        ) { current ->
            when {
                current.startsWith("product:") &&
                    selectedProduct != null -> {
                    ProductDetail(
                        product = selectedProduct,
                        onBack = {
                            productKey = null
                        },
                        onOpenStore = { selected ->
                            productKey = null
                            storeName = selected
                        }
                    )
                }

                current.startsWith("store:") &&
                    selectedStore != null -> {
                    StoreDetail(
                        store = selectedStore,
                        products = snapshot.products,
                        onBack = {
                            storeName = null
                        },
                        onOpenProduct = { selected ->
                            storeName = null
                            productKey = selected
                        }
                    )
                }

                snapshot.observations.isEmpty() -> {
                    StorePricesEmptyState()
                }

                else -> {
                    when (
                        StoreTab.valueOf(
                            current.removePrefix("tab:")
                        )
                    ) {
                        StoreTab.PRODUCTS -> {
                            ProductGallery(
                                products = products,
                                onOpen = {
                                    productKey = it
                                }
                            )
                        }

                        StoreTab.STORES -> {
                            StoreGallery(
                                stores = stores,
                                onOpen = {
                                    storeName = it
                                }
                            )
                        }

                        StoreTab.WATCH -> {
                            PriceWatch(
                                moves = snapshot.moves
                            )
                        }
                    }
                }
            }
        }

        StoreMethodCard()
    }
}

@Composable
private fun StoreHero(
    productCount: Int,
    storeCount: Int,
    observationCount: Int,
    onDashboard: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.inverseSurface,
        contentColor = colors.inverseOnSurface
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement =
                Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment =
                    Alignment.CenterVertically
            ) {
                Text(
                    text = "STORE PRICES",
                    style =
                        MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.4.sp,
                    color = colors.inverseOnSurface.copy(
                        alpha = 0.68f
                    ),
                    modifier = Modifier.weight(1f)
                )

                StorePill(
                    text = "Dashboard",
                    dark = true,
                    onClick = onDashboard
                )
            }

            Text(
                text = "Compare prices you recorded",
                style =
                    MaterialTheme.typography.headlineSmall
            )

            Text(
                text =
                    "Confirmed receipts become private, local price observations.",
                style =
                    MaterialTheme.typography.bodyMedium,
                color = colors.inverseOnSurface.copy(
                    alpha = 0.82f
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(
                        rememberScrollState()
                    ),
                horizontalArrangement =
                    Arrangement.spacedBy(6.dp)
            ) {
                StorePill(
                    text = "$productCount products",
                    dark = true,
                    onClick = null
                )
                StorePill(
                    text = "$storeCount stores",
                    dark = true,
                    onClick = null
                )
                StorePill(
                    text =
                        "$observationCount observations",
                    dark = true,
                    onClick = null
                )
            }
        }
    }
}

@Composable
private fun RealDataNotice() {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = LowerPrice.copy(alpha = 0.12f),
        contentColor = colors.onSurface
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement =
                Arrangement.spacedBy(10.dp),
            verticalAlignment =
                Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(LowerPrice)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement =
                    Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Your recorded prices",
                    style =
                        MaterialTheme.typography.titleSmall
                )
                Text(
                    text =
                        "Only confirmed receipt observations stored on this device are shown.",
                    style =
                        MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StorePricesEmptyState() {
    TipidEmptyState(
        title = "No price observations yet",
        message =
            "Import and confirm a priced receipt. Tipid will normalize each item by quantity and show it here.",
        actionLabel = null,
        onActionClick = null
    )
}

@Composable
private fun StoreTabRail(
    selected: StoreTab,
    onSelect: (StoreTab) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.surfaceContainer)
            .padding(4.dp),
        horizontalArrangement =
            Arrangement.spacedBy(4.dp)
    ) {
        StoreTab.entries.forEach { option ->
            val active = option == selected

            val container by animateColorAsState(
                targetValue =
                    if (active) {
                        colors.onBackground
                    } else {
                        Color.Transparent
                    },
                animationSpec = tween(180),
                label = "storeTabContainer"
            )

            val content by animateColorAsState(
                targetValue =
                    if (active) {
                        colors.background
                    } else {
                        colors.onSurface
                    },
                animationSpec = tween(180),
                label = "storeTabContent"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(container)
                    .selectable(
                        selected = active,
                        role = Role.Tab,
                        onClick = {
                            onSelect(option)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option.label,
                    style =
                        MaterialTheme.typography.labelLarge,
                    color = content,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ProductGallery(
    products: List<StorePriceProduct>,
    onOpen: (String) -> Unit
) {
    Column(
        verticalArrangement =
            Arrangement.spacedBy(12.dp)
    ) {
        StoreHeading(
            eyebrow = "Products",
            title = "Lowest unit price first",
            supporting =
                "Tap a product to compare every recorded store and purchase."
        )

        if (products.isEmpty()) {
            StoreNoMatch(
                text = "No recorded products match this search."
            )
        } else {
            products.forEach { product ->
                ProductCard(
                    product = product,
                    onClick = {
                        onOpen(product.key)
                    }
                )
            }
        }
    }
}

@Composable
private fun ProductCard(
    product: StorePriceProduct,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(
                role = Role.Button,
                onClick = onClick
            ),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(
            1.dp,
            colors.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement =
                Arrangement.spacedBy(12.dp),
            verticalAlignment =
                Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(
                        LowerPrice.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = product.observations.size
                        .toString(),
                    style =
                        MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement =
                    Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = product.name,
                    style =
                        MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text =
                        "Lowest at ${product.lowest.storeName}",
                    style =
                        MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text =
                        "${product.observations.size} observations \u00B7 ${product.spreadPercent}% spread",
                    style =
                        MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }

            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = formatUnitPrice(
                        product.lowest
                    ),
                    style =
                        MaterialTheme.typography.labelLarge,
                    color = colors.onSurface
                )
                Text(
                    text = "Lowest",
                    style =
                        MaterialTheme.typography.labelSmall,
                    color = LowerPrice
                )
            }
        }
    }
}

@Composable
private fun ProductDetail(
    product: StorePriceProduct,
    onBack: () -> Unit,
    onOpenStore: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val saving =
        product.highest.unitPrice -
            product.lowest.unitPrice
    val previous = product.previousForLatest

    Column(
        verticalArrangement =
            Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement =
                    Arrangement.spacedBy(2.dp)
            ) {
                TipidEyebrow(text = "Product")
                Text(
                    text = product.name,
                    style =
                        MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface
                )
            }

            StorePill(
                text = "\u2190 Products",
                dark = false,
                onClick = onBack
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.inverseSurface,
            contentColor = colors.inverseOnSurface
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement =
                    Arrangement.spacedBy(10.dp)
            ) {
                TipidEyebrow(
                    text =
                        "Best recorded price \u00B7 per ${product.unit}"
                )
                Text(
                    text = formatUnitPrice(
                        product.lowest
                    ),
                    style =
                        MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = product.lowest.storeName,
                    style =
                        MaterialTheme.typography.titleMedium
                )

                StoreMetricStrip(
                    metrics = listOf(
                        product.observations.size.toString() to
                            "observations",
                        product.spreadPercent.toString() + "%" to
                            "spread",
                        formatRawMoney(
                            product.lowest.currency,
                            product.historicalMinimum
                        ) to "historical min"
                    )
                )
            }
        }

        previous?.let {
            PriceMovementCard(
                product = product,
                previous = it
            )
        }

        StoreHeading(
            eyebrow =
                "${product.observations.size} recorded prices",
            title = "Every observation",
            supporting =
                "Unit price is pack price divided by receipt quantity."
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(
                1.dp,
                colors.outlineVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = 14.dp
                )
            ) {
                product.sortedByPrice.forEachIndexed {
                        index,
                        observation ->
                    ObservationRow(
                        observation = observation,
                        isLowest = index == 0,
                        onClick = {
                            onOpenStore(
                                observation.storeName
                            )
                        }
                    )

                    if (
                        index <
                        product.sortedByPrice.lastIndex
                    ) {
                        HorizontalDivider(
                            color = colors.outlineVariant
                        )
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = LowerPrice.copy(alpha = 0.12f)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement =
                    Arrangement.spacedBy(4.dp)
            ) {
                TipidEyebrow(text = "Best move")
                Text(
                    text =
                        "Buy at ${product.lowest.storeName}",
                    style =
                        MaterialTheme.typography.titleMedium
                )
                Text(
                    text =
                        "The recorded difference is ${formatRawMoney(product.lowest.currency, saving)} per ${product.unit}.",
                    style =
                        MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PriceMovementCard(
    product: StorePriceProduct,
    previous: StorePriceObservation
) {
    val colors = MaterialTheme.colorScheme
    val latest = product.latest
    val difference =
        latest.unitPrice - previous.unitPrice
    val down = difference < 0.0
    val tone = if (down) LowerPrice else HigherPrice

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainer
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement =
                Arrangement.spacedBy(10.dp),
            verticalAlignment =
                Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement =
                    Arrangement.spacedBy(2.dp)
            ) {
                TipidEyebrow(text = "Latest movement")
                Text(
                    text =
                        "${formatRawMoney(previous.currency, previous.unitPrice)} \u2192 ${formatRawMoney(latest.currency, latest.unitPrice)}",
                    style =
                        MaterialTheme.typography.titleMedium
                )
                Text(
                    text =
                        "${latest.storeName} \u00B7 ${formatObservationDate(latest.observedAtEpochDay)}",
                    style =
                        MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }

            Text(
                text =
                    (if (down) "\u2193 " else "\u2191 ") +
                        formatRawMoney(
                            latest.currency,
                            abs(difference)
                        ),
                style =
                    MaterialTheme.typography.labelLarge,
                color = tone
            )
        }
    }
}

@Composable
private fun ObservationRow(
    observation: StorePriceObservation,
    isLowest: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Button,
                onClick = onClick
            )
            .padding(vertical = 11.dp),
        horizontalArrangement =
            Arrangement.spacedBy(10.dp),
        verticalAlignment =
            Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(
                    if (isLowest) {
                        LowerPrice
                    } else {
                        colors.outline
                    }
                )
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement =
                Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = observation.storeName,
                style =
                    MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text =
                    "${formatQuantity(observation.packQuantity)} ${observation.unit} \u00B7 ${formatRawMoney(observation.currency, observation.packPrice)} \u00B7 ${formatObservationDate(observation.observedAtEpochDay)}",
                style =
                    MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Column(
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = formatUnitPrice(observation),
                style =
                    MaterialTheme.typography.labelLarge
            )
            Text(
                text =
                    if (isLowest) {
                        "Lowest"
                    } else {
                        "Recorded"
                    },
                style =
                    MaterialTheme.typography.labelSmall,
                color =
                    if (isLowest) {
                        LowerPrice
                    } else {
                        colors.onSurfaceVariant
                    }
            )
        }
    }
}

@Composable
private fun StoreGallery(
    stores: List<StorePriceShop>,
    onOpen: (String) -> Unit
) {
    Column(
        verticalArrangement =
            Arrangement.spacedBy(12.dp)
    ) {
        StoreHeading(
            eyebrow = "Stores",
            title = "How each store compares",
            supporting =
                "Based only on products and receipts you recorded."
        )

        if (stores.isEmpty()) {
            StoreNoMatch(
                text = "No recorded stores match this search."
            )
        } else {
            stores.forEach { store ->
                StoreCard(
                    store = store,
                    onClick = {
                        onOpen(store.name)
                    }
                )
            }
        }
    }
}

@Composable
private fun StoreCard(
    store: StorePriceShop,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(
                role = Role.Button,
                onClick = onClick
            ),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(
            1.dp,
            colors.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement =
                Arrangement.spacedBy(12.dp),
            verticalAlignment =
                Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .background(
                        colors.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = store.observations.size
                        .toString(),
                    style =
                        MaterialTheme.typography.titleMedium
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement =
                    Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = store.name,
                    style =
                        MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text =
                        "${store.observations.map { it.productKey }.distinct().size} products \u00B7 lowest on ${store.cheapestProductCount}",
                    style =
                        MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }

            Text(
                text =
                    if (
                        store.averagePercentAboveLowest <= 0
                    ) {
                        "Lowest avg"
                    } else {
                        "+${store.averagePercentAboveLowest}% avg"
                    },
                style =
                    MaterialTheme.typography.labelLarge,
                color =
                    if (
                        store.averagePercentAboveLowest <= 5
                    ) {
                        LowerPrice
                    } else {
                        colors.onSurface
                    }
            )
        }
    }
}

@Composable
private fun StoreDetail(
    store: StorePriceShop,
    products: List<StorePriceProduct>,
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val latestByProduct = store.observations
        .groupBy {
            it.productKey + "|" + it.unit
        }
        .mapNotNull { (key, rows) ->
            val product = products.firstOrNull {
                it.key == key
            } ?: return@mapNotNull null

            val observation =
                rows.maxByOrNull {
                    it.observedAtEpochDay
                } ?: return@mapNotNull null

            product to observation
        }
        .sortedBy {
            it.first.name.lowercase(Locale.US)
        }

    Column(
        verticalArrangement =
            Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement =
                    Arrangement.spacedBy(2.dp)
            ) {
                TipidEyebrow(text = "Store")
                Text(
                    text = store.name,
                    style =
                        MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            StorePill(
                text = "\u2190 Stores",
                dark = false,
                onClick = onBack
            )
        }

        StoreMetricStrip(
            metrics = listOf(
                latestByProduct.size.toString() to
                    "products",
                store.observations.size.toString() to
                    "observations",
                store.cheapestProductCount.toString() to
                    "lowest on"
            )
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(
                1.dp,
                colors.outlineVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = 14.dp
                )
            ) {
                latestByProduct.forEachIndexed {
                        index,
                        pair ->
                    val product = pair.first
                    val observation = pair.second

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                role = Role.Button
                            ) {
                                onOpenProduct(product.key)
                            }
                            .padding(vertical = 11.dp),
                        horizontalArrangement =
                            Arrangement.spacedBy(10.dp),
                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = product.name,
                                style =
                                    MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text =
                                    "${formatQuantity(observation.packQuantity)} ${observation.unit} \u00B7 ${formatObservationDate(observation.observedAtEpochDay)}",
                                style =
                                    MaterialTheme.typography.bodySmall,
                                color =
                                    colors.onSurfaceVariant
                            )
                        }

                        Text(
                            text =
                                formatUnitPrice(observation),
                            style =
                                MaterialTheme.typography.labelLarge
                        )
                    }

                    if (
                        index <
                        latestByProduct.lastIndex
                    ) {
                        HorizontalDivider(
                            color = colors.outlineVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PriceWatch(
    moves: List<StorePriceMove>
) {
    val colors = MaterialTheme.colorScheme

    Column(
        verticalArrangement =
            Arrangement.spacedBy(12.dp)
    ) {
        StoreHeading(
            eyebrow = "Price watch",
            title = "Recent recorded changes",
            supporting =
                "A change appears after the same product is recorded twice at one store."
        )

        if (moves.isEmpty()) {
            StoreNoMatch(
                text =
                    "Record the same product at the same store again to see price movement."
            )
        } else {
            moves.forEach { move ->
                val down = move.current < move.previous
                val tone =
                    if (down) {
                        LowerPrice
                    } else {
                        HigherPrice
                    }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape =
                        MaterialTheme.shapes.large,
                    color = colors.surface,
                    border = BorderStroke(
                        1.dp,
                        colors.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement =
                            Arrangement.spacedBy(12.dp),
                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {
                        Column(
                            modifier =
                                Modifier.weight(1f),
                            verticalArrangement =
                                Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = move.productName,
                                style =
                                    MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text =
                                    "${move.storeName} \u00B7 ${formatObservationDate(move.observedAtEpochDay)}",
                                style =
                                    MaterialTheme.typography.bodySmall,
                                color =
                                    colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow =
                                    TextOverflow.Ellipsis
                            )
                            Text(
                                text =
                                    "${formatPeso(move.previous)}/${move.unit} \u2192 ${formatPeso(move.current)}/${move.unit}",
                                style =
                                    MaterialTheme.typography.labelLarge
                            )
                        }

                        Text(
                            text =
                                (if (down) "\u2193 " else "\u2191 ") +
                                    "${abs(move.changePercent)}%",
                            style =
                                MaterialTheme.typography.labelLarge,
                            color = tone,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    tone.copy(alpha = 0.12f)
                                )
                                .padding(
                                    horizontal = 10.dp,
                                    vertical = 6.dp
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreNoMatch(
    text: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color =
            MaterialTheme.colorScheme.surfaceContainer
    ) {
        Text(
            text = text,
            style =
                MaterialTheme.typography.bodyMedium,
            color =
                MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun StoreMethodCard() {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement =
                Arrangement.spacedBy(8.dp)
        ) {
            TipidEyebrow(
                text = "How prices are compared"
            )

            listOf(
                "Receipt line price divided by quantity",
                "Compared within the same product and unit",
                "Every observation keeps its store and purchase date"
            ).forEach { line ->
                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(10.dp),
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                colors.onBackground
                            )
                    )
                    Text(
                        text = line,
                        style =
                            MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreHeading(
    eyebrow: String,
    title: String,
    supporting: String
) {
    Column(
        verticalArrangement =
            Arrangement.spacedBy(4.dp)
    ) {
        TipidEyebrow(text = eyebrow)
        Text(
            text = title,
            style =
                MaterialTheme.typography.titleLarge,
            color =
                MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = supporting,
            style =
                MaterialTheme.typography.bodyMedium,
            color =
                MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StoreMetricStrip(
    metrics: List<Pair<String, String>>
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        metrics.forEachIndexed { index, metric ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment =
                    Alignment.CenterHorizontally,
                verticalArrangement =
                    Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = metric.first,
                    style =
                        MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = metric.second,
                    style =
                        MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1
                )
            }

            if (index < metrics.lastIndex) {
                Box(
                    modifier = Modifier
                        .size(
                            width = 1.dp,
                            height = 30.dp
                        )
                        .background(
                            colors.outlineVariant
                        )
                )
            }
        }
    }
}

@Composable
private fun StorePill(
    text: String,
    dark: Boolean,
    onClick: (() -> Unit)?
) {
    val colors = MaterialTheme.colorScheme
    val container =
        if (dark) {
            colors.inverseOnSurface.copy(alpha = 0.12f)
        } else {
            colors.surfaceContainer
        }
    val content =
        if (dark) {
            colors.inverseOnSurface
        } else {
            colors.onSurface
        }

    val base = Modifier
        .clip(CircleShape)
        .background(container)

    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = content,
        maxLines = 1,
        modifier =
            (
                if (onClick != null) {
                    base.clickable(
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    base
                }
            ).padding(
                horizontal = 11.dp,
                vertical = 6.dp
            )
    )
}

private fun formatUnitPrice(
    observation: StorePriceObservation
): String =
    formatRawMoney(
        observation.currency,
        observation.unitPrice
    ) + "/" + observation.unit

private fun formatRawMoney(
    currency: String,
    value: Double
): String {
    val number = String.format(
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

private fun formatPeso(
    value: Double
): String =
    "\u20B1" + String.format(
        Locale.US,
        "%,.2f",
        value
    )

private fun formatObservationDate(
    epochDay: Long
): String =
    LocalDate.ofEpochDay(epochDay).format(
        DateTimeFormatter.ofPattern(
            "d MMM yyyy",
            Locale.US
        )
    )

private fun formatQuantity(
    value: Double
): String =
    if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        java.math.BigDecimal.valueOf(value)
            .stripTrailingZeros()
            .toPlainString()
    }
