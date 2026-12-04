package com.julesmeister.tipid.feature.grocery

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidEyebrow

/** Explains, step by step, why the Week view total differs from the Trip estimate. */
@Composable
internal fun NextGroceryCostBreakdownCard(breakdown: NextGroceryCostBreakdown) {
    if (!breakdown.differs) return
    val colors = MaterialTheme.colorScheme
    var open by rememberSaveable { mutableStateOf(false) }
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = colors.surfaceContainer) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { open = !open },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    TipidEyebrow(text = "Why the totals differ")
                    Text("Week " + nextGroceryPeso(breakdown.weekTotal) + "  \u2192  Trip " + nextGroceryPeso(breakdown.tripTotal),
                        style = MaterialTheme.typography.titleSmall)
                }
                Text(if (open) "Hide" else "Explain", style = MaterialTheme.typography.labelLarge, color = colors.primary)
            }
            AnimatedVisibility(visible = open) {
                Column {
                    breakdown.steps.filter { it.isTotal || kotlin.math.abs(it.amount) >= 0.5 }.forEach { CostStepRow(it) }
                    Text("Items without a price count as \u20B10 in both totals.", style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun CostStepRow(step: CostStep) {
    val colors = MaterialTheme.colorScheme
    val dot = when {
        step.isTotal -> colors.onSurface
        step.amount < 0.0 -> colors.primary
        else -> colors.tertiary
    }
    val amount = if (step.isTotal) nextGroceryPeso(step.amount)
        else (if (step.amount < 0.0) "\u2212" else "+") + nextGroceryPeso(kotlin.math.abs(step.amount))
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(modifier = Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape).background(dot))
        Column(modifier = Modifier.weight(1f)) {
            Text(step.label, style = if (step.isTotal) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                fontWeight = if (step.isTotal) FontWeight.SemiBold else FontWeight.Normal)
            Text(step.detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Text(amount, style = if (step.isTotal) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (step.isTotal) colors.onSurface else dot)
    }
}
