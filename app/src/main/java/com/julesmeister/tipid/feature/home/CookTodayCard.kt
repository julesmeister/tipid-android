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
                            onOpenRecipe = { openRecipeId = it }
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
            onOpenRecipe = { openRecipeId = it }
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
        leading = { TipidListIcon(icon = TipidIcons.Meal, tone = tone) },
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
    onLongPress: (MealPlan) -> Unit,
    onOpenRecipe: (String) -> Unit
) {
    TipidListGroup(title = slot.cookTodayLabel(), count = rows.size) {
        rows.forEachIndexed { index, meal ->
            key(meal.id) {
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
