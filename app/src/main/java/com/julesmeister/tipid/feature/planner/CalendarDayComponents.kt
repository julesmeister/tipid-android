package com.julesmeister.tipid.feature.planner

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.feature.home.DiscoverLogic
import com.julesmeister.tipid.feature.home.ExpiryUrgency
import com.julesmeister.tipid.feature.grocery.MealThumbnail
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidMetadata
import com.julesmeister.tipid.ui.components.TipidStatusDot
import com.julesmeister.tipid.ui.icons.TipidIcons
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.delay
import java.time.LocalDate

/** A single day as an editorial timeline: breakfast, lunch, snack, dinner. */
@Composable
internal fun CalendarDayAgenda(
    date: LocalDate,
    today: LocalDate,
    meals: List<CalendarPlannedMeal>,
    onAdd: (CalendarMealSlot) -> Unit,
    onOpen: (CalendarPlannedMeal) -> Unit,
    onRemove: ((CalendarPlannedMeal) -> Unit)? = null,
    onCopy: (() -> Unit)? = null,
    onPaste: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val dayMeals = CalendarLogic.mealsOn(meals, date)
    val slots = CalendarMealSlot.entries
    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(tween(CalendarMotion.STANDARD, easing = FastOutSlowInEasing)),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TipidEyebrow(text = CalendarLogic.dateLine(date))
                Text(
                    text = CalendarLogic.relativeDayTitle(date, today),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            if (onCopy != null && onPaste != null) {
                CalendarAiControls(onCopy = onCopy, onPaste = onPaste)
            }
        }
        CalendarCoverageBar(filled = CalendarLogic.filledSlots(meals, date))
        Column {
            slots.forEachIndexed { index, slot ->
                CalendarTimelineSlot(
                    slot = slot,
                    meals = dayMeals.filter { it.slot == slot },
                    isLast = index == slots.lastIndex,
                    onAdd = { onAdd(slot) },
                    onOpen = onOpen,
                    onRemove = onRemove,
                    modifier = Modifier.calendarEntrance(date, index)
                )
            }
        }
    }
}

@Composable
internal fun CalendarCoverageBar(filled: Int, modifier: Modifier = Modifier) {
    val total = CalendarMealSlot.entries.size
    val fraction by animateFloatAsState(
        targetValue = filled.toFloat() / total,
        animationSpec = tween(CalendarMotion.RELAXED, easing = FastOutSlowInEasing),
        label = "calendarCoverage"
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = CalendarLogic.coverageLabel(filled),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "$filled/$total",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onBackground)
            )
        }
    }
}

