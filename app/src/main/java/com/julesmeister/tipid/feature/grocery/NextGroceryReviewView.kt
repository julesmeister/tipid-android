package com.julesmeister.tipid.feature.grocery

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.PantryItem
import kotlinx.coroutines.delay

/** One reversible move on the board. Undo restores the list item and Pantry rows exactly. */
data class ReviewMove(
    val key: String,
    val title: String,
    val amount: String,
    val label: String,
    val listItems: List<GroceryItem> = emptyList(),
    val pantryBefore: List<PantryItem> = emptyList(),
    val pantryCreated: String? = null
)

/** Two columns: To buy on the left, Already have on the right. Swipe right = I have it, swipe left = ran out. */
@Composable
internal fun NextGroceryReviewView(
    rows: List<GroceryReviewRow>,
    moved: List<ReviewMove>,
    lastMove: ReviewMove?,
    onEdit: (GroceryItem) -> Unit,
    onToPantry: (String) -> Unit,
    onToBuy: (String) -> Unit,
    onMoveBack: (ReviewMove) -> Unit,
    onRemove: (List<String>) -> Unit,
    onUndo: () -> Unit,
    onDismissUndo: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val toBuy = rows.filter { it.status == GroceryReviewStatus.NEEDED }
    val extra = rows.filter { it.status == GroceryReviewStatus.NOT_NEEDED }
    val have = rows.filter { it.status == GroceryReviewStatus.COVERED_BY_PANTRY }
    val ready = have.size + moved.size
    val total = ready + toBuy.size
    var confirmBulk by remember(extra.size) { mutableStateOf(false) }
    LaunchedEffect(confirmBulk) {
        if (confirmBulk) {
            delay(3_000L)
            confirmBulk = false
        }
    }
    LaunchedEffect(lastMove?.key) {
        if (lastMove != null) {
            delay(7_000L)
            onDismissUndo()
        }
    }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BoardHeader(ready, total, toBuy.size)
        lastMove?.let { UndoStrip(it.label, onUndo, onDismissUndo) }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BoardColumn("To buy", "Swipe \u2192 if you have it", toBuy.size + extra.size, colors.tertiary, Modifier.weight(1f)) {
                if (toBuy.isEmpty() && extra.isEmpty()) EmptyNote("Nothing left to buy \uD83C\uDF89")
                toBuy.forEach { row ->
                    key(row.item.id) {
                        BoardSwipe(toRight = true, label = "I have it \u2192", onMove = { onToPantry(row.item.id) }) {
                            BoardCard(
                                title = row.item.name, value = nextGroceryAmount(row.item.quantity, row.item.unit),
                                detail = "Meals need " + nextGroceryAmount(row.planNeed, row.item.unit) +
                                    (row.item.estimatedPrice?.let { " \u00B7 " + nextGroceryPeso(it) } ?: ""),
                                meals = row.meals, accent = colors.tertiary
                            ) { onEdit(row.item) }
                        }
                    }
                }
                if (extra.isNotEmpty()) {
                    Text("Not for this week", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 6.dp))
                    extra.forEach { row ->
                        key(row.item.id) {
                            BoardSwipe(toRight = true, label = "I have it \u2192", onMove = { onToPantry(row.item.id) }) {
                                BoardCard(
                                    title = row.item.name, value = nextGroceryAmount(row.item.quantity, row.item.unit),
                                    detail = "No meal this week uses it", meals = emptyList(),
                                    accent = colors.outline, muted = true
                                ) { onEdit(row.item) }
                            }
                        }
                    }
                    TextButton(onClick = {
                        if (confirmBulk) {
                            confirmBulk = false
                            onRemove(extra.map { it.item.id })
                        } else {
                            confirmBulk = true
                        }
                    }) {
                        Text(if (confirmBulk) "Tap again to remove " + extra.size else "Remove all " + extra.size,
                            color = colors.error)
                    }
                }
            }
            BoardColumn("Already have", "\u2190 Swipe if it ran out", ready, colors.primary, Modifier.weight(1f)) {
                if (have.isEmpty() && moved.isEmpty()) EmptyNote("Swipe items here when you have them")
                moved.forEach { move ->
                    key(move.key) {
                        BoardSwipe(toRight = false, label = "\u2190 Undo", onMove = { onMoveBack(move) }) {
                            BoardCard(title = move.title, value = move.amount, detail = "Just added to Pantry",
                                meals = emptyList(), accent = colors.primary, onClick = null)
                        }
                    }
                }
                have.forEach { row ->
                    key(row.item.id) {
                        BoardSwipe(toRight = false, label = "\u2190 Ran out", onMove = { onToBuy(row.item.id) }) {
                            BoardCard(
                                title = row.item.name, value = "Have " + nextGroceryAmount(row.pantryHas, row.item.unit),
                                detail = "Covers " + nextGroceryAmount(row.planNeed, row.item.unit),
                                meals = row.meals, accent = colors.primary
                            ) { onEdit(row.item) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardHeader(ready: Int, total: Int, left: Int) {
    val colors = MaterialTheme.colorScheme
    val done = total > 0 && left == 0
    val fill by animateColorAsState(if (done) colors.primaryContainer else colors.surfaceContainer, tween(300), label = "boardHeader")
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = fill) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(ready.toString(), style = MaterialTheme.typography.displaySmall)
                Text(" of " + total + " ready", style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 6.dp).weight(1f))
                Text(
                    if (done) "All set for the week \u2713" else left.toString() + " left to buy",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (done) colors.primary else colors.tertiary
                )
            }
            LinearProgressIndicator(
                progress = { if (total == 0) 0f else ready.toFloat() / total },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = colors.primary,
                trackColor = colors.tertiary.copy(alpha = 0.25f)
            )
        }
    }
}

