package com.julesmeister.tipid.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEyebrow
import java.util.Locale
import kotlin.math.roundToInt

/*
 * Presentation-only Store Prices prototype.
 *
 * Every store, product and price below is synthetic demo content. Nothing here
 * is a real price observation or backend result. Replace StoreDemoData with the
 * GraphQL-backed price observation source when that contract exists.
 */

private val LowerPrice = Color(0xFF78966D)
private val StoreAccent = Color(0xFFB89B61)

private enum class StoreTab(val label: String) {
    PRODUCTS("Products"),
    STORES("Stores"),
    WATCH("Price watch")
}

private data class DemoStore(
    val id: String,
    val name: String,
    val area: String,
    val accent: Color,
    val seed: Int
)

private data class DemoObservation(
    val storeId: String,
    val packLabel: String,
    val packPrice: Double,
    val baseQuantity: Double,
    val checked: String
) {
    val unitPrice: Double
        get() = packPrice / baseQuantity
}

private data class DemoProduct(
    val id: String,
    val name: String,
    val category: String,
    val baseUnit: String,
    val seed: Int,
    val observations: List<DemoObservation>
) {
    val sorted: List<DemoObservation>
        get() = observations.sortedBy { it.unitPrice }

    val lowest: DemoObservation
        get() = sorted.first()

    val highest: DemoObservation
        get() = sorted.last()

    val spreadPercent: Int
        get() = (((highest.unitPrice - lowest.unitPrice) / lowest.unitPrice) * 100.0).roundToInt()

    fun percentAboveLowest(observation: DemoObservation): Int =
        (((observation.unitPrice - lowest.unitPrice) / lowest.unitPrice) * 100.0).roundToInt()
}

private data class DemoPriceMove(
    val id: String,
    val productName: String,
    val storeName: String,
    val baseUnit: String,
    val previous: Double,
    val current: Double,
    val checked: String,
    val seed: Int
) {
    val changePercent: Int
        get() = (((current - previous) / previous) * 100.0).roundToInt()
}

private object StoreDemoData {

    val stores = listOf(
        DemoStore("north", "Demo Supermarket North", "Mall-based supermarket", Color(0xFF78966D), 301),
        DemoStore("central", "Demo Market Central", "Neighborhood grocery", Color(0xFF7892AA), 317),
        DemoStore("east", "Demo Grocery East", "Warehouse-style store", Color(0xFFB87968), 333),
        DemoStore("wet", "Demo Wet Market", "Public market stalls", Color(0xFFB89B61), 349)
    )

    val products = listOf(
        DemoProduct(
            id = "rice", name = "Rice", category = "Pantry", baseUnit = "kg", seed = 401,
            observations = listOf(
                DemoObservation("north", "5 kg bag", 310.0, 5.0, "25 Nov"),
                DemoObservation("central", "2 kg bag", 118.0, 2.0, "26 Nov"),
                DemoObservation("east", "10 kg sack", 560.0, 10.0, "24 Nov"),
                DemoObservation("wet", "1 kg loose", 55.0, 1.0, "26 Nov")
            )
        ),
        DemoProduct(
            id = "eggs", name = "Eggs", category = "Protein", baseUnit = "pc", seed = 417,
            observations = listOf(
                DemoObservation("north", "Tray of 30", 255.0, 30.0, "25 Nov"),
                DemoObservation("central", "Pack of 12", 114.0, 12.0, "26 Nov"),
                DemoObservation("east", "Tray of 30", 246.0, 30.0, "24 Nov"),
                DemoObservation("wet", "Dozen loose", 108.0, 12.0, "26 Nov")
            )
        ),
        DemoProduct(
            id = "chicken", name = "Chicken thighs", category = "Protein", baseUnit = "kg", seed = 433,
            observations = listOf(
                DemoObservation("north", "1 kg tray", 285.0, 1.0, "25 Nov"),
                DemoObservation("central", "500 g tray", 155.0, 0.5, "26 Nov"),
                DemoObservation("east", "1 kg tray", 270.0, 1.0, "24 Nov"),
                DemoObservation("wet", "1 kg per weight", 240.0, 1.0, "26 Nov")
            )
        ),
        DemoProduct(
            id = "oil", name = "Cooking oil", category = "Pantry", baseUnit = "L", seed = 449,
            observations = listOf(
                DemoObservation("north", "1 L bottle", 128.0, 1.0, "25 Nov"),
                DemoObservation("central", "2 L bottle", 238.0, 2.0, "26 Nov"),
                DemoObservation("east", "500 mL bottle", 72.0, 0.5, "24 Nov")
            )
        ),
        DemoProduct(
            id = "tomatoes", name = "Tomatoes", category = "Produce", baseUnit = "kg", seed = 465,
            observations = listOf(
                DemoObservation("north", "500 g pack", 65.0, 0.5, "25 Nov"),
                DemoObservation("central", "1 kg loose", 110.0, 1.0, "26 Nov"),
                DemoObservation("wet", "1 kg loose", 80.0, 1.0, "26 Nov")
            )
        ),
        DemoProduct(
            id = "soy", name = "Soy sauce", category = "Pantry", baseUnit = "L", seed = 481,
            observations = listOf(
                DemoObservation("north", "1 L bottle", 72.0, 1.0, "25 Nov"),
                DemoObservation("central", "385 mL bottle", 32.0, 0.385, "26 Nov"),
                DemoObservation("east", "1 L bottle", 68.0, 1.0, "24 Nov")
            )
        )
    )

