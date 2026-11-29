package com.julesmeister.tipid.feature.grocery

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.MealSlot
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.planner.CalendarLogic
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidWidthClass
import com.julesmeister.tipid.ui.components.tipidScreenWidth
import com.julesmeister.tipid.ui.components.tipidWidthClassFor
import java.time.LocalDate

/** Seven days, four optional slots each. Seven columns on landscape tablets, a day strip elsewhere. */
@Composable
internal fun NextGroceryWeekPlanner(
    weekStart: LocalDate,
    today: LocalDate,
    plans: List<MealPlan>,
    dayCosts: Map<LocalDate, Double>,
    recipes: List<PantryRecipe>,
    selected: Map<String, Int>,
    onAssign: (LocalDate, MealSlot, String) -> Unit,
    onRemove: (String) -> Unit
) {
    val days = remember(weekStart) { CalendarLogic.weekDays(weekStart) }
    val wide = tipidWidthClassFor(tipidScreenWidth()) == TipidWidthClass.Expanded
    var pending by remember { mutableStateOf<Pair<LocalDate, MealSlot>?>(null) }
    var pickedEpoch by rememberSaveable(weekStart.toEpochDay()) {
        mutableStateOf(if (today in days) today.toEpochDay() else weekStart.toEpochDay())
    }
    val pickedDay = LocalDate.ofEpochDay(pickedEpoch)
    val weekPlans = plans.filter { it.date in days }
    val planned = weekPlans.map { it.date to it.slot }.distinct().size
    val weekCost = days.sumOf { dayCosts[it] ?: 0.0 }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        WeekFillCard(planned = planned, total = days.size * MealSlot.entries.size, cost = weekCost)
        if (wide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                days.forEach { date ->
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WideDayHeader(date, today, dayCosts[date])
                        MealSlot.entries.forEach { slot ->
                            SlotTile(
                                slot = slot,
                                meal = weekPlans.firstOrNull { it.date == date && it.slot == slot },
                                enabled = !date.isBefore(today),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { pending = date to slot }
                            )
                        }
                    }
                }
            }
        } else {
            DayStrip(days, today, pickedDay, weekPlans) { pickedEpoch = it.toEpochDay() }
            DayTitle(pickedDay, today, dayCosts[pickedDay])
            MealSlot.entries.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { slot ->
                        SlotTile(
                            slot = slot,
                            meal = weekPlans.firstOrNull { it.date == pickedDay && it.slot == slot },
                            enabled = !pickedDay.isBefore(today),
                            modifier = Modifier.weight(1f),
                            onClick = { pending = pickedDay to slot }
                        )
                    }
                }
            }
            if (pickedDay.isBefore(today)) {
                Text(
                    text = "Past days are read-only.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    pending?.let { (date, slot) ->
        val current = weekPlans.firstOrNull { it.date == date && it.slot == slot }
        WeekMealPicker(
            date = date,
            slot = slot,
            current = current,
            recipes = recipes,
            selected = selected,
            onPick = { recipe ->
                onAssign(date, slot, recipe.id)
                pending = null
            },
            onRemove = {
                current?.let { onRemove(it.id) }
                pending = null
            },
            onDismiss = { pending = null }
        )
    }
}

@Composable
private fun WeekFillCard(planned: Int, total: Int, cost: Double) {
    val colors = MaterialTheme.colorScheme
    val fraction by animateFloatAsState(planned.toFloat() / total, tween(360), label = "weekFill")
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = planned.toString() + " of " + total + " meals planned",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = when {
                            planned == 0 -> "Every slot is optional. Tap one to plan it."
                            cost > 0.0 -> "Cost uses recorded prices only."
                            else -> "Empty slots are fine."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                if (cost > 0.0) {
                    Text(text = nextGroceryPeso(cost), style = MaterialTheme.typography.titleMedium)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceContainerHigh)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(colors.onBackground)
                )
            }
        }
    }
}

@Composable
private fun SlotTile(
    slot: MealSlot,
    meal: MealPlan?,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val filled = meal != null
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = if (filled) colors.primaryContainer else colors.surface,
        border = BorderStroke(1.dp, if (filled) colors.primary else colors.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .alpha(if (enabled) 1f else 0.45f)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = weekSlotName(slot),
                style = MaterialTheme.typography.labelSmall,
                color = if (filled) colors.onPrimaryContainer.copy(alpha = 0.7f) else colors.onSurfaceVariant
            )
            if (meal != null) {
                Text(
                    text = meal.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onPrimaryContainer,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = meal.servings.toString() + (if (meal.servings == 1) " serving" else " servings"),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onPrimaryContainer.copy(alpha = 0.7f)
                )
            } else {
                Text(
                    text = "+ Plan",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DayStrip(
    days: List<LocalDate>,
    today: LocalDate,
    picked: LocalDate,
    plans: List<MealPlan>,
    onSelect: (LocalDate) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        days.forEach { date ->
            val isPicked = date == picked
            val count = plans.count { it.date == date }
            val container by animateColorAsState(
                targetValue = if (isPicked) colors.onBackground else Color.Transparent,
                animationSpec = tween(240),
                label = "weekDayContainer"
            )
            val ink = if (isPicked) colors.background else colors.onBackground
            val muted = if (isPicked) colors.background.copy(alpha = 0.7f) else colors.onSurfaceVariant
            Column(
                modifier = Modifier
                    .weight(1f)
                    .height(78.dp)
                    .clip(shape)
                    .background(container)
                    .border(1.dp, if (date == today && !isPicked) colors.outline else Color.Transparent, shape)
                    .selectable(selected = isPicked, role = Role.Tab, onClick = { onSelect(date) })
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(CalendarLogic.weekdayShort(date), style = MaterialTheme.typography.labelSmall, color = muted)
                Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge, color = ink)
                Row(modifier = Modifier.height(5.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(count.coerceIn(0, 4)) {
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(ink))
                    }
                }
            }
        }
    }
}

@Composable
private fun DayTitle(day: LocalDate, today: LocalDate, cost: Double?) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            TipidEyebrow(text = CalendarLogic.dateLine(day))
            Text(
                text = CalendarLogic.relativeDayTitle(day, today),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onBackground
            )
        }
        if (cost != null && cost > 0.0) {
            Text(
                text = nextGroceryPeso(cost) + " est.",
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.surfaceContainer)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun WideDayHeader(date: LocalDate, today: LocalDate, cost: Double?) {
    val colors = MaterialTheme.colorScheme
    val isToday = date == today
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = CalendarLogic.weekdayShort(date),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (isToday) colors.onBackground else Color.Transparent)
                .padding(horizontal = 9.dp, vertical = 3.dp)
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = if (isToday) colors.background else colors.onBackground
            )
        }
        if (cost != null && cost > 0.0) {
            Text(
                text = nextGroceryPeso(cost),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
