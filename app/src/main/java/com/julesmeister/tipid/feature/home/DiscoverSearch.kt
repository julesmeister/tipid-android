package com.julesmeister.tipid.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.icons.TipidIcons
import java.util.Locale

/** One search result shared by Dashboard, Community and Store Prices search. */
internal data class DiscoverSearchHit(
    val id: String,
    val group: String,
    val groupLabel: String,
    val title: String,
    val detail: String,
    val meta: String?,
    val accent: Color,
    val seed: Int,
    val score: Int
)

/**
 * Multi-word, case-insensitive ranking. Every word must match somewhere;
 * title prefix matches rank highest, then title words, then supporting text.
 * A blank query matches everything with a score of 1.
 */
internal object DiscoverSearch {

    fun tokens(query: String): List<String> =
        query.lowercase(Locale.US)
            .split(' ', ',', '\t', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    fun score(query: String, primary: String, secondary: List<String> = emptyList()): Int {
        val terms = tokens(query)
        if (terms.isEmpty()) return 1

        val head = primary.lowercase(Locale.US)
        val headWords = head.split(' ', '-', ',')
        val rest = secondary.map { it.lowercase(Locale.US) }

        var total = 0
        for (term in terms) {
            val points = when {
                head.startsWith(term) -> 6
                headWords.any { it.startsWith(term) } -> 5
                head.contains(term) -> 4
                rest.any { field -> field.split(' ', ',').any { it.startsWith(term) } } -> 2
                rest.any { it.contains(term) } -> 1
                else -> 0
            }
            if (points == 0) return 0
            total += points
        }
        return total
    }
}

@Composable
internal fun DiscoverSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = if (focused) colors.onBackground.copy(alpha = 0.35f) else colors.outlineVariant,
        animationSpec = tween(180),
        label = "discoverSearchBorder"
    )
    val container by animateColorAsState(
        targetValue = if (focused) colors.surface else colors.surfaceContainer,
        animationSpec = tween(180),
        label = "discoverSearchContainer"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(CircleShape)
            .background(container)
            .border(1.dp, borderColor, CircleShape)
            .padding(start = 16.dp, end = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = TipidIcons.Search,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.onBackground),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focused = it.isFocused }
            )
        }

        AnimatedVisibility(
            visible = query.isNotEmpty(),
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120))
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = "Clear search") {
                        onQueryChange("")
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "\u00D7",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun DiscoverSearchSuggestions(
    label: String,
    suggestions: List<String>,
    onPick: (String) -> Unit
) {
    if (suggestions.isEmpty()) return
    val colors = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TipidEyebrow(text = label)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            suggestions.forEach { suggestion ->
                Text(
                    text = suggestion,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.surfaceContainer)
                        .clickable(role = Role.Button) { onPick(suggestion) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
internal fun DiscoverSearchSummary(
    query: String,
    parts: List<String>,
    onClear: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            TipidEyebrow(text = "Results for \u201C" + query.trim() + "\u201D")
            Text(
                text = parts.joinToString(" \u00B7 "),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface
            )
        }
        Text(
            text = "Clear",
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurface,
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.surfaceContainer)
                .clickable(role = Role.Button, onClick = onClear)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
internal fun DiscoverSearchResults(
    query: String,
    hits: List<DiscoverSearchHit>,
    emptyHint: String,
    onOpen: (DiscoverSearchHit) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val sorted = hits.sortedByDescending { it.score }
    val groups = sorted.groupBy { it.groupLabel }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (sorted.size == 1) "1 result" else "${sorted.size} results",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "\u201C" + query.trim() + "\u201D",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (sorted.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TipidEyebrow(text = "No matches")
                    Text(
                        text = "Nothing matches \u201C" + query.trim() + "\u201D.",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface
                    )
                    Text(
                        text = emptyHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        groups.forEach { (label, groupHits) ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(groupHits.first().accent)
                    )
                    TipidEyebrow(text = label, modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = groupHits.size.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface
                        )
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                        groupHits.forEachIndexed { index, hit ->
                            SearchResultRow(hit = hit, query = query, onClick = { onOpen(hit) })
                            if (index < groupHits.lastIndex) {
                                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    hit: DiscoverSearchHit,
    query: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(MaterialTheme.shapes.medium)
        ) {
            TipidArtwork(modifier = Modifier.fillMaxSize(), seed = hit.seed)
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = highlighted(hit.title, query, colors.primary),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = highlighted(hit.detail, query, colors.primary),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!hit.meta.isNullOrBlank()) {
            Text(
                text = hit.meta,
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
                maxLines = 1
            )
        }

        Icon(
            imageVector = TipidIcons.ChevronRight,
            contentDescription = null,
            tint = colors.outline,
            modifier = Modifier.size(14.dp)
        )
    }
}

private fun highlighted(text: String, query: String, accent: Color): AnnotatedString {
    val terms = DiscoverSearch.tokens(query)
    val lower = text.lowercase(Locale.US)
    val marks = BooleanArray(text.length)

    terms.forEach { term ->
        var start = lower.indexOf(term)
        while (start >= 0) {
            val end = minOf(text.length, start + term.length)
            for (index in start until end) {
                marks[index] = true
            }
            start = lower.indexOf(term, start + term.length)
        }
    }

    return buildAnnotatedString {
        text.forEachIndexed { index, character ->
            if (marks[index]) {
                withStyle(
                    SpanStyle(
                        fontWeight = FontWeight.SemiBold,
                        background = accent.copy(alpha = 0.16f)
                    )
                ) {
                    append(character)
                }
            } else {
                append(character)
            }
        }
    }
}
