package com.julesmeister.tipid.feature.home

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.domain.model.MealSlot
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidListBadge
import com.julesmeister.tipid.ui.components.TipidListTone
import java.time.LocalDate
import java.util.Locale

internal val PlanMealSlots =
    listOf(MealSlot.BREAKFAST, MealSlot.LUNCH, MealSlot.SNACK, MealSlot.DINNER)

internal fun planSlotLabel(slot: MealSlot): String =
    slot.name.lowercase(Locale.US).replaceFirstChar { it.uppercase() }

internal fun planRelativeLabel(today: LocalDate, date: LocalDate): String {
    val days = java.time.temporal.ChronoUnit.DAYS.between(today, date)
    return when {
        days == 0L -> "Today"
        days == 1L -> "Tomorrow"
        days > 1L -> "In " + days + " days"
        days == -1L -> "Yesterday"
        else -> (-days).toString() + " days ago"
    }
}

@Composable
internal fun PlanMealHeader(match: PantryRecipeMatch) {
    val ready = match.canCookNow
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(52.dp).clip(MaterialTheme.shapes.medium)) {
            TipidArtwork(modifier = Modifier.fillMaxSize(), seed = match.recipe.artworkSeed)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TipidEyebrow(text = "Plan meal")
            Text(
                text = match.recipe.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        TipidListBadge(
            text = if (ready) "Ready" else match.missingIngredientCount.toString() + " missing",
            tone = if (ready) TipidListTone.Positive else TipidListTone.Warning
        )
    }
}

@Composable
internal fun PlanDateHero(date: LocalDate, today: LocalDate, slot: MealSlot, servings: Int) {
    val colors = MaterialTheme.colorScheme
    val dateFormat = java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.US)
    val servingsLabel = if (servings == 1) " serving" else " servings"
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
                text = "PLANNING FOR",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inverseOnSurface.copy(alpha = 0.65f)
            )
            Text(text = date.format(dateFormat), style = MaterialTheme.typography.titleLarge)
            Text(
                text = planRelativeLabel(today, date) + " \u00B7 " + planSlotLabel(slot) +
                    " \u00B7 " + servings + servingsLabel,
                style = MaterialTheme.typography.bodySmall,
                color = colors.inverseOnSurface.copy(alpha = 0.75f)
            )
        }
    }
}

@Composable
internal fun PlanDayStrip(today: LocalDate, selected: LocalDate, onSelect: (LocalDate) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (offset in 0L until 21L) {
            val day = today.plusDays(offset)
            PlanDayChip(
                day = day,
                isToday = offset == 0L,
                selected = day == selected,
                onClick = { onSelect(day) }
            )
        }
    }
}

@Composable
private fun PlanDayChip(day: LocalDate, isToday: Boolean, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (selected) colors.onBackground else colors.surfaceContainer,
        animationSpec = tween(160),
        label = "planDayContainer"
    )
    val ink = if (selected) colors.background else colors.onSurface
    val soft = if (selected) colors.background.copy(alpha = 0.7f) else colors.onSurfaceVariant
    val ring = if (isToday < selected) colors.onBackground.copy(alpha = 0.4f) else colors.surfaceContainer
    Column(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .background(container)
            .border(1.dp, ring, MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = day.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.US),
            style = MaterialTheme.typography.labelSmall,
            color = soft
        )
        Text(
            text = day.dayOfMonth.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = ink
        )
    }
}

@Composable
internal fun PlanSlotPicker(selected: MealSlot, onSelect: (MealSlot) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PlanMealSlots.forEach { option ->
            PlanSlotPill(
                label = planSlotLabel(option),
                selected = option == selected,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(option) }
            )
        }
    }
}

@Composable
private fun PlanSlotPill(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (selected) colors.onBackground else colors.surfaceContainer,
        animationSpec = tween(160),
        label = "planSlotContainer"
    )
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(container)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.background else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
