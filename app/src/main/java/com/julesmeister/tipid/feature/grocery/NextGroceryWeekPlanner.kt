package com.julesmeister.tipid.feature.grocery

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.mutableStateMapOf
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

/** A drafted change to one slot: a recipe to add, or null to remove the saved meal. */
private data class WeekDraft(val recipeId: String?, val title: String?)

private fun weekKey(date: LocalDate, slot: MealSlot): String = date.toEpochDay().toString() + "|" + slot.name

/** Seven days, four optional slots each. Changes are drafted, then saved to Calendar together. */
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
    val draft = remember { mutableStateMapOf<String, WeekDraft>() }
    val weekPlans = plans.filter { it.date in days }
    fun savedAt(date: LocalDate, slot: MealSlot): MealPlan? = weekPlans.firstOrNull { it.date == date && it.slot == slot }
    val planned = days.sumOf { d ->
        MealSlot.entries.count { s ->
            val change = draft[weekKey(d, s)]
            if (change != null) change.recipeId != null else savedAt(d, s) != null
        }
    }
    val weekCost = days.sumOf { dayCosts[it] ?: 0.0 }
    val tile: @Composable (LocalDate, MealSlot, Modifier) -> Unit = { date, slot, m ->
        SlotTile(slot = slot, meal = savedAt(date, slot), change = draft[weekKey(date, slot)],
            enabled = !date.isBefore(today), modifier = m, onClick = { pending = date to slot })
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        WeekFillCard(planned = planned, total = days.size * MealSlot.entries.size, cost = weekCost)
        WeekDraftBar(
            count = draft.size,
            onDiscard = { draft.clear() },
            onSave = {
                draft.toMap().forEach { (key, change) ->
                    val parts = key.split("|")
                    val date = LocalDate.ofEpochDay(parts[0].toLong())
                    val slot = MealSlot.valueOf(parts[1])
                    val recipeId = change.recipeId
                    if (recipeId != null) onAssign(date, slot, recipeId) else savedAt(date, slot)?.let { onRemove(it.id) }
                }
                draft.clear()
            }
        )
        if (wide) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                days.forEach { date ->
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WideDayHeader(date, today, dayCosts[date])
                        MealSlot.entries.forEach { slot -> tile(date, slot, Modifier.fillMaxWidth()) }
                    }
                }
            }
        } else {
            DayStrip(days, today, pickedDay, weekPlans) { pickedEpoch = it.toEpochDay() }
            DayTitle(pickedDay, today, dayCosts[pickedDay])
            MealSlot.entries.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { slot -> tile(pickedDay, slot, Modifier.weight(1f)) }
                }
            }
            if (pickedDay.isBefore(today)) {
                Text(text = "Past days are read-only.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    pending?.let { (date, slot) ->
        val current = savedAt(date, slot)
        val key = weekKey(date, slot)
        WeekMealPicker(
            date = date, slot = slot, current = current, recipes = recipes, selected = selected,
            onPick = { recipe ->
                if (current?.recipeId == recipe.id) draft.remove(key) else draft[key] = WeekDraft(recipe.id, recipe.name)
                pending = null
            },
            onRemove = {
                if (current != null) draft[key] = WeekDraft(null, null) else draft.remove(key)
                pending = null
            },
            onDismiss = { pending = null }
        )
    }
}

/** Shown while there are unsaved Week changes. */
@Composable
private fun WeekDraftBar(count: Int, onDiscard: () -> Unit, onSave: () -> Unit) {
    AnimatedVisibility(
        visible = count > 0,
        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
        exit = fadeOut(tween(140)) + shrinkVertically(tween(200))
    ) {
        val colors = MaterialTheme.colorScheme
        Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
            color = colors.inverseSurface, contentColor = colors.inverseOnSurface) {
            Row(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = count.toString() + (if (count == 1) " change" else " changes") + " not in Calendar yet",
                        style = MaterialTheme.typography.titleSmall)
                    Text(text = "Save to add them to your Calendar and grocery plan.",
                        style = MaterialTheme.typography.bodySmall, color = colors.inverseOnSurface.copy(alpha = 0.75f))
                }
                WeekBarPill("Discard", Color.Transparent, colors.inverseOnSurface, onDiscard)
                WeekBarPill("Save to Calendar", colors.inversePrimary, colors.inverseSurface, onSave)
            }
        }
    }
}

@Composable
private fun WeekBarPill(label: String, container: Color, content: Color, onClick: () -> Unit) {
    Text(text = label, style = MaterialTheme.typography.labelLarge, color = content,
        modifier = Modifier.clip(CircleShape).background(container)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp))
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
    change: WeekDraft?,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val adding = change?.recipeId != null
    val removing = change != null && change.recipeId == null && meal != null
    val title = if (adding) change?.title else if (removing) null else meal?.title
    val recipeId = if (adding) change?.recipeId else meal?.recipeId
    val filled = title != null
    val accent = when {
        adding -> colors.tertiary
        removing -> colors.error
        filled -> colors.primary.copy(alpha = 0.45f)
        else -> colors.outlineVariant
    }
    val status = when {
        adding -> "New"
        removing -> "Removing"
        filled -> "\u2713 In Calendar"
        else -> null
    }
    Surface(
        modifier = modifier.clip(MaterialTheme.shapes.large).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = if (filled) colors.surface else colors.surfaceContainer,
        border = BorderStroke(if (adding || removing) 1.5.dp else 1.dp, accent)
    ) {
        Row(modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp).alpha(if (enabled) 1f else 0.45f).padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (filled) MealThumbnail(recipeId = recipeId, seed = (title ?: "").hashCode(), size = 40.dp, description = title)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = weekSlotName(slot), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    if (status != null) Text(text = status, style = MaterialTheme.typography.labelSmall,
                        color = if (adding || removing) accent else colors.primary, maxLines = 1)
                }
                if (title != null) {
                    Text(text = title, style = MaterialTheme.typography.titleSmall, color = colors.onSurface,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (!adding && meal != null) {
                        Text(text = meal.servings.toString() + (if (meal.servings == 1) " serving" else " servings"),
                            style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                } else {
                    Text(text = if (removing) meal?.title ?: "+ Plan" else "+ Plan", style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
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
