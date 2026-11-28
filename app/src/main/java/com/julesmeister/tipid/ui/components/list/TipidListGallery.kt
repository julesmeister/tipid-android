package com.julesmeister.tipid.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.icons.TipidIcons

@Composable
fun TipidListGallery(modifier: Modifier = Modifier) {
    var mode by remember { mutableStateOf(TipidListViewMode.Rows) }
    val recipes = listOf("Adobo", "Sinigang", "Tortang talong", "Pancit")

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        TipidMediaCard(
            eyebrow = "Featured",
            title = "Cook tonight",
            supporting = "Three recipes ready from what you have",
            seed = 3,
            badge = "Ready",
            badgeTone = TipidListTone.Positive
        )

        TipidSummaryStrip(
            emphasized = true,
            metrics = listOf("24" to "in pantry", "3" to "use soon", "\u20B1842" to "this week")
        )

        TipidStatGrid(
            stats = listOf(
                TipidStat("Spent", "\u20B13,420", "vs last month", trend = -0.12f),
                TipidStat("Receipts", "14", "this month", trend = 0.08f),
                TipidStat("Saved", "\u20B1610", "from Pantry", tone = TipidListTone.Positive),
                TipidStat("Waste", "2 items", "expired", tone = TipidListTone.Critical)
            )
        )

        TipidListFilterBar(
            options = listOf("All", "Produce", "Protein", "Dairy"),
            selected = "All",
            onSelect = {},
            counts = mapOf("All" to 24, "Produce" to 9)
        )

        TipidCollection(
            items = recipes,
            viewMode = mode,
            title = "Recipes",
            onViewModeChange = { mode = it },
            tile = { name ->
                TipidTileCard(
                    title = name,
                    supporting = "All ingredients ready",
                    value = "100%",
                    tone = TipidListTone.Positive,
                    badge = "Cook now",
                    leading = { TipidListThumbnail(seed = name.hashCode()) },
                    onClick = {}
                )
            },
            row = { name, showDivider, density ->
                TipidListItem(
                    title = name,
                    supporting = "4 servings \u00B7 30 min",
                    value = "100%",
                    valueSupporting = "coverage",
                    tone = TipidListTone.Positive,
                    leading = { TipidListRing(progress = 1f, tone = TipidListTone.Positive) },
                    trailing = { TipidListChevron() },
                    density = density,
                    showDivider = showDivider,
                    onClick = {}
                )
            }
        )

        TipidListGroup(
            title = "Use soon",
            count = 3,
            subtitle = "Sorted by nearest expiry",
            collapsible = true
        ) {
            TipidListItem(
                title = "Chicken thigh",
                supporting = "1 kg \u00B7 SM Supermarket",
                value = "Today",
                valueSupporting = "expires",
                tone = TipidListTone.Critical,
                accent = TipidListTone.Critical,
                leading = { TipidListIcon(icon = TipidIcons.Pantry, tone = TipidListTone.Critical) },
                trailing = { TipidListChevron() },
                onClick = {}
            )
            TipidListItem(
                title = "Tomatoes",
                supporting = "6 pcs",
                value = "2 days",
                tone = TipidListTone.Warning,
                accent = TipidListTone.Warning,
                leading = { TipidListDot(tone = TipidListTone.Warning) },
                onClick = {}
            )
            TipidListExpandableItem(
                title = "Rice",
                supporting = "5 kg \u00B7 tap for usage",
                value = "Fresh",
                tone = TipidListTone.Positive,
                leading = { TipidListThumbnail(seed = 7) },
                showDivider = false
            ) {
                Text("Adobo \u00B7 500 g used", style = MaterialTheme.typography.bodySmall)
                Text("Sinigang \u00B7 300 g used", style = MaterialTheme.typography.bodySmall)
            }
        }

        TipidListGroup(title = "Grocery", count = 2, surface = TipidListSurface.Filled) {
            TipidListItem(
                title = "Eggs",
                supporting = "12 pcs \u00B7 for Tortang talong",
                value = "~\u20B198",
                density = TipidListDensity.Compact,
                leading = { TipidListCheck(checked = false, onCheckedChange = {}) }
            )
            TipidListItem(
                title = "Soy sauce",
                supporting = "1 bottle",
                value = "~\u20B145",
                density = TipidListDensity.Compact,
                leading = { TipidListCheck(checked = true, onCheckedChange = {}) },
                showDivider = false
            )
        }

        TipidListGroup(title = "Household") {
            TipidListItem(
                title = "The Lee kitchen",
                supporting = "4 members",
                leading = { TipidListAvatar(name = "Lee Kitchen", tinted = true) },
                trailing = { TipidAvatarStack(names = listOf("Jules Lee", "Ana Cruz", "Ben Tan", "Cy Go", "Di Uy")) }
            )
            TipidListItem(title = "Remove member", destructive = true, showDivider = false, onClick = {})
        }

        TipidListGroup(title = "Receipt") {
            TipidListKeyValue(label = "Subtotal", value = "\u20B11,180.00")
            TipidListKeyValue(label = "Discount", value = "-\u20B145.00", tone = TipidListTone.Positive)
            TipidListKeyValue(label = "Total", value = "\u20B11,135.00", emphasized = true, showDivider = false)
        }

        TipidListGroup(title = "Budget") {
            TipidListProgressItem(title = "Groceries", supporting = "\u20B12,100 of \u20B13,000", value = "70%", progress = 0.7f)
            TipidListProgressItem(
                title = "Eating out",
                supporting = "\u20B1950 of \u20B11,000",
                value = "95%",
                progress = 0.95f,
                tone = TipidListTone.Critical,
                showDivider = false
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(TipidListDefaults.GroupGap)) {
            TipidListSectionHeader(title = "Recent receipts")
            TipidListCarousel(items = listOf("SM", "Puregold", "Robinsons")) { store ->
                TipidMediaCard(title = store, eyebrow = "Nov 27", supporting = "14 items \u00B7 \u20B11,284", height = 132.dp)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(TipidListDefaults.GroupGap)) {
            TipidListDateDivider(label = "Today", trailing = "3 meals")
            TipidTimelineItem(time = "Breakfast", title = "Champorado", supporting = "Ready to cook", isFirst = true)
            TipidTimelineItem(time = "Lunch", title = "Chicken adobo", supporting = "1 ingredient missing", tone = TipidListTone.Warning)
            TipidTimelineItem(time = "Dinner", title = "Sinigang", supporting = "Not planned yet", isLast = true)
        }

        TipidListSkeleton(rows = 2)

        TipidListEmpty(
            title = "Nothing here yet",
            message = "Items you add will show up in this list.",
            actionLabel = "Add item",
            onAction = {},
            illustrationSeed = 2
        )
    }
}

@Preview(showBackground = true, heightDp = 3200)
@Composable
private fun TipidListGalleryPreview() {
    MaterialTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            TipidListGallery(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            )
        }
    }
}
