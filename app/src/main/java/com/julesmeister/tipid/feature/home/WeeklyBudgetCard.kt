package com.julesmeister.tipid.feature.home

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.feature.profile.TipidPreferencesStore
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidListProgressItem
import com.julesmeister.tipid.ui.components.TipidListTone
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Same file TipidPreferencesStore writes; the card follows budget changes live.
private const val BUDGET_PREFERENCES_FILE = "tipid_user_preferences"

@Composable
internal fun WeeklyBudgetCard(viewModel: WeeklyBudgetViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val rows by viewModel.spend.collectAsStateWithLifecycle()
    var budget by remember { mutableIntStateOf(TipidPreferencesStore.load(context).weeklyBudget) }
    DisposableEffect(context) {
        val prefs = context.getSharedPreferences(BUDGET_PREFERENCES_FILE, Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            budget = TipidPreferencesStore.load(context).weeklyBudget
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val today = remember { LocalDate.now() }
    val summary = remember(rows, budget, today) { BudgetLogic.summarize(rows, budget, today) }
    val colors = MaterialTheme.colorScheme
    val tone = when {
        summary.isOver -> TipidListTone.Critical
        summary.share >= 0.8f -> TipidListTone.Warning
        else -> TipidListTone.Positive
    }
    val format = DateTimeFormatter.ofPattern("d MMM", Locale.US)
    val range = summary.weekStart.format(format) + " - " + summary.weekEnd.format(format)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TipidEyebrow(text = "Weekly budget", modifier = Modifier.weight(1f))
            Text(
                text = range,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(bottom = 12.dp)) {
                if (summary.budget > 0) {
                    TipidListProgressItem(
                        title = DiscoverLogic.formatPeso(summary.spent) + " spent",
                        supporting = "of " + DiscoverLogic.formatPeso(summary.budget.toDouble()),
                        value = if (summary.isOver) {
                            "Over " + DiscoverLogic.formatPeso(summary.overBy)
                        } else {
                            DiscoverLogic.formatPeso(summary.remaining) + " left"
                        },
                        progress = summary.share,
                        tone = tone,
                        showDivider = false
                    )
                    Text(
                        text = budgetCaption(summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                } else {
                    Text(
                        text = "Set a weekly budget in Profile, Preferences, to track spending here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}

private fun budgetCaption(summary: WeeklyBudgetSummary): String {
    val days = summary.daysLeft.toString() + (if (summary.daysLeft == 1) " day" else " days")
    return when {
        summary.isOver ->
            "Over budget by " + DiscoverLogic.formatPeso(summary.overBy) + ". " + days + " left this week."
        summary.purchaseCount == 0 -> "No receipts recorded this week yet."
        else ->
            "About " + DiscoverLogic.formatPeso(summary.dailyAllowance ?: 0.0) + " a day for " + days + "."
    }
}
