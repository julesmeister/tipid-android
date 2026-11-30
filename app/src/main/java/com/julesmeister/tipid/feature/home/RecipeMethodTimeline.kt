package com.julesmeister.tipid.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidEyebrow

private val StepDone = Color(0xFF78966D)

/** Method as a connected timeline. Tap a step to check it off while cooking. */
@Composable
internal fun RecipeMethodTimeline(steps: List<String>, recipeId: String) {
    if (steps.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    var done by rememberSaveable(recipeId) { mutableStateOf(listOf<Int>()) }
    val nextIndex = steps.indices.firstOrNull { it !in done }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TipidEyebrow(text = "Method", modifier = Modifier.weight(1f))
            Text(
                text = done.size.toString() + " of " + steps.size + " done",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { done.size.toFloat() / steps.size },
            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
            color = StepDone,
            trackColor = colors.surfaceContainerHigh
        )
        Column {
            steps.forEachIndexed { index, step ->
                val isDone = index in done
                val isNext = index == nextIndex
                val last = index == steps.lastIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(role = Role.Checkbox) {
                            done = if (isDone) done - index else done + index
                        }
                ) {
                    Column(
                        modifier = Modifier.width(36.dp).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isDone -> StepDone
                                        isNext -> colors.onBackground
                                        else -> colors.surfaceContainer
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isDone) "\u2713" else (index + 1).toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isDone || isNext) colors.background else colors.onSurface
                            )
                        }
                        if (!last) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .weight(1f)
                                    .background(if (isDone) StepDone.copy(alpha = 0.5f) else colors.outlineVariant)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp, top = 4.dp, bottom = if (last) 4.dp else 18.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "STEP " + (index + 1),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isNext) colors.onBackground else colors.onSurfaceVariant
                        )
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isDone) colors.onSurfaceVariant else colors.onSurface,
                            textDecoration = if (isDone) TextDecoration.LineThrough else null
                        )
                    }
                }
            }
        }
        Text(
            text = "Tap a step to check it off.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
    }
}
