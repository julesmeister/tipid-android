package com.julesmeister.tipid.ui.add

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.icons.TipidIcons
import kotlinx.coroutines.launch

enum class TipidAddAction(val title: String, val subtitle: String, val available: Boolean) {
    RECEIPT("Receipt", "Scan or paste text", true),
    INGREDIENT("Ingredient", "Add by hand", true),
    MEAL("Meal", "Plan on the calendar", true),
    GROCERY("Grocery", "Add to your list", false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TipidAddSheet(onDismiss: () -> Unit, onAction: (TipidAddAction) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                TipidEyebrow(text = "Add to Tipid")
                Text("What are you recording?", style = MaterialTheme.typography.headlineSmall)
            }

            TipidAddAction.entries.chunked(2).forEachIndexed { rowIndex, actions ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    actions.forEachIndexed { columnIndex, action ->
                        AddTile(
                            action = action,
                            index = rowIndex * 2 + columnIndex,
                            enabled = action.available && !pending,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (!pending) {
                                    pending = true
                                    scope.launch {
                                        sheetState.hide()
                                        if (!sheetState.isVisible) onAction(action) else pending = false
                                    }
                                }
                            }
                        )
                    }
                }
            }
            Text(
                "Review your receipt before adding anything to Pantry.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AddTile(action: TipidAddAction, index: Int, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(index) { entrance.animateTo(1f, tween(durationMillis = 280, delayMillis = index * 45)) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = tween(110),
        label = "addTilePress"
    )
    val icon = when (action) {
        TipidAddAction.RECEIPT -> TipidIcons.Receipt
        TipidAddAction.INGREDIENT -> TipidIcons.Pantry
        TipidAddAction.MEAL -> TipidIcons.Calendar
        TipidAddAction.GROCERY -> TipidIcons.Add
    }
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier
            .graphicsLayer {
                alpha = entrance.value
                translationY = (1f - entrance.value) * 16.dp.toPx()
                scaleX = scale
                scaleY = scale
            }
            .clip(MaterialTheme.shapes.large)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
                interactionSource = interaction,
                indication = null
            ),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .graphicsLayer {
                            scaleX = 0.90f + entrance.value * 0.10f
                            scaleY = scaleX
                        }
                        .clip(CircleShape)
                        .background(if (action.available) colors.primaryContainer else colors.surfaceContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (action.available) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (!action.available) {
                    Text("Soon", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
            Column {
                Text(action.title, style = MaterialTheme.typography.titleMedium)
                Text(action.subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }
}
