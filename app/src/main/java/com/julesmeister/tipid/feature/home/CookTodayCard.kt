package com.julesmeister.tipid.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.julesmeister.tipid.feature.planner.MealQuickActions
import com.julesmeister.tipid.feature.planner.CookingHistoryEntry
import com.julesmeister.tipid.feature.grocery.MealThumbnail
import com.julesmeister.tipid.feature.planner.MealReactionViewModel
import com.julesmeister.tipid.data.local.cooking.MealReactionEntity
import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.MealSlot
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidListBadge
import com.julesmeister.tipid.ui.components.TipidListDensity
import com.julesmeister.tipid.ui.components.TipidListEmpty
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListIcon
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidSummaryStrip
import com.julesmeister.tipid.ui.components.TipidTabs
import com.julesmeister.tipid.ui.components.tipidPageColumnsFor
import com.julesmeister.tipid.ui.components.tipidScreenWidth
import com.julesmeister.tipid.ui.icons.TipidIcons
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow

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
                CookTodayRemovedBar(viewModel = viewModel)
                CookingHistoryEntry()

                when (val result = state) {
                    CookTodayState.Loading -> TipidListEmpty(
                        title = "Loading your meals",
                        message = "Checking your Calendar for today."
                    )
                    CookTodayState.Unavailable -> TipidListEmpty(
                        title = "Could not load your meals",
                        message = "Try loading your Calendar meals again.",
                        actionLabel = "Try again",
                        onAction = { retry += 1 }
                    )
                    is CookTodayState.Ready -> {
                        if (result.meals.isEmpty()) {
                            TipidListEmpty(
                                title = "Nothing on the menu yet",
                                message = "Plan a meal for today in Calendar and it will appear here."
                            )
                        } else {
                            CookTodayMenu(result.meals, onRemove = viewModel::removeTodayMeal)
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
private fun CookTodayMenu(meals: List<MealPlan>, onRemove: (MealPlan) -> Unit) {
    val grouped = remember(meals) { meals.groupBy { it.slot } }
    val slots = MealSlot.entries.filter { it in grouped }
    var preferredSlot by rememberSaveable { mutableStateOf<MealSlot?>(null) }
    val currentSlot = preferredSlot?.takeIf { it in slots } ?: slots.first()
    val totalServings = meals.sumOf { it.servings }
      val paneColumns = minOf(tipidPageColumnsFor(tipidScreenWidth()), slots.size)
    val withRecipe = meals.count { it.recipeId != null }
    val reactionModel: MealReactionViewModel = hiltViewModel()
    val reactions by reactionModel.reactions.collectAsStateWithLifecycle()
      val recipeFavorites: RecipeFavoritesViewModel = hiltViewModel()
      val savedRecipeIds by recipeFavorites.favoriteIds.collectAsStateWithLifecycle()
    var quickMeal by remember { mutableStateOf<MealPlan?>(null) }
      var openRecipeId by rememberSaveable { mutableStateOf<String?>(null) }
      val openRecipe = openRecipeId
      if (openRecipe != null) {
Box(modifier = Modifier.fillMaxWidth()) {
    DiscoverPantryRecipesView(
        onDashboard = { openRecipeId = null },
        initialRecipeId = openRecipe,
        onCloseRecipe = { openRecipeId = null }
    )
}
          return
      }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val active = quickMeal
        if (active != null) {
            val quickKey = cookTodayKey(active)
            MealQuickActions(
                title = active.title,
                subtitle = active.servings.toString() + " servings",
                seed = active.title.hashCode(),
                recipeId = active.recipeId,
                reaction = cookTodayReaction(active, reactions[quickKey], savedRecipeIds),
                onToggleFavorite = {
                      val linked = active.recipeId
                      if (linked != null) {
                          recipeFavorites.toggle(linked)
                      } else {
                          reactionModel.toggleFavorite(quickKey, active.title)
                      }
                  },
                onRate = { stars, review ->
                    reactionModel.rate(quickKey, active.title, stars, review)
                    quickMeal = null
                },
                onClearRating = {
                    reactionModel.clearRating(quickKey)
                    quickMeal = null
                },
                onDismiss = { quickMeal = null }
            )
        }
        TipidSummaryStrip(
            metrics = listOf(
                meals.size.toString() to (if (meals.size == 1) "meal" else "meals"),
                totalServings.toString() to (if (totalServings == 1) "serving" else "servings"),
                withRecipe.toString() to "with recipe"
            )
        )

        if (slots.size > 1 && paneColumns <= 1) {
            TipidTabs(
                tabs = slots.map { it.cookTodayLabel() },
                selectedIndex = slots.indexOf(currentSlot),
                onSelect = { preferredSlot = slots[it] },
                counts = slots.map { grouped[it]?.size }
            )
        }

if (paneColumns > 1) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        for (column in 0 until paneColumns) {
            Column(
                modifier = Modifier.weight(if (column == 0) (if (paneColumns >= 3) 1.8f else 1.7f) else 1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                slots.forEachIndexed { slotIndex, slot ->
                    if (slotIndex % paneColumns == column) {
                        CookTodaySlotGroup(
                            slot = slot,
                            rows = grouped[slot].orEmpty(),
                            reactions = reactions,
                            savedRecipeIds = savedRecipeIds,
                            onLongPress = { quickMeal = it },
                            onOpenRecipe = { openRecipeId = it },
                            onRemove = onRemove
                        )
                    }
                }
            }
        }
    }
} else {
    AnimatedContent(targetState = currentSlot, label = "cookTodayMealSlot") { slot ->
        CookTodaySlotGroup(
            slot = slot,
            rows = grouped[slot].orEmpty(),
            reactions = reactions,
            savedRecipeIds = savedRecipeIds,
            onLongPress = { quickMeal = it },
            onOpenRecipe = { openRecipeId = it },
            onRemove = onRemove
        )
    }
}
    }
}

@Composable
private fun CookTodayMealRow(
    meal: MealPlan,
    showDivider: Boolean,
    favorite: Boolean,
    onLongPress: () -> Unit,
      onOpenRecipe: (String) -> Unit
) {
    val hasRecipe = meal.recipeId != null
    val servings = if (meal.servings == 1) "1 serving" else "${meal.servings} servings"
    val note = meal.note.orEmpty().trim()
    val tone = if (hasRecipe) TipidListTone.Positive else TipidListTone.Neutral
    TipidListItem(
        title = meal.title,
        overline = if (favorite) "\u2665 " + servings else servings,
        supporting = if (note.isNotEmpty()) {
            note
        } else if (hasRecipe) {
            "Tap to open the recipe"
        } else {
            "No recipe linked to this meal"
        },
        leading = { MealThumbnail(recipeId = meal.recipeId, seed = meal.title.hashCode(), size = 44.dp, description = meal.title) },
        trailing = {
            TipidListBadge(text = if (hasRecipe) "Recipe" else "No recipe", tone = tone)
        },
        density = TipidListDensity.Comfortable,
        showDivider = showDivider,
          onClick = { val id = meal.recipeId; if (id != null) onOpenRecipe(id) },
            onLongClick = onLongPress
    )
}

private fun MealSlot.cookTodayLabel(): String = when (this) {
    MealSlot.BREAKFAST -> "Breakfast"
    MealSlot.LUNCH -> "Lunch"
    MealSlot.SNACK -> "Snack"
    MealSlot.DINNER -> "Dinner"
}

private fun cookTodayKey(meal: MealPlan): String =
    if (meal.recipeId != null) "recipe:" + meal.recipeId.toString()
    else "plan:" + meal.id.toString()

private fun cookTodayReaction(
    meal: MealPlan,
    stored: MealReactionEntity?,
    savedRecipeIds: Set<String>
): MealReactionEntity {
    val linked = meal.recipeId
    val favorite = if (linked != null) linked in savedRecipeIds else stored?.favorite == true
    return stored?.copy(favorite = favorite)
        ?: MealReactionEntity(cookTodayKey(meal), meal.title, favorite, 0, null, 0L)
}

@Composable
private fun CookTodaySlotGroup(
    slot: MealSlot,
    rows: List<MealPlan>,
    reactions: Map<String, MealReactionEntity>,
    savedRecipeIds: Set<String>,
    onRemove: (MealPlan) -> Unit,
    onLongPress: (MealPlan) -> Unit,
    onOpenRecipe: (String) -> Unit
) {
    TipidListGroup(title = slot.cookTodayLabel(), count = rows.size) {
        rows.forEachIndexed { index, meal ->
            key(meal.id) {
            CookTodaySwipeRow(meal = meal, onRemove = onRemove) {
                CookTodayMealRow(
                    meal = meal,
                    showDivider = index < rows.lastIndex,
                    favorite = cookTodayReaction(
                        meal,
                        reactions[cookTodayKey(meal)],
                        savedRecipeIds
                    ).favorite,
                    onLongPress = { onLongPress(meal) },
                    onOpenRecipe = onOpenRecipe
                )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CookTodaySwipeRow(meal: MealPlan, onRemove: (MealPlan) -> Unit, content: @Composable () -> Unit) {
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
    val corner by animateDpAsState(if (active) 18.dp else 0.dp, tween(160), label = "cookTodaySwipeCorner")
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = { CookTodaySwipeBackground(armed = armed, active = active) }
    ) {
        Box(modifier = Modifier.clip(RoundedCornerShape(corner)).background(MaterialTheme.colorScheme.surface)) {
            content()
        }
    }
}

@Composable
private fun CookTodaySwipeBackground(armed: Boolean, active: Boolean) {
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        targetValue = if (armed) colors.error else if (active) colors.errorContainer else Color.Transparent,
        animationSpec = tween(180), label = "cookTodaySwipeFill"
    )
    val ink = if (armed) colors.onError else colors.onErrorContainer
    val iconScale by animateFloatAsState(
        targetValue = if (armed) 1.12f else 0.86f, animationSpec = tween(180), label = "cookTodaySwipeIcon"
    )
    Box(
        modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp)).background(fill).padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        if (active) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (armed) "Release to remove" else "Remove from today",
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

@Composable
private fun CookTodayRemovedBar(viewModel: HomeViewModel) {
    val removed by viewModel.removedMeal.collectAsStateWithLifecycle()
    var shown by remember { mutableStateOf<MealPlan?>(null) }
    LaunchedEffect(removed) {
        if (removed != null) {
            shown = removed
            delay(7_000L)
            viewModel.dismissRemovedTodayMeal()
        }
    }
    AnimatedVisibility(
        visible = removed != null,
        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
        exit = fadeOut(tween(140)) + shrinkVertically(tween(200))
    ) {
        val last = shown
        if (last != null) {
            val colors = MaterialTheme.colorScheme
            Surface(
                modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                color = colors.inverseSurface, contentColor = colors.inverseOnSurface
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
                            text = last.slot.cookTodayLabel() + " \u00B7 today. Recipe and ratings kept.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inverseOnSurface.copy(alpha = 0.75f)
                        )
                    }
                    TextButton(onClick = viewModel::undoRemoveTodayMeal) {
                        Text(text = "Undo", color = colors.inversePrimary)
                    }
                }
            }
        }
    }
}
