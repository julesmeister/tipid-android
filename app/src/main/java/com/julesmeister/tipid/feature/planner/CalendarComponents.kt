package com.julesmeister.tipid.feature.planner

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.icons.TipidIcons
import java.time.LocalDate
import java.time.YearMonth

/** Gentle press compression shared by calendar controls. */
@Composable
internal fun rememberPressScale(interactionSource: MutableInteractionSource, pressed: Float = 0.94f): Float {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressed else 1f,
        animationSpec = tween(CalendarMotion.QUICK, easing = FastOutSlowInEasing),
        label = "calendarPressScale"
    )
    return scale
}

@Composable
internal fun CalendarHeader(
    rangeTitle: String,
    showToday: Boolean,
    direction: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = MaterialTheme.typography.headlineLarge
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TipidEyebrow(text = "Calendar")
            AnimatedContent(
                targetState = rangeTitle,
                transitionSpec = { calendarSlide(direction) },
                label = "calendarRangeTitle"
            ) { title ->
                Text(
                    text = title,
                    style = titleStyle,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        AnimatedVisibility(
            visible = showToday,
            enter = fadeIn(tween(CalendarMotion.STANDARD)) + scaleIn(tween(CalendarMotion.STANDARD), initialScale = 0.85f),
            exit = fadeOut(tween(CalendarMotion.QUICK)) + scaleOut(tween(CalendarMotion.QUICK), targetScale = 0.85f)
        ) {
            CalendarInkPill(text = "Today", onClick = onToday)
        }
        CalendarRoundButton(rotation = 180f, description = "Previous", onClick = onPrevious)
        CalendarRoundButton(rotation = 0f, description = "Next", onClick = onNext)
    }
}

@Composable
internal fun CalendarRoundButton(rotation: Float, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, 0.9f)
    Box(
        modifier = modifier
            .size(40.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = TipidIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = rotation }
        )
    }
}

@Composable
internal fun CalendarInkPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Box(
        modifier = modifier
            .height(40.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onBackground)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.background)
    }
}

/** Day / Week / Month rail with an ink indicator that glides between segments. */
@Composable
internal fun CalendarViewModeSelector(
    selected: CalendarViewMode,
    onSelect: (CalendarViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val modes = CalendarViewMode.entries
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(4.dp)
    ) {
        val segment = maxWidth / modes.size
        val indicatorOffset by animateDpAsState(
            targetValue = segment * selected.ordinal,
            animationSpec = tween(CalendarMotion.RELAXED - 60, easing = FastOutSlowInEasing),
            label = "calendarModeIndicator"
        )
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segment)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onBackground)
        )
        Row(modifier = Modifier.fillMaxSize()) {
            modes.forEach { mode ->
                val isSelected = mode == selected
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(CalendarMotion.STANDARD),
                    label = "calendarModeText"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(mode) }),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = mode.label, style = MaterialTheme.typography.labelLarge, color = textColor)
                }
            }
        }
    }
}

@Composable
internal fun CalendarMealDots(count: Int, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.height(5.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count.coerceIn(0, 4)) {
            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(color))
        }
    }
}

@Composable
internal fun CalendarWeekStrip(
    selectedDate: LocalDate,
    today: LocalDate,
    mealCount: (LocalDate) -> Int,
    direction: Int,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = CalendarLogic.weekStart(selectedDate),
        transitionSpec = { calendarSlide(direction) },
        label = "calendarWeekStrip",
        modifier = modifier.fillMaxWidth()
    ) { weekStart ->
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CalendarLogic.weekDays(weekStart).forEach { date ->
                CalendarDayChip(
                    date = date,
                    selected = date == selectedDate,
                    isToday = date == today,
                    mealCount = mealCount(date),
                    onClick = { onSelect(date) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CalendarDayChip(
    date: LocalDate,
    selected: Boolean,
    isToday: Boolean,
    mealCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ink = MaterialTheme.colorScheme.onBackground
    val paper = MaterialTheme.colorScheme.background
    val shape = MaterialTheme.shapes.large
    val container by animateColorAsState(if (selected) ink else Color.Transparent, tween(CalendarMotion.STANDARD), label = "dayChipContainer")
    val content by animateColorAsState(if (selected) paper else ink, tween(CalendarMotion.STANDARD), label = "dayChipContent")
    val muted by animateColorAsState(
        if (selected) paper.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
        tween(CalendarMotion.STANDARD),
        label = "dayChipMuted"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.95f,
        animationSpec = tween(CalendarMotion.STANDARD, easing = FastOutSlowInEasing),
        label = "dayChipScale"
    )
    Column(
        modifier = modifier
            .height(78.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(container)
            .border(1.dp, if (isToday && !selected) MaterialTheme.colorScheme.outline else Color.Transparent, shape)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = CalendarLogic.weekdayShort(date), style = MaterialTheme.typography.labelSmall, color = muted)
        Text(text = date.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge, color = content)
        CalendarMealDots(count = mealCount, color = content)
    }
}

@Composable
internal fun CalendarMonthGrid(
    selectedDate: LocalDate,
    today: LocalDate,
    mealCount: (LocalDate) -> Int,
    direction: Int,
    onSelect: (LocalDate) -> Unit,
    cellHeight: Dp,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            CalendarLogic.weekdayHeaders().forEach { header ->
                Text(
                    text = header,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        AnimatedContent(
            targetState = YearMonth.from(selectedDate),
            transitionSpec = { calendarSlide(direction) },
            label = "calendarMonthGrid"
        ) { month ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CalendarLogic.monthWeeks(month).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        week.forEach { cell ->
                            CalendarMonthCell(
                                cell = cell,
                                selected = cell.date == selectedDate,
                                isToday = cell.date == today,
                                mealCount = mealCount(cell.date),
                                onClick = { onSelect(cell.date) },
                                modifier = Modifier.weight(1f).height(cellHeight)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarMonthCell(
    cell: CalendarDayCell,
    selected: Boolean,
    isToday: Boolean,
    mealCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ink = MaterialTheme.colorScheme.onBackground
    val shape = MaterialTheme.shapes.medium
    val container by animateColorAsState(if (selected) ink else Color.Transparent, tween(CalendarMotion.STANDARD), label = "monthCellContainer")
    val content by animateColorAsState(if (selected) MaterialTheme.colorScheme.background else ink, tween(CalendarMotion.STANDARD), label = "monthCellContent")
    Column(
        modifier = modifier
            .graphicsLayer { alpha = if (cell.inCurrentMonth) 1f else 0.32f }
            .clip(shape)
            .background(container)
            .border(1.dp, if (isToday && !selected) MaterialTheme.colorScheme.outline else Color.Transparent, shape)
            .selectable(selected = selected, role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = cell.date.dayOfMonth.toString(), style = MaterialTheme.typography.titleSmall, color = content)
        Spacer(modifier = Modifier.height(4.dp))
        CalendarMealDots(count = mealCount, color = content)
    }
}