@Composable
private fun BoardColumn(
    title: String, caption: String, count: Int, accent: Color, modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.clip(RoundedCornerShape(22.dp)).background(colors.surfaceContainerLow).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.padding(start = 6.dp, top = 4.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(accent))
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 8.dp).weight(1f))
            Text(count.toString(), style = MaterialTheme.typography.titleMedium, color = accent)
        }
        Text(caption, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp))
        content()
    }
}

@Composable
private fun BoardCard(
    title: String, value: String, detail: String, meals: List<String>, accent: Color,
    muted: Boolean = false, onClick: (() -> Unit)?
) {
    val colors = MaterialTheme.colorScheme
    val base = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
    Surface(
        modifier = if (onClick != null) base.clickable(onClick = onClick) else base,
        shape = RoundedCornerShape(16.dp),
        color = if (muted) colors.surfaceContainer else colors.surface
    ) {
        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape).background(accent))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    color = if (muted) colors.onSurfaceVariant else colors.onSurface)
                if (value.isNotEmpty()) Text(value, style = MaterialTheme.typography.labelLarge, color = accent)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2,
                    overflow = TextOverflow.Ellipsis)
                if (meals.isNotEmpty()) {
                    Text(meals.take(2).joinToString(" \u00B7 "), style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BoardSwipe(toRight: Boolean, label: String, onMove: () -> Unit, content: @Composable () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            val wanted = if (toRight) SwipeToDismissBoxValue.StartToEnd else SwipeToDismissBoxValue.EndToStart
            if (value == wanted) {
                onMove()
                true
            } else {
                false
            }
        }
    )
    val armed = state.targetValue != SwipeToDismissBoxValue.Settled
    LaunchedEffect(armed) { if (armed) haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = toRight,
        enableDismissFromEndToStart = !toRight,
        backgroundContent = { BoardSwipeBackground(toRight, state.dismissDirection != SwipeToDismissBoxValue.Settled, armed, label) }
    ) {
        content()
    }
}

@Composable
private fun BoardSwipeBackground(toRight: Boolean, active: Boolean, armed: Boolean, label: String) {
    val colors = MaterialTheme.colorScheme
    val target = when {
        !active -> Color.Transparent
        toRight -> if (armed) colors.primary else colors.primaryContainer
        else -> if (armed) colors.tertiary else colors.tertiaryContainer
    }
    val fill by animateColorAsState(target, tween(160), label = "boardSwipe")
    val ink = if (toRight) {
        if (armed) colors.onPrimary else colors.onPrimaryContainer
    } else {
        if (armed) colors.onTertiary else colors.onTertiaryContainer
    }
    Box(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(fill).padding(horizontal = 12.dp),
        contentAlignment = if (toRight) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        if (active) Text(label, style = MaterialTheme.typography.labelLarge, color = ink)
    }
}

@Composable
private fun EmptyNote(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 14.dp))
}

@Composable
private fun UndoStrip(label: String, onUndo: () -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        color = colors.inverseSurface, contentColor = colors.inverseOnSurface) {
        Row(modifier = Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            TextButton(onClick = onUndo) { Text("Undo", color = colors.inversePrimary) }
            TextButton(onClick = onDismiss) { Text("\u2715", color = colors.inverseOnSurface) }
        }
    }
}
