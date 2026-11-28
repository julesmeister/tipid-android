package com.julesmeister.tipid.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.icons.TipidIcons

@Composable
fun TipidHeaderGallery(modifier: Modifier = Modifier) {
    val months = listOf("November 2026", "December 2026", "January 2027")
    var month by remember { mutableIntStateOf(0) }
    var direction by remember { mutableIntStateOf(1) }
    var menuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        TipidScreenHeader(
            eyebrow = "Pantry",
            title = "What you have",
            supporting = "24 items \u00B7 3 expiring this week",
            actions = {
                TipidHeaderPill(text = "Edit", onClick = {}, emphasized = false)
                TipidHeaderMenuButton(expanded = menuOpen, onClick = { menuOpen = !menuOpen })
            }
        )

        TipidContextHeader(
            eyebrow = "Calendar",
            title = months[month],
            direction = direction,
            showReset = month != 0,
            onReset = {
                direction = -1
                month = 0
            },
            onPrevious = {
                direction = -1
                month = (month + months.size - 1) % months.size
            },
            onNext = {
                direction = 1
                month = (month + 1) % months.size
            }
        )

        TipidScreenHeader(
            eyebrow = "Grocery",
            title = "Shopping list",
            supporting = "5 still needed \u00B7 2 purchased",
            badge = { TipidListBadge(text = "3 new", tone = TipidListTone.Accent) },
            actions = { TipidHeaderPill(text = "Add item", onClick = {}, leadingIcon = TipidIcons.Add) }
        )

        TipidDetailHeader(
            eyebrow = "Purchase",
            title = "SM Supermarket",
            supporting = "27 Nov 2026",
            onBack = {},
            actions = { TipidHeaderIconButton(icon = TipidIcons.Receipt, description = "Receipt", onClick = {}) }
        )

        TipidSheetHeader(eyebrow = "Pantry", title = "New ingredient", onAction = {})

        TipidHeroHeader(
            eyebrow = "Discover",
            title = "Cook tonight",
            supporting = "Three recipes ready from what you have",
            seed = 3,
            trailing = { TipidListBadge(text = "Ready", tone = TipidListTone.Positive) }
        )

        TipidInverseHeader(
            label = "Known spend",
            value = "\u20B13,420.00",
            supporting = "14 receipts \u00B7 86 items",
            stats = listOf(
                "Last trip" to "27 Nov",
                "Top store" to "SM",
                "Avg receipt" to "\u20B1244"
            )
        )

        TipidScreenHeader(
            title = "Nested section",
            size = TipidHeaderSize.Small,
            supporting = "Small headers for sections inside a screen"
        )
    }
}

@Preview(name = "Phone", showBackground = true, widthDp = 360, heightDp = 1700)
@Composable
private fun TipidHeaderGalleryPhonePreview() {
    MaterialTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            TipidHeaderGallery(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            )
        }
    }
}

@Preview(name = "Narrow", showBackground = true, widthDp = 320, heightDp = 1800)
@Composable
private fun TipidHeaderGalleryNarrowPreview() {
    MaterialTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            TipidHeaderGallery(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            )
        }
    }
}

@Preview(name = "Tablet", showBackground = true, widthDp = 720, heightDp = 1500)
@Composable
private fun TipidHeaderGalleryTabletPreview() {
    MaterialTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            TipidHeaderGallery(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(32.dp)
            )
        }
    }
}