    val moves = listOf(
        DemoPriceMove("m1", "Tomatoes", "Demo Wet Market", "kg", 95.0, 80.0, "26 Nov", 501),
        DemoPriceMove("m2", "Chicken thighs", "Demo Supermarket North", "kg", 270.0, 285.0, "25 Nov", 517),
        DemoPriceMove("m3", "Eggs", "Demo Grocery East", "pc", 8.6, 8.2, "24 Nov", 533),
        DemoPriceMove("m4", "Cooking oil", "Demo Market Central", "L", 112.0, 119.0, "26 Nov", 549)
    )

    val categories = listOf("All", "Produce", "Protein", "Pantry")

    fun store(id: String): DemoStore? = stores.firstOrNull { it.id == id }

    fun product(id: String): DemoProduct? = products.firstOrNull { it.id == id }

    fun productsAt(storeId: String): List<Pair<DemoProduct, DemoObservation>> =
        products.mapNotNull { product ->
            product.observations.firstOrNull { it.storeId == storeId }?.let { product to it }
        }

    fun cheapestCount(storeId: String): Int =
        products.count { it.lowest.storeId == storeId }

    fun averageAboveLowest(storeId: String): Int {
        val rows = productsAt(storeId)
        if (rows.isEmpty()) return 0
        return rows.map { (product, observation) -> product.percentAboveLowest(observation) }
            .average()
            .roundToInt()
    }
}

@Composable
internal fun DiscoverStorePricesView(onDashboard: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(StoreTab.PRODUCTS) }
    var productId by rememberSaveable { mutableStateOf<String?>(null) }
    var storeId by rememberSaveable { mutableStateOf<String?>(null) }
    var storeQuery by rememberSaveable { mutableStateOf("") }

    BackHandler(enabled = productId != null || storeId != null) {
        productId = null
        storeId = null
    }

    val page = when {
        productId != null -> "product:$productId"
        storeId != null -> "store:$storeId"
        else -> "tab:${tab.name}"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StoreHero(onDashboard = onDashboard)
        StoreDemoNotice()

        if (productId == null && storeId == null) {
            DiscoverSearchField(
                query = storeQuery,
                onQueryChange = { storeQuery = it },
                placeholder = "Search products, stores, \"under 100\", \"cheapest\""
            )

            if (storeQuery.isBlank()) {
                DiscoverSearchSuggestions(
                    label = "Try",
                    suggestions = StoreSearchSuggestions,
                    onPick = { storeQuery = it }
                )
                StoreTabRail(selected = tab, onSelect = { tab = it })
            } else {
                DiscoverSearchResults(
                    query = storeQuery,
                    hits = storeSearchHits(storeQuery),
                    emptyHint = "Try a product, a store, a category, or a price limit like \"under 100\".",
                    onOpen = { hit ->
                        when (hit.group) {
                            "PRODUCT" -> productId = hit.id
                            "STORE" -> storeId = hit.id
                            else -> {
                                tab = StoreTab.WATCH
                                storeQuery = ""
                            }
                        }
                    }
                )
            }
        }

        if (storeQuery.isBlank() || productId != null || storeId != null)
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                (fadeIn(tween(220, delayMillis = 50)) +
                    slideInHorizontally(tween(240)) { width -> width / 10 }) togetherWith
                    fadeOut(tween(120))
            },
            label = "storePricesPage"
        ) { current ->
            when {
                current.startsWith("product:") -> {
                    val product = StoreDemoData.product(current.removePrefix("product:"))
                    if (product != null) {
                        ProductDetail(
                            product = product,
                            onBack = { productId = null },
                            onOpenStore = { id ->
                                productId = null
                                storeId = id
                            }
                        )
                    }
                }

                current.startsWith("store:") -> {
                    val store = StoreDemoData.store(current.removePrefix("store:"))
                    if (store != null) {
                        StoreDetail(
                            store = store,
                            onBack = { storeId = null },
                            onOpenProduct = { id ->
                                storeId = null
                                productId = id
                            }
                        )
                    }
                }

                else -> when (StoreTab.valueOf(current.removePrefix("tab:"))) {
                    StoreTab.PRODUCTS -> ProductGallery(onOpen = { productId = it })
                    StoreTab.STORES -> StoreGallery(onOpen = { storeId = it })
                    StoreTab.WATCH -> PriceWatch()
                }
            }
        }

        StoreMethodCard()
    }
}

