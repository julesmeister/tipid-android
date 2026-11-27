package com.julesmeister.tipid.feature.pantry

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * Tipid-styled date picker. Dates after [latest] cannot be chosen, so a
 * purchase date can never land in the future or after the expiry date.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PantryDatePickerSheet(
    title: String,
    initial: LocalDate?,
    today: LocalDate,
    latest: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selected by remember {
        mutableStateOf(
            initial?.takeIf { !it.isAfter(latest) } ?: latest
        )
    }
    var month by remember { mutableStateOf(YearMonth.from(selected)) }
    val latestMonth = YearMonth.from(latest)
    val monthFormat = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US) }
    val longFormat = remember { DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.US) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.outline)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    TipidEyebrow(text = "Pantry")
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onBackground
                    )
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.inverseSurface,
                contentColor = colors.inverseOnSurface
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "SELECTED",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inverseOnSurface.copy(alpha = 0.65f)
                    )
                    Text(
                        text = selected.format(longFormat),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = relativeLabel(today, selected),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inverseOnSurface.copy(alpha = 0.75f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    0L to "Today",
                    1L to "Yesterday",
                    3L to "3 days ago",
                    7L to "1 week ago",
                    14L to "2 weeks ago"
                ).forEach { (daysAgo, label) ->
                    val date = today.minusDays(daysAgo)
                    if (!date.isAfter(latest)) {
                        QuickDateChip(
                            text = label,
                            selected = selected == date,
                            onClick = {
                                selected = date
                                month = YearMonth.from(date)
                            }
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MonthArrow(
                            symbol = "\u2039",
                            enabled = true,
                            onClick = { month = month.minusMonths(1) }
                        )
                        Text(
                            text = month.format(monthFormat),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        MonthArrow(
                            symbol = "\u203A",
                            enabled = month.isBefore(latestMonth),
                            onClick = { month = month.plusMonths(1) }
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                            Text(
                                text = day,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val leading = month.atDay(1).dayOfWeek.value % 7
                    val length = month.lengthOfMonth()
                    val rows = (leading + length + 6) / 7

                    for (row in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (column in 0 until 7) {
                                val dayNumber = row * 7 + column - leading + 1
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (dayNumber in 1..length) {
                                        val date = month.atDay(dayNumber)
                                        DayCell(
                                            day = dayNumber,
                                            selected = date == selected,
                                            isToday = date == today,
                                            enabled = !date.isAfter(latest),
                                            onClick = { selected = date }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TipidPrimaryButton(
                text = "Save date",
                onClick = { onConfirm(selected) }
            )
        }
    }
}

@Composable
private fun DayCell(
    day: Int,
    selected: Boolean,
    isToday: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (selected) colors.onBackground else Color.Transparent,
        animationSpec = tween(160),
        label = "pantryDayContainer"
    )
    val content = when {
        selected -> colors.background
        !enabled -> colors.onSurfaceVariant.copy(alpha = 0.35f)
        else -> colors.onSurface
    }

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(container)
            .border(
                width = 1.dp,
                color = if (isToday && !selected) colors.onBackground.copy(alpha = 0.5f) else Color.Transparent,
                shape = CircleShape
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = day.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = content
        )
    }
}

@Composable
private fun MonthArrow(
    symbol: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.titleLarge,
            color = if (enabled) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.35f)
        )
    }
}

@Composable
private fun QuickDateChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (selected) colors.onBackground else colors.surfaceContainer,
        animationSpec = tween(160),
        label = "pantryQuickDateContainer"
    )
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) colors.background else colors.onSurface,
        maxLines = 1,
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

private fun relativeLabel(today: LocalDate, date: LocalDate): String {
    val days = ChronoUnit.DAYS.between(date, today)
    return when {
        days == 0L -> "Today"
        days == 1L -> "Yesterday"
        days > 1L -> "$days days ago"
        days == -1L -> "Tomorrow"
        else -> "In ${-days} days"
    }
}
