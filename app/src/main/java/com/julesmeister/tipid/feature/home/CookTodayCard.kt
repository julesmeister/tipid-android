package com.julesmeister.tipid.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.MealSlot
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEditorialCard
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.icons.TipidIcons
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

internal sealed interface CookTodayState {
    data object Loading : CookTodayState
    data object Unavailable : CookTodayState
    data class Ready(val meals: List<MealPlan>) : CookTodayState
}

@Composable
internal fun CookTodayView(viewModel: HomeViewModel) {
    val date by produceState(initialValue = LocalDate.now()) {
        while (true) {
            value = LocalDate.now()
            delay(30_000L)
        }
    }

    key(date) {
        var retry by remember { mutableStateOf(0) }
        val mealsFlow = remember(viewModel, date, retry) { viewModel.observeCookToday(date) }

        key(retry) {
            val state by mealsFlow.collectAsStateWithLifecycle(initialValue = CookTodayState.Loading)
            val dateLabel = remember(date) {
                date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CookTodayHero(dateLabel = dateLabel)

                when (val result = state) {
                    CookTodayState.Loading -> CookTodayMessage(
                        title = "Loading your meals",
                        body = "Checking today's Calendar."
                    )
                    CookTodayState.Unavailable -> CookTodayMessage(
                        title = "Couldn't load today's meals",
                        body = "Try loading your Calendar meals again.",
                        onRetry = { retry += 1 }
                    )
                    is CookTodayState.Ready -> {
                        if (result.meals.isEmpty()) {
                            CookTodayMessage(
                                title = "Nothing on the menu yet",
                                body = "Plan a meal for today in Calendar and it will appear here."
                            )
                        } else {
                            CookTodayMenu(result.meals)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CookTodayHero(dateLabel: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.inverseSurface,
        contentColor = colors.inverseOnSurface
    ) {
        Column {
            Box(
                modifier = Modifier.fillMaxWidth().height(120.dp),
                contentAlignment = Alignment.BottomStart
            ) {
                TipidArtwork(modifier = Modifier.fillMaxSize(), seed = 17)
                Surface(
                    modifier = Modifier.padding(14.dp),
                    shape = CircleShape,
                    color = Color(0xFFFFF9EE),
                    contentColor = Color(0xFF24211D)
                ) {
                    Text(
                        text = dateLabel,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape)
                        .background(colors.inverseOnSurface.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(TipidIcons.Meal, contentDescription = null, tint = colors.inverseOnSurface)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Cook today", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Your meals for the day, in one place.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inverseOnSurface.copy(alpha = 0.82f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CookTodayMenu(meals: List<MealPlan>) {
    val grouped = remember(meals) { meals.groupBy { it.slot } }
    val slots = MealSlot.entries.filter { it in grouped }
    var preferredSlot by rememberSaveable { mutableStateOf<MealSlot?>(null) }
    val currentSlot = preferredSlot?.takeIf { it in slots } ?: slots.first()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TipidEyebrow(text = "Today's menu")
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slots.forEach { slot ->
                FilterChip(
                    selected = slot == currentSlot,
                    onClick = { preferredSlot = slot },
                    label = { Text(slot.cookTodayLabel()) }
                )
            }
        }

        AnimatedContent(targetState = currentSlot, label = "cookTodayMealSlot") { slot ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                grouped[slot].orEmpty().forEach { meal ->
                    key(meal.id) { CookTodayMeal(meal) }
                }
            }
        }
    }
}

@Composable
private fun CookTodayMeal(meal: MealPlan) {
    val colors = MaterialTheme.colorScheme
    TipidEditorialCard {
        TipidEyebrow(
            text = if (meal.servings == 1) "1 serving" else "${meal.servings} servings"
        )
        Text(meal.title, style = MaterialTheme.typography.titleLarge)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = colors.surfaceContainer
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Ingredients & method", style = MaterialTheme.typography.titleSmall)
                Text(
                    "No recipe is linked to this Calendar meal.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }

        val note = meal.note.orEmpty().trim()
        if (note.isNotEmpty()) {
            TipidEyebrow(text = "Calendar note")
            Text(note, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun CookTodayMessage(
    title: String,
    body: String,
    onRetry: (() -> Unit)? = null
) {
    TipidEditorialCard {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (onRetry != null) {
            TextButton(onClick = onRetry) { Text("Try again") }
        }
    }
}

private fun MealSlot.cookTodayLabel(): String = when (this) {
    MealSlot.BREAKFAST -> "Breakfast"
    MealSlot.LUNCH -> "Lunch"
    MealSlot.SNACK -> "Snack"
    MealSlot.DINNER -> "Dinner"
}
