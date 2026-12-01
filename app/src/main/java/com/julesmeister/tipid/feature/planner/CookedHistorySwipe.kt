package com.julesmeister.tipid.feature.planner

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay

/** Swipe left to remove a cooked meal from history. Same pill as Cook today and Purchase History. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CookedSwipeRow(id: String, onRemove: () -> Unit, content: @Composable () -> Unit) {
    key(id) {
        val haptics = LocalHapticFeedback.current
        val state = rememberSwipeToDismissBoxState(confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) { onRemove(); true } else false
        })
        val armed = state.targetValue == SwipeToDismissBoxValue.EndToStart
        val active = state.dismissDirection == SwipeToDismissBoxValue.EndToStart
        LaunchedEffect(armed) { if (armed) haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
        val corner by animateDpAsState(if (active) 18.dp else 0.dp, tween(160), label = "cookedSwipeCorner")
        SwipeToDismissBox(state = state, enableDismissFromStartToEnd = false,
            backgroundContent = { CookedSwipeBackground(armed = armed, active = active) }) {
            Box(modifier = Modifier.clip(RoundedCornerShape(corner)).background(MaterialTheme.colorScheme.surface)) { content() }
        }
    }
}

@Composable
private fun CookedSwipeBackground(armed: Boolean, active: Boolean) {
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (armed) colors.error else if (active) colors.errorContainer else Color.Transparent,
        tween(180), label = "cookedSwipeFill")
    val ink = if (armed) colors.onError else colors.onErrorContainer
    val iconScale by animateFloatAsState(if (armed) 1.12f else 0.86f, tween(180), label = "cookedSwipeIcon")
    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp).clip(RoundedCornerShape(18.dp))
        .background(fill).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterEnd) {
        if (active) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = if (armed) "Release to remove" else "Remove from history", style = MaterialTheme.typography.labelLarge, color = ink)
                    Text(text = "Rating kept", style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.75f))
                }
                Box(modifier = Modifier.scale(iconScale).size(32.dp).clip(CircleShape).background(ink.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center) {
                    Text(text = "\u2715", style = MaterialTheme.typography.titleSmall, color = ink)
                }
            }
        }
    }
}

/** Dark undo bar after a cooked meal is removed. */
@Composable
internal fun CookedRemovedBar(model: CookedMealsViewModel) {
    val removed by model.removed.collectAsStateWithLifecycle()
    var shown by remember { mutableStateOf<RemovedCooked?>(null) }
    LaunchedEffect(removed) { if (removed != null) { shown = removed; delay(7_000L); model.dismissRemoved() } }
    AnimatedVisibility(visible = removed != null, enter = fadeIn(tween(180)) + expandVertically(tween(220)),
        exit = fadeOut(tween(140)) + shrinkVertically(tween(200))) {
        val last = shown
        if (last != null) {
            val colors = MaterialTheme.colorScheme
            Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                color = colors.inverseSurface, contentColor = colors.inverseOnSurface) {
                Row(modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(text = "Removed " + last.meal.recipeName, style = MaterialTheme.typography.titleSmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(text = "Rating kept. Pantry is not refilled.", style = MaterialTheme.typography.bodySmall,
                            color = colors.inverseOnSurface.copy(alpha = 0.75f))
                    }
                    TextButton(onClick = model::undoRemove) { Text(text = "Undo", color = colors.inversePrimary) }
                }
            }
        }
    }
}