@Composable
private fun StoreHero(onDashboard: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.inverseSurface,
        contentColor = colors.inverseOnSurface
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "STORE PRICES",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.4.sp,
                    color = colors.inverseOnSurface.copy(alpha = 0.68f),
                    modifier = Modifier.weight(1f)
                )
                StorePill(text = "Dashboard", dark = true, onClick = onDashboard)
            }
            Text("Compare before you shop", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Unit prices across supermarkets, so a bigger pack is only a better deal when it really is.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inverseOnSurface.copy(alpha = 0.82f)
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StorePill(text = "${StoreDemoData.products.size} products", dark = true, onClick = null)
                StorePill(text = "${StoreDemoData.stores.size} stores", dark = true, onClick = null)
                StorePill(text = "Per kg, L or piece", dark = true, onClick = null)
            }
        }
    }
}

@Composable
private fun StoreDemoNotice() {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colors.tertiaryContainer,
        contentColor = colors.onTertiaryContainer
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(colors.tertiary))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Demo prices", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Synthetic stores and prices for UI testing. Not real price observations.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun StoreTabRail(selected: StoreTab, onSelect: (StoreTab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.surfaceContainer)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        StoreTab.entries.forEach { option ->
            val active = option == selected
            val container by animateColorAsState(
                targetValue = if (active) colors.onBackground else Color.Transparent,
                animationSpec = tween(180),
                label = "storeTabContainer"
            )
            val content by animateColorAsState(
                targetValue = if (active) colors.background else colors.onSurface,
                animationSpec = tween(180),
                label = "storeTabContent"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(container)
                    .selectable(selected = active, role = Role.Tab, onClick = { onSelect(option) }),
                contentAlignment = Alignment.Center
            ) {
                Text(option.label, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ProductGallery(onOpen: (String) -> Unit) {
    var category by rememberSaveable { mutableStateOf("All") }
    val visible = StoreDemoData.products.filter { category == "All" || it.category == category }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StoreHeading(
            eyebrow = "Products",
            title = "Lowest unit price first",
            supporting = "Tap a product to compare every pack size side by side."
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StoreDemoData.categories.forEach { option ->
                StoreChoicePill(
                    text = option,
                    selected = option == category,
                    onClick = { category = option }
                )
            }
        }

        visible.chunked(2).forEach { rowProducts ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                rowProducts.forEach { product ->
                    ProductCard(
                        product = product,
                        onClick = { onOpen(product.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowProducts.size == 1) {
                    Box(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ProductCard(product: DemoProduct, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val lowestStore = StoreDemoData.store(product.lowest.storeId)

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.25f)) {
                TipidArtwork(modifier = Modifier.fillMaxSize(), seed = product.seed)
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                    shape = CircleShape,
                    color = Color(0xFFF7F2E8),
                    contentColor = Color(0xFF27231E)
                ) {
                    Text(
                        text = "${product.spreadPercent}% apart",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TipidEyebrow(text = product.category)
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "From ${formatUnitPrice(product.lowest.unitPrice, product.baseUnit)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(7.dp).clip(CircleShape)
                            .background(lowestStore?.accent ?: LowerPrice)
                    )
                    Text(
                        text = lowestStore?.name ?: "Lowest store",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductDetail(
    product: DemoProduct,
    onBack: () -> Unit,
    onOpenStore: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val lowestStore = StoreDemoData.store(product.lowest.storeId)
    val highestStore = StoreDemoData.store(product.highest.storeId)
    val saving = product.highest.unitPrice - product.lowest.unitPrice

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Column {
                Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
                    TipidArtwork(modifier = Modifier.fillMaxSize(), seed = product.seed)
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFF7F2E8),
                        contentColor = Color(0xFF27231E),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onBack)
                    ) {
                        Text(
                            text = "\u2190 Products",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TipidEyebrow(text = "${product.category} \u00B7 per ${product.baseUnit}")
                    Text(product.name, style = MaterialTheme.typography.headlineSmall)
                    StoreMetricStrip(
                        metrics = listOf(
                            formatUnitPrice(product.lowest.unitPrice, product.baseUnit) to "lowest",
                            formatUnitPrice(product.highest.unitPrice, product.baseUnit) to "highest",
                            "${product.spreadPercent}%" to "spread"
                        )
                    )
                }
            }
        }

        StoreHeading(
            eyebrow = "Compared across ${product.observations.size} stores",
            title = "Normalized to one ${product.baseUnit}",
            supporting = "Pack price divided by pack quantity, lowest first."
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                product.sorted.forEachIndexed { index, observation ->
                    val store = StoreDemoData.store(observation.storeId)
                    ObservationRow(
                        storeName = store?.name ?: observation.storeId,
                        accent = store?.accent ?: StoreAccent,
                        observation = observation,
                        baseUnit = product.baseUnit,
                        isLowest = index == 0,
                        percentAbove = product.percentAboveLowest(observation),
                        share = (observation.unitPrice / product.highest.unitPrice).toFloat(),
                        onClick = { onOpenStore(observation.storeId) }
                    )
                    if (index < product.sorted.lastIndex) {
                        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = LowerPrice.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, LowerPrice.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TipidEyebrow(text = "Best move")
                Text(
                    text = "Buy at ${lowestStore?.name ?: "the lowest store"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                Text(
                    text = "Saves ${formatPeso(saving)} per ${product.baseUnit} compared with ${highestStore?.name ?: "the highest store"}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ObservationRow(
    storeName: String,
    accent: Color,
    observation: DemoObservation,
    baseUnit: String,
    isLowest: Boolean,
    percentAbove: Int,
    share: Float,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = storeName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${observation.packLabel} \u00B7 ${formatPeso(observation.packPrice)} \u00B7 ${observation.checked}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatUnitPrice(observation.unitPrice, baseUnit),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface
                )
                Text(
                    text = if (isLowest) "Lowest" else "+$percentAbove%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLowest) LowerPrice else colors.error
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(colors.surfaceContainerHigh)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(share.coerceIn(0.05f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(if (isLowest) LowerPrice else accent)
            )
        }
    }
}

@Composable
private fun StoreGallery(onOpen: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StoreHeading(
            eyebrow = "Stores",
            title = "How each store compares",
            supporting = "Average distance from the lowest unit price across tracked products."
        )
        StoreDemoData.stores
            .sortedBy { StoreDemoData.averageAboveLowest(it.id) }
            .forEach { store ->
                StoreCard(store = store, onClick = { onOpen(store.id) })
            }
    }
}

@Composable
private fun StoreCard(store: DemoStore, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val tracked = StoreDemoData.productsAt(store.id).size
    val cheapest = StoreDemoData.cheapestCount(store.id)
    val above = StoreDemoData.averageAboveLowest(store.id)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Row {
            Box(modifier = Modifier.width(96.dp).aspectRatio(0.82f)) {
                TipidArtwork(modifier = Modifier.fillMaxSize(), seed = store.seed)
            }
            Column(
                modifier = Modifier.weight(1f).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(store.accent))
                    TipidEyebrow(text = store.area, modifier = Modifier.weight(1f))
                }
                Text(
                    text = store.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (above <= 0) "At the lowest price on average" else "Avg +$above% above lowest",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (above <= 5) LowerPrice else colors.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StorePill(text = "$tracked tracked", dark = false, onClick = null)
                    StorePill(text = "Lowest on $cheapest", dark = false, onClick = null)
                }
            }
        }
    }
}

@Composable
private fun StoreDetail(
    store: DemoStore,
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val rows = StoreDemoData.productsAt(store.id)
    val above = StoreDemoData.averageAboveLowest(store.id)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Column {
                Box(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                    TipidArtwork(modifier = Modifier.fillMaxSize(), seed = store.seed)
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFF7F2E8),
                        contentColor = Color(0xFF27231E),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onBack)
                    ) {
                        Text(
                            text = "\u2190 Stores",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(store.accent))
                        TipidEyebrow(text = store.area)
                    }
                    Text(store.name, style = MaterialTheme.typography.headlineSmall)
                    StoreMetricStrip(
                        metrics = listOf(
                            "${rows.size}" to "tracked",
                            "${StoreDemoData.cheapestCount(store.id)}" to "lowest on",
                            (if (above <= 0) "0%" else "+$above%") to "avg vs lowest"
                        )
                    )
                }
            }
        }

        StoreHeading(
            eyebrow = "Prices here",
            title = "Products at this store",
            supporting = "Tap a product to see every store side by side."
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                rows.forEachIndexed { index, (product, observation) ->
                    val percent = product.percentAboveLowest(observation)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button, onClick = { onOpenProduct(product.id) })
                            .padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(40.dp).clip(MaterialTheme.shapes.medium)) {
                            TipidArtwork(modifier = Modifier.fillMaxSize(), seed = product.seed)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(product.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${observation.packLabel} \u00B7 ${formatPeso(observation.packPrice)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatUnitPrice(observation.unitPrice, product.baseUnit),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = if (percent <= 0) "Lowest" else "+$percent%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (percent <= 0) LowerPrice else colors.error
                            )
                        }
                    }
                    if (index < rows.lastIndex) {
                        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun PriceWatch() {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StoreHeading(
            eyebrow = "Price watch",
            title = "Recent price changes",
            supporting = "Per-unit movement since the previous check."
        )
        StoreDemoData.moves.forEach { move ->
            val down = move.current < move.previous
            val tone = if (down) LowerPrice else colors.error
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(52.dp).clip(MaterialTheme.shapes.medium)) {
                        TipidArtwork(modifier = Modifier.fillMaxSize(), seed = move.seed)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(move.productName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${move.storeName} \u00B7 ${move.checked}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatUnitPrice(move.previous, move.baseUnit)} \u2192 ${formatUnitPrice(move.current, move.baseUnit)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface
                        )
                    }
                    Text(
                        text = (if (down) "\u2193 " else "\u2191 ") + "${kotlin.math.abs(move.changePercent)}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = tone,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(tone.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TipidEyebrow(text = "How prices are compared")
            listOf(
                "Pack price divided by pack quantity",
                "Compared per kilogram, liter or piece",
                "Every price keeps the date it was checked"
            ).forEach { line ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(colors.onBackground))
                    Text(line, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                }
            }
        }
    }
}

@Composable
private fun StoreHeading(eyebrow: String, title: String, supporting: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TipidEyebrow(text = eyebrow)
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(
            text = supporting,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StoreMetricStrip(metrics: List<Pair<String, String>>) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        metrics.forEachIndexed { index, metric ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(metric.first, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    text = metric.second,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1
                )
            }
            if (index < metrics.lastIndex) {
                Box(Modifier.width(1.dp).height(30.dp).background(colors.outlineVariant))
            }
        }
    }
}

@Composable
private fun StoreChoicePill(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (selected) colors.onBackground else colors.surfaceContainer,
        animationSpec = tween(180),
        label = "storeChoiceContainer"
    )
    val content by animateColorAsState(
        targetValue = if (selected) colors.background else colors.onSurface,
        animationSpec = tween(180),
        label = "storeChoiceContent"
    )
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = content,
        maxLines = 1,
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun StorePill(text: String, dark: Boolean, onClick: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    val container = if (dark) colors.inverseOnSurface.copy(alpha = 0.12f) else colors.surfaceContainer
    val content = if (dark) colors.inverseOnSurface else colors.onSurface
    val base = Modifier.clip(CircleShape).background(container)
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = content,
        maxLines = 1,
        modifier = (if (onClick != null) base.clickable(role = Role.Button, onClick = onClick) else base)
            .padding(horizontal = 11.dp, vertical = 6.dp)
    )
}

