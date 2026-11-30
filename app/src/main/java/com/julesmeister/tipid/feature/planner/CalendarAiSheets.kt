package com.julesmeister.tipid.feature.planner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel

import android.content.ClipboardManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidChip
import com.julesmeister.tipid.ui.components.TipidChipSize
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidListBadge
import com.julesmeister.tipid.ui.components.TipidListDensity
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidSheetHandle
import com.julesmeister.tipid.ui.components.TipidSheetTitle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Paste an AI meal plan, preview it live, then add the new meals to the Calendar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarAiPasteSheet(
    target: CalendarAiScope,
    dates: List<LocalDate>,
    initialText: String,
    existing: List<CalendarPlannedMeal>,
    onAdd: (List<CalendarAiMeal>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val calendarViewModel: CalendarViewModel = hiltViewModel()
    val saved by calendarViewModel.savedRecipes.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by rememberSaveable { mutableStateOf(initialText) }
    var notice by remember { mutableStateOf<String?>(null) }
    val dateFormat = remember { DateTimeFormatter.ofPattern("EEE d MMM", Locale.US) }
    val result = remember(text, dates, saved) {
        if (text.isBlank()) {
            null
        } else {
            CalendarAiPlan.parse(text, dates, if (dates.size == 1) dates.first() else null, saved)
        }
    }
    val known = result?.meals.orEmpty()
    val fresh = known.filter { meal ->
        existing.none {
            it.date == meal.date && it.slot == meal.slot && it.title.equals(meal.title, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
        tonalElevation = 0.dp,
        dragHandle = { TipidSheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TipidSheetTitle(
                eyebrow = "Calendar",
                title = if (target == CalendarAiScope.DAY) "Paste meal plan" else "Paste week plan",
                actionLabel = "Cancel",
                onAction = onDismiss
            )

            Text(
                text = "Tap Copy to get a prompt with your on-hand ingredients, give it to an AI chat, then paste its answer here. Meals with a recipe can be cooked from the Calendar.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(colors.surfaceContainer)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TipidEyebrow(text = "Meal plan text")
                BasicTextField(
                    value = text,
                    onValueChange = {
                        notice = null
                        text = it
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        color = colors.onSurface
                    ),
                    cursorBrush = SolidColor(colors.onBackground),
                    decorationBox = { inner ->
                        Box {
                            if (text.isEmpty()) {
                                Text(
                                    text = "TIPID MEAL PLAN v1\n2026-11-28 | DINNER | Garlic rice | 2 | Uses rice and eggs\nEND",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = colors.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                            inner()
                        }
                    }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TipidChip(
                    label = "Paste clipboard",
                    size = TipidChipSize.Medium,
                    onClick = {
                        val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip
                        val pasted = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).text?.toString() else null
                        if (pasted.isNullOrBlank()) {
                            notice = "No plain text on the clipboard."
                        } else {
                            notice = null
                            text = pasted
                        }
                    }
                )
                if (text.isNotEmpty()) {
                    TipidChip(
                        label = "Clear",
                        size = TipidChipSize.Medium,
                        onClick = {
                            notice = null
                            text = ""
                        }
                    )
                }
            }

            notice?.let {
                Text(text = it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }

            val issues = result?.issues.orEmpty()
            if (issues.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(colors.errorContainer)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    issues.take(6).forEach { issue ->
                        val prefix = if (issue.line > 0) "Line " + issue.line + ": " else ""
                        Text(
                            text = prefix + issue.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onErrorContainer
                        )
                    }
                }
            }

            if (known.isNotEmpty()) {
                TipidListGroup(
                    title = "Preview",
                    count = known.size,
                    footer = "Meals already on your calendar are skipped. Meals on other dates are added on those dates."
                ) {
                    known.forEachIndexed { index, meal ->
                        val duplicate = meal !in fresh
                        TipidListItem(
                            title = meal.title,
                            overline = meal.date.format(dateFormat) + (if (meal.date !in dates) " \u00B7 outside this " + (if (dates.size == 1) "day" else "week") else ""),
                            supporting = (if (meal.servings == 1) "1 serving" else meal.servings.toString() + " servings") +
                                (meal.note?.let { " \u00B7 " + it } ?: ""),
                            value = meal.slot.label,
                            trailing = {
                                if (duplicate) TipidListBadge(text = "Already planned", tone = TipidListTone.Warning)
                                else if (meal.reused) TipidListBadge(text = "Already in Recipes", tone = TipidListTone.Neutral)
                                else if (meal.recipe != null) TipidListBadge(text = "Recipe \u00B7 " + meal.recipe.ingredients.size + " items", tone = TipidListTone.Positive)
                            },
                            enabled = !duplicate,
                            density = TipidListDensity.Compact,
                            showDivider = index < known.lastIndex
                        )
                    }
                }
            }

            TipidPrimaryButton(
                text = when {
                    known.isEmpty() -> "Paste a meal plan"
                    fresh.isEmpty() -> "Nothing new to add"
                    fresh.size == 1 -> "Add 1 meal to calendar"
                    else -> "Add " + fresh.size + " meals to calendar"
                },
                onClick = { onAdd(fresh) },
                enabled = fresh.isNotEmpty()
            )
        }
    }
}