@Composable
private fun CalendarTimelineSlot(
    slot: CalendarMealSlot,
    meals: List<CalendarPlannedMeal>,
    isLast: Boolean,
    onAdd: () -> Unit,
    onOpen: (CalendarPlannedMeal) -> Unit,
    onRemove: ((CalendarPlannedMeal) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val filled = meals.isNotEmpty()
    val nodeColor by animateColorAsState(
        targetValue = if (filled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline,
        animationSpec = tween(CalendarMotion.STANDARD),
        label = "calendarTimelineNode"
    )
    Row(modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Column(
            modifier = Modifier.width(20.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (filled) nodeColor else Color.Transparent)
                    .border(1.5.dp, nodeColor, CircleShape)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .width(1.dp)
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TipidEyebrow(text = slot.label)
            meals.forEach { meal ->
                key(meal.id) {
                    CalendarSwipeMeal(meal = meal, onRemove = onRemove) {
                        CalendarMealCard(meal = meal, onClick = { onOpen(meal) })
                    }
                }
            }
            CalendarAddSlotButton(
                text = if (filled) "Add another" else slot.hint,
                emphasize = !filled,
                onClick = onAdd
            )
        }
    }
}

@Composable
private fun CalendarMealCard(meal: CalendarPlannedMeal, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, 0.97f)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(MaterialTheme.shapes.large)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            ),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MealThumbnail(recipeId = meal.recipeId, seed = meal.title.hashCode(), size = 48.dp, description = meal.title)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = meal.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                TipidMetadata(text = CalendarLogic.mealMetadata(meal))
                CookedStatusLine(mealId = meal.id, recipeId = meal.recipeId)
            }
            Icon(
                imageVector = TipidIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CalendarAddSlotButton(text: String, emphasize: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, 0.97f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(MaterialTheme.shapes.large)
            .background(if (emphasize) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(26.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = TipidIcons.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Seven compact day rows for the selected week. Tapping a row opens that day. */
@Composable
internal fun CalendarWeekOverview(
    selectedDate: LocalDate,
    today: LocalDate,
    meals: List<CalendarPlannedMeal>,
    onOpenDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val weekStart = CalendarLogic.weekStart(selectedDate)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CalendarLogic.weekDays(selectedDate).forEachIndexed { index, date ->
            CalendarWeekDayRow(
                date = date,
                isToday = date == today,
                selected = date == selectedDate,
                meals = CalendarLogic.mealsOn(meals, date),
                onClick = { onOpenDay(date) },
                modifier = Modifier.calendarEntrance(weekStart, index)
            )
        }
    }
}

@Composable
private fun CalendarWeekDayRow(
    date: LocalDate,
    isToday: Boolean,
    selected: Boolean,
    meals: List<CalendarPlannedMeal>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = MaterialTheme.shapes.large
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(CalendarMotion.STANDARD),
        label = "calendarWeekRowBorder"
    )
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, 0.98f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.width(44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = CalendarLogic.weekdayShort(date),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (isToday) {
                TipidStatusDot(color = MaterialTheme.colorScheme.onBackground)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (meals.isEmpty()) {
                Text(
                    text = "Nothing planned",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                meals.take(3).forEach { meal ->
                    Text(
                        text = meal.slot.label + " \u00B7 " + meal.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (meals.size > 3) {
                    TipidMetadata(text = "+${meals.size - 3} more")
                }
            }
        }
        CalendarMealDots(
            count = meals.map { it.slot }.distinct().size,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

/** Expiring pantry items, each one a shortcut into planning a meal. */
@Composable
internal fun CalendarUseSoonCard(
    items: List<PantryItem>,
    today: LocalDate,
    onPlan: (PantryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .animateContentSize(tween(CalendarMotion.STANDARD)),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TipidEyebrow(text = "Use soon")
            Text(
                text = if (items.isEmpty()) "Your pantry is calm" else "Plan around what's expiring",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (items.isEmpty()) {
                TipidMetadata(text = "Nothing expires in the next 7 days.", maxLines = 2)
            } else {
                items.forEach { item ->
                    val dotColor = when (DiscoverLogic.urgency(today, item.expiryDate)) {
                        ExpiryUrgency.EXPIRED -> MaterialTheme.colorScheme.error
                        ExpiryUrgency.URGENT -> MaterialTheme.colorScheme.tertiary
                        ExpiryUrgency.SOON -> MaterialTheme.colorScheme.secondary
                        ExpiryUrgency.NONE -> MaterialTheme.colorScheme.outline
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(role = Role.Button, onClickLabel = "Plan a meal with ${item.name}") { onPlan(item) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TipidStatusDot(color = dotColor)
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TipidMetadata(text = DiscoverLogic.expiryLabel(today, item.expiryDate))
                        Text(
                            text = "Plan",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarSwipeMeal(
    meal: CalendarPlannedMeal,
    onRemove: ((CalendarPlannedMeal) -> Unit)?,
    content: @Composable () -> Unit
) {
    if (onRemove == null) {
        content()
        return
    }
    val haptics = LocalHapticFeedback.current
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onRemove(meal)
                true
            } else {
                false
            }
        }
    )
    val armed = state.targetValue == SwipeToDismissBoxValue.EndToStart
    val active = state.dismissDirection == SwipeToDismissBoxValue.EndToStart
    LaunchedEffect(armed) { if (armed) haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = { CalendarSwipeBackground(armed = armed, active = active) }
    ) {
        Box(modifier = Modifier.clip(MaterialTheme.shapes.large)) { content() }
    }
}

@Composable
private fun CalendarSwipeBackground(armed: Boolean, active: Boolean) {
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        targetValue = if (armed) colors.error else if (active) colors.errorContainer else Color.Transparent,
        animationSpec = tween(180), label = "calendarSwipeFill"
    )
    val ink = if (armed) colors.onError else colors.onErrorContainer
    val iconScale by animateFloatAsState(
        targetValue = if (armed) 1.12f else 0.86f, animationSpec = tween(180), label = "calendarSwipeIcon"
    )
    Box(
        modifier = Modifier.fillMaxSize().clip(MaterialTheme.shapes.large).background(fill)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        if (active) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (armed) "Release to remove" else "Remove from calendar",
                        style = MaterialTheme.typography.labelLarge, color = ink
                    )
                    Text(
                        text = "Recipe and ratings stay",
                        style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.75f)
                    )
                }
                Box(
                    modifier = Modifier.scale(iconScale).size(32.dp).clip(CircleShape).background(ink.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "\u2715", style = MaterialTheme.typography.titleSmall, color = ink)
                }
            }
        }
    }
}

/** Dark undo bar shown after a planned meal is swiped away. */
@Composable
internal fun CalendarRemovedBar(
    removed: CalendarPlannedMeal?,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var shown by remember { mutableStateOf<CalendarPlannedMeal?>(null) }
    LaunchedEffect(removed) {
        if (removed != null) {
            shown = removed
            delay(7_000L)
            onDismiss()
        }
    }
    AnimatedVisibility(
        visible = removed != null,
        modifier = modifier,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(140))
    ) {
        val last = shown
        if (last != null) {
            val colors = MaterialTheme.colorScheme
            Surface(
                modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                color = colors.inverseSurface, contentColor = colors.inverseOnSurface, shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Removed " + last.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = last.slot.label + " \u00B7 " + CalendarLogic.dateLine(last.date),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inverseOnSurface.copy(alpha = 0.75f)
                        )
                    }
                    TextButton(onClick = onUndo) { Text(text = "Undo", color = colors.inversePrimary) }
                }
            }
        }
    }
}