private fun formatPeso(value: Double): String =
    "\u20B1" + String.format(Locale.US, "%,.2f", value)

private fun formatUnitPrice(value: Double, unit: String): String =
    formatPeso(value) + "/" + unit

private val StoreSearchSuggestions = listOf(
    "Rice",
    "Eggs",
    "Under 100",
    "Cheapest",
    "Wet market",
    "Pantry"
)

private fun storeSearchHits(query: String): List<DiscoverSearchHit> {
    val lowered = query.lowercase(Locale.US)
    val pricePattern = Regex("""(?:under|below|<)\s*(\d+(?:\.\d+)?)""")
    val maxPrice = pricePattern.find(lowered)?.groupValues?.get(1)?.toDoubleOrNull()
    val wantsCheapest = lowered.contains("cheapest") || lowered.contains("lowest")
    val textQuery = pricePattern.replace(lowered, " ")
        .replace("cheapest", " ")
        .replace("lowest", " ")
        .trim()

    val hits = mutableListOf<DiscoverSearchHit>()

    StoreDemoData.products.forEach { product ->
        if (maxPrice != null && product.lowest.unitPrice > maxPrice) return@forEach
        val storeNames = product.observations.map { observation ->
            StoreDemoData.store(observation.storeId)?.name.orEmpty() + " " + observation.packLabel
        }
        var score = DiscoverSearch.score(
            textQuery,
            product.name,
            listOf(product.category, product.baseUnit) + storeNames
        )
        if (score > 0) {
            if (wantsCheapest) {
                score += (1000.0 / (product.lowest.unitPrice + 1.0)).toInt()
            }
            val lowestStore = StoreDemoData.store(product.lowest.storeId)?.name ?: "Lowest store"
            hits.add(
                DiscoverSearchHit(
                    id = product.id,
                    group = "PRODUCT",
                    groupLabel = "Products",
                    title = product.name,
                    detail = "Lowest at " + lowestStore + " \u00B7 " + product.spreadPercent + "% apart",
                    meta = "From " + formatUnitPrice(product.lowest.unitPrice, product.baseUnit),
                    accent = LowerPrice,
                    seed = product.seed,
                    score = score
                )
            )
        }
    }

    if (maxPrice == null) {
        StoreDemoData.stores.forEach { shop ->
            val stocked = StoreDemoData.productsAt(shop.id).map { it.first.name }
            var score = DiscoverSearch.score(textQuery, shop.name, listOf(shop.area) + stocked)
            if (score > 0) {
                val above = StoreDemoData.averageAboveLowest(shop.id)
                if (wantsCheapest) {
                    score += (100 - above).coerceAtLeast(0)
                }
                hits.add(
                    DiscoverSearchHit(
                        id = shop.id,
                        group = "STORE",
                        groupLabel = "Stores",
                        title = shop.name,
                        detail = shop.area + " \u00B7 " + stocked.size + " tracked",
                        meta = if (above <= 0) "Lowest avg" else "Avg +$above%",
                        accent = shop.accent,
                        seed = shop.seed,
                        score = score
                    )
                )
            }
        }

        StoreDemoData.moves.forEach { move ->
            val down = move.current < move.previous
            val score = DiscoverSearch.score(
                textQuery,
                move.productName,
                listOf(move.storeName, move.checked, "price change", if (down) "drop" else "rise")
            )
            if (score > 0) {
                hits.add(
                    DiscoverSearchHit(
                        id = move.id,
                        group = "WATCH",
                        groupLabel = "Price watch",
                        title = move.productName,
                        detail = move.storeName + " \u00B7 " + move.checked,
                        meta = (if (down) "\u2193 " else "\u2191 ") + kotlin.math.abs(move.changePercent) + "%",
                        accent = StoreAccent,
                        seed = move.seed,
                        score = score
                    )
                )
            }
        }
    }

    return hits
}