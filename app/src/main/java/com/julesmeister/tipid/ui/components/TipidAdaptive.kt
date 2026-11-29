package com.julesmeister.tipid.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Width classes follow the Material breakpoints: 600dp and 840dp. */
enum class TipidWidthClass { Compact, Medium, Expanded }

fun tipidWidthClassFor(width: Dp): TipidWidthClass = when {
    width >= 840.dp -> TipidWidthClass.Expanded
    width >= 600.dp -> TipidWidthClass.Medium
    else -> TipidWidthClass.Compact
}

/** Page columns: 1 on phones, 2 on tablet portrait, 3 on tablet landscape. */
fun tipidPageColumnsFor(width: Dp): Int = when (tipidWidthClassFor(width)) {
    TipidWidthClass.Compact -> 1
    TipidWidthClass.Medium -> 2
    TipidWidthClass.Expanded -> 3
}

/** Gallery columns: 2 on phones, 3 on tablet portrait, 4 on tablet landscape. */
fun tipidGridColumnsFor(width: Dp): Int = tipidPageColumnsFor(width) + 1

/** Screen side padding: 20dp on phones, wider on tablets. */
fun tipidGutterFor(width: Dp): Dp = when (tipidWidthClassFor(width)) {
    TipidWidthClass.Compact -> 20.dp
    TipidWidthClass.Medium -> 28.dp
    TipidWidthClass.Expanded -> 36.dp
}

@Composable
fun tipidScreenWidth(): Dp = LocalConfiguration.current.screenWidthDp.dp

@Immutable
class TipidColumnCard(val key: String, val content: @Composable () -> Unit)

/**
 * One card per entry. Phones stack them in order; tablets place them by the keys
 * returned from columnKeys(columns). Keys that are not present are skipped.
 */
@Composable
fun TipidAdaptiveColumns(
    cards: List<TipidColumnCard>,
    columnKeys: (Int) -> List<List<String>>,
    modifier: Modifier = Modifier,
    spacing: Dp = 16.dp,
    gutter: Dp = 16.dp
) {
    val columns = tipidPageColumnsFor(tipidScreenWidth())
    if (columns == 1) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            cards.forEach { card -> card.content() }
        }
        return
    }
    val byKey = cards.associateBy { it.key }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(gutter),
        verticalAlignment = Alignment.Top
    ) {
        columnKeys(columns).forEach { keys ->
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing)
            ) {
                keys.forEach { cardKey -> byKey[cardKey]?.content?.invoke() }
            }
        }
    }
}
