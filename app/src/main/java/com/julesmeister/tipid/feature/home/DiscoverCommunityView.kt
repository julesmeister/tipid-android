package com.julesmeister.tipid.feature.home
import androidx.compose.runtime.collectAsState
import com.julesmeister.tipid.feature.planner.MealRatingViewModel
import com.julesmeister.tipid.feature.planner.MealQuickActions
import com.julesmeister.tipid.feature.planner.MealReactionViewModel
import com.julesmeister.tipid.feature.planner.RatingStars
import com.julesmeister.tipid.ui.components.TipidSummaryStrip
import com.julesmeister.tipid.ui.components.TipidListGrid
import com.julesmeister.tipid.ui.components.tipidGridColumnsFor
import com.julesmeister.tipid.ui.components.tipidPageColumnsFor
import com.julesmeister.tipid.ui.components.tipidScreenWidth
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListEmpty
import com.julesmeister.tipid.ui.components.TipidListDot
import androidx.activity.compose.BackHandler

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEyebrow
import java.util.Locale

/*
 * Presentation-only Community prototype.
 *
 * Every record below is synthetic demo content. No record represents a real
 * person, household, transaction, store observation, review, or backend result.
 * Replace CommunityDemoData with GraphQL-backed data later.
 */
private data class KitchenRating(
    val name: String,
    val stars: Int,
    val review: String?,
    val at: Long
)

private enum class CommunityTab(
    val label: String,
    val accent: Color
) {
    MEALS("Meals", Color(0xFFB87968)),
    GROCERIES("Groceries", Color(0xFF78966D)),
    BUDGETS("Budgets", Color(0xFFB89B61)),
    RATINGS("Ratings", Color(0xFF7892AA))
}

private data class DemoMeal(
    val id: String,
    val title: String,
    val category: String,
    val rating: Double,
    val ratingCount: Int,
    val costPerServing: Int,
    val pantryMatch: Int,
    val servings: Int,
    val repeatPercent: Int,
    val ingredients: List<String>,
    val steps: List<String>,
    val review: String,
    val seed: Int
)

private data class DemoBasket(
    val id: String,
    val title: String,
    val household: String,
    val store: String,
    val date: String,
    val total: Int,
    val itemCount: Int,
    val saved: Int,
    val categories: List<Pair<String, Int>>,
    val highlights: List<String>,
    val seed: Int
)

private data class DemoBudget(
    val household: String,
    val size: Int,
    val low: Int,
    val high: Int,
    val meals: Int,
    val emphasis: String,
    val note: String
)

private data class DemoRating(
    val id: String,
    val meal: String,
    val rating: Double,
    val count: Int,
    val repeatPercent: Int,
    val tag: String,
    val comment: String,
    val seed: Int
)

private object CommunityDemoData {

    val meals = listOf(
        DemoMeal(
            id = "adobo",
            title = "Chicken adobo",
            category = "Weeknight favorite",
            rating = 4.8,
            ratingCount = 128,
            costPerServing = 72,
            pantryMatch = 92,
            servings = 4,
            repeatPercent = 94,
            ingredients = listOf(
                "Chicken thighs · 750 g",
                "Soy sauce · 1/3 cup",
                "Vinegar · 1/4 cup",
                "Garlic · 6 cloves",
                "Bay leaves · 3"
            ),
            steps = listOf(
                "Brown the chicken lightly in a wide pan.",
                "Add garlic, soy sauce, vinegar and bay leaves.",
                "Simmer covered until the chicken is tender.",
                "Uncover and reduce the sauce until glossy."
            ),
            review = "Easy to stretch with rice and the leftovers reheat well.",
            seed = 31
        ),
        DemoMeal(
            id = "sinigang",
            title = "Pork sinigang",
            category = "Comfort meal",
            rating = 4.7,
            ratingCount = 96,
            costPerServing = 88,
            pantryMatch = 81,
            servings = 5,
            repeatPercent = 91,
            ingredients = listOf(
                "Pork belly · 700 g",
                "Tomatoes · 3",
                "Radish · 1",
                "String beans · 150 g",
                "Tamarind soup base · 1 pack"
            ),
            steps = listOf(
                "Simmer pork until tender and skim the broth.",
                "Add tomatoes and radish until nearly soft.",
                "Season the broth with tamarind soup base.",
                "Add beans last so the vegetables stay bright."
            ),
            review = "A reliable rainy-day meal with plenty of vegetables.",
            seed = 47
        ),
        DemoMeal(
            id = "stir-fry",
            title = "Vegetable stir-fry",
            category = "Use-it-up meal",
            rating = 4.5,
            ratingCount = 74,
            costPerServing = 49,
            pantryMatch = 100,
            servings = 3,
            repeatPercent = 89,
            ingredients = listOf(
                "Carrots · 2",
                "Cabbage · 1/2 head",
                "Bell pepper · 1",
                "Garlic · 4 cloves",
                "Soy sauce · 2 tbsp"
            ),
            steps = listOf(
                "Slice vegetables into similar sizes.",
                "Cook garlic briefly in a very hot pan.",
                "Add firm vegetables before tender vegetables.",
                "Season and toss until crisp-tender."
            ),
            review = "Useful for clearing vegetables before the next shop.",
            seed = 63
        ),
        DemoMeal(
            id = "omelette",
            title = "Tomato egg omelette",
            category = "Quick breakfast",
            rating = 4.4,
            ratingCount = 51,
            costPerServing = 34,
            pantryMatch = 96,
            servings = 2,
            repeatPercent = 87,
            ingredients = listOf(
                "Eggs · 4",
                "Tomatoes · 2",
                "Onion · 1/2",
                "Oil · 1 tbsp"
            ),
            steps = listOf(
                "Whisk eggs with a pinch of salt.",
                "Soften the onion and tomatoes.",
                "Pour in eggs and cook over medium heat.",
                "Fold when the center is almost set."
            ),
            review = "Fast, affordable and good with leftover rice.",
            seed = 79
        )
    )

    val baskets = listOf(
        DemoBasket(
            id = "family-week",
            title = "Family weekly shop",
            household = "4-person household",
            store = "Demo Supermarket North",
            date = "24 Nov",
            total = 2430,
            itemCount = 27,
            saved = 310,
            categories = listOf(
                "Produce" to 620,
                "Protein" to 840,
                "Pantry" to 510,
                "Other" to 460
            ),
            highlights = listOf(
                "Swapped chicken breast for thighs",
                "Chose seasonal vegetables",
                "Used rice already in the pantry"
            ),
            seed = 112
        ),
        DemoBasket(
            id = "two-person",
            title = "Compact midweek shop",
            household = "2-person household",
            store = "Demo Market Central",
            date = "26 Nov",
            total = 1260,
            itemCount = 16,
            saved = 185,
            categories = listOf(
                "Produce" to 390,
                "Protein" to 430,
                "Pantry" to 280,
                "Other" to 160
            ),
            highlights = listOf(
                "Selected loose produce",
                "Skipped duplicate pantry staples",
                "Planned three use-it-up meals"
            ),
            seed = 128
        ),
        DemoBasket(
            id = "student",
            title = "Budget meal-prep basket",
            household = "1-person household",
            store = "Demo Grocery East",
            date = "22 Nov",
            total = 845,
            itemCount = 12,
            saved = 140,
            categories = listOf(
                "Produce" to 225,
                "Protein" to 280,
                "Pantry" to 240,
                "Other" to 100
            ),
            highlights = listOf(
                "Covered five lunches",
                "Reused pantry seasonings",
                "Bought store-brand oats"
            ),
            seed = 144
        )
    )

    val budgets = listOf(
        DemoBudget(
            household = "Solo household",
            size = 1,
            low = 900,
            high = 1500,
            meals = 12,
            emphasis = "Meal prep",
            note = "Batch cooking and pantry staples keep the range steady."
        ),
        DemoBudget(
            household = "Two-person household",
            size = 2,
            low = 1600,
            high = 2600,
            meals = 18,
            emphasis = "Balanced",
            note = "Most spending goes to produce and protein."
        ),
        DemoBudget(
            household = "Four-person household",
            size = 4,
            low = 2600,
            high = 4200,
            meals = 24,
            emphasis = "Family staples",
            note = "Large packs help when the full quantity is used."
        )
    )

    val ratings = listOf(
        DemoRating(
            id = "rating-adobo",
            meal = "Chicken adobo",
            rating = 4.8,
            count = 128,
            repeatPercent = 94,
            tag = "Easy weeknight meal",
            comment = "The sauce thickened nicely and the leftovers were even better.",
            seed = 201
        ),
        DemoRating(
            id = "rating-sinigang",
            meal = "Pork sinigang",
            rating = 4.7,
            count = 96,
            repeatPercent = 91,
            tag = "Comfort favorite",
            comment = "Adding more vegetables made the meal feel generous without raising the cost much.",
            seed = 217
        ),
        DemoRating(
            id = "rating-stir-fry",
            meal = "Vegetable stir-fry",
            rating = 4.5,
            count = 74,
            repeatPercent = 89,
            tag = "Best pantry clear-out",
            comment = "Flexible enough to use whatever vegetables were left.",
            seed = 233
        )
    )
}

@Composable
internal fun DiscoverCommunityView(
    onDashboard: () -> Unit
) {
    var tab by rememberSaveable {
        mutableStateOf(CommunityTab.MEALS)
    }
    var communityQuery by rememberSaveable { mutableStateOf("") }
    var openMealId by rememberSaveable { mutableStateOf<String?>(null) }
    val openMeal = CommunityDemoData.meals.firstOrNull { it.id == openMealId }
    BackHandler(enabled = openMeal != null) { openMealId = null }
    val reactionModel: MealReactionViewModel =
        androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()
    val reactions by reactionModel.reactions.collectAsState()
    var quickMealId by rememberSaveable { mutableStateOf<String?>(null) }
    val quickMeal = CommunityDemoData.meals.firstOrNull { it.id == quickMealId }
    if (quickMeal != null) {
        val quickKey = "community:" + quickMeal.id
        MealQuickActions(
            title = quickMeal.title,
            subtitle = quickMeal.category,
            seed = quickMeal.seed,
            reaction = reactions[quickKey],
            onToggleFavorite = { reactionModel.toggleFavorite(quickKey, quickMeal.title) },
            onRate = { stars, review ->
                reactionModel.rate(quickKey, quickMeal.title, stars, review)
                quickMealId = null
            },
            onClearRating = {
                reactionModel.clearRating(quickKey)
                quickMealId = null
            },
            onDismiss = { quickMealId = null }
        )
    }
    if (openMeal != null) {
        CommunityMealScreen(
            meal = openMeal,
            onBack = { openMealId = null },
            onQuick = { quickMealId = openMeal.id }
        )
        return
    }


    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CommunityHero(onDashboard = onDashboard)

        DiscoverSearchField(
            query = communityQuery,
            onQueryChange = { communityQuery = it },
            placeholder = "Search meals, ingredients, baskets, ratings"
        )

        if (communityQuery.isBlank()) {
            DiscoverSearchSuggestions(
                label = "Try",
                suggestions = CommunitySearchSuggestions,
                onPick = { communityQuery = it }
            )
        } else {
            DiscoverSearchResults(
                query = communityQuery,
                hits = communitySearchHits(communityQuery),
                emptyHint = "Try an ingredient, a store, a household size or a meal name.",
                onOpen = { hit ->
                    tab = CommunityTab.valueOf(hit.group)
                    if (hit.group == CommunityTab.MEALS.name) openMealId = hit.id
                    communityQuery = ""
                }
            )
        }
        if (communityQuery.isBlank())
        CommunityTabRail(
            selected = tab,
            onSelect = { tab = it }
        )

        DemoNotice()

        if (communityQuery.isBlank())
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                fadeIn(tween(220, delayMillis = 50)) togetherWith
                    fadeOut(tween(120))
            },
            label = "communityGalleryTab"
        ) { selected ->
            when (selected) {
                CommunityTab.MEALS -> MealsGallery(
                      onOpenMeal = { openMealId = it },
                      onQuick = { quickMealId = it },
                      favorites = reactions.values.filter { it.favorite }
                          .map { it.mealKey }.toSet()
                  )
                CommunityTab.GROCERIES -> GroceryGallery()
                CommunityTab.BUDGETS -> BudgetGallery()
                CommunityTab.RATINGS -> Column(
                      verticalArrangement = Arrangement.spacedBy(16.dp)
                  ) {
                      MyKitchenRatings()
                      RatingsGallery()
                  }
            }
        }

        CommunityPrivacyCard()
    }
}

@Composable
private fun CommunityHero(
    onDashboard: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.inverseSurface,
        contentColor = colors.inverseOnSurface
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COMMUNITY",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.4.sp,
                    color = colors.inverseOnSurface.copy(alpha = 0.68f),
                    modifier = Modifier.weight(1f)
                )

                CommunityPill(
                    text = "Dashboard",
                    dark = true,
                    onClick = onDashboard
                )
            }

            Text(
                text = "Learn from other kitchens",
                style = MaterialTheme.typography.headlineSmall
            )

            Text(
                text = "Browse demo meals, baskets, budget ranges and ratings while the live community service is being built.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inverseOnSurface.copy(alpha = 0.82f)
            )
        }
    }
}

@Composable
private fun DemoNotice() {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colors.tertiaryContainer,
        contentColor = colors.onTertiaryContainer
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(colors.tertiary)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Demo community",
                    style = MaterialTheme.typography.titleSmall
                )

                Text(
                    text = "Synthetic examples for UI testing. No card represents a real household or backend result.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun CommunityTabRail(
    selected: CommunityTab,
    onSelect: (CommunityTab) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .clip(CircleShape)
            .background(colors.surfaceContainer)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CommunityTab.entries.forEach { option ->
            val active = option == selected

            val container by animateColorAsState(
                targetValue =
                    if (active) colors.onBackground
                    else Color.Transparent,
                animationSpec = tween(180),
                label = "communityTabContainer"
            )

            val content by animateColorAsState(
                targetValue =
                    if (active) colors.background
                    else colors.onSurface,
                animationSpec = tween(180),
                label = "communityTabContent"
            )

            Box(
                modifier = Modifier
                    .width(104.dp)
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(container)
                    .selectable(
                        selected = active,
                        role = Role.Tab,
                        onClick = { onSelect(option) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = content,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MealsGallery(
    onOpenMeal: (String) -> Unit,
    onQuick: (String) -> Unit,
    favorites: Set<String>
) {
      var onlyFavorites by rememberSaveable { mutableStateOf(false) }
      val shown = if (onlyFavorites) {
          CommunityDemoData.meals.filter { ("community:" + it.id) in favorites }
      } else {
          CommunityDemoData.meals
      }
      val favoriteCount = CommunityDemoData.meals.count { ("community:" + it.id) in favorites }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GalleryHeading(
            eyebrow = "Shared meals",
            title = "Popular in demo kitchens",
            supporting = "Tap a meal to open its recipe and household feedback."
        )
        CommunityPill(
              text = (if (onlyFavorites) "Showing favorites" else "Favorites") +
                  " (" + favoriteCount + ")",
              dark = false,
              onClick = { onlyFavorites = !onlyFavorites }
          )
          if (shown.isEmpty()) {
              TipidListEmpty(
                  title = "No favorite meals yet",
                  message = "Long-press a meal and tap the heart to save it here."
              )
          }
          shown.chunked(tipidGridColumnsFor(tipidScreenWidth())).forEach { rowMeals ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                rowMeals.forEach { meal ->
                    MealGalleryCard(
                        meal = meal,
                        selected = false,
                        onClick = { onOpenMeal(meal.id) },
                          onLongClick = { onQuick(meal.id) },
                          favorite = ("community:" + meal.id) in favorites,
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(tipidGridColumnsFor(tipidScreenWidth()) - rowMeals.size) {
                    Box(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private fun splitIngredient(row: String): Pair<String, String?> {
    val tokens = row.trim().split(" ").filter { it.isNotBlank() }
    val at = tokens.indexOfFirst { it.first().isDigit() }
    if (at <= 0) return Pair(row.trim(), null)
    val name = tokens.take(at).filter { token -> token.any { it.isLetterOrDigit() } }
        .joinToString(" ")
    return Pair(name.ifBlank { row.trim() }, tokens.drop(at).joinToString(" "))
}

@Composable
private fun CommunityMealScreen(
    meal: DemoMeal,
    onBack: () -> Unit,
    onQuick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val hasRecipe = meal.ingredients.isNotEmpty() || meal.steps.isNotEmpty()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                TipidEyebrow(text = meal.category)
                Text(
                    text = meal.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onBackground
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  CommunityPill(text = "Rate", dark = false, onClick = onQuick)
                  CommunityPill(text = "Back to meals", dark = false, onClick = onBack)
              }
        }
        Box(modifier = Modifier.fillMaxWidth().height(150.dp).clip(MaterialTheme.shapes.large)) {
            TipidArtwork(modifier = Modifier.fillMaxSize(), seed = meal.seed)
        }
        Text(
            text = meal.servings.toString() + " servings \u00B7 \u20B1" +
                meal.costPerServing + "/serving",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )
        TipidSummaryStrip(
            metrics = listOf(
                String.format(Locale.US, "%.1f", meal.rating) to (meal.ratingCount.toString() + " ratings"),
                (meal.pantryMatch.toString() + "%") to "pantry match",
                (meal.repeatPercent.toString() + "%") to "cook again"
            )
        )
        if (hasRecipe) {
            if (meal.ingredients.isNotEmpty()) {
                TipidListGroup(title = "Ingredients", count = meal.ingredients.size) {
                    meal.ingredients.forEachIndexed { index, row ->
                        val parts = splitIngredient(row)
                        TipidListItem(
                            title = parts.first,
                            value = parts.second.orEmpty(),
                            leading = { TipidListDot(tone = TipidListTone.Positive) },
                            showDivider = index < meal.ingredients.lastIndex
                        )
                    }
                }
            }
            if (meal.steps.isNotEmpty()) {
                TipidListGroup(title = "Method", count = meal.steps.size) {
                    meal.steps.forEachIndexed { index, step ->
                        TipidListItem(
                            title = "Step " + (index + 1),
                            supporting = step,
                            leading = { TipidListDot(tone = TipidListTone.Neutral) },
                            showDivider = index < meal.steps.lastIndex
                        )
                    }
                }
            }
        } else {
            TipidListEmpty(
                title = "No recipe shared yet",
                message = "This household has not added ingredients or a method for this meal."
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = colors.surfaceContainer
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TipidEyebrow(text = "Demo household note")
                Text(
                    text = meal.review,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface
                )
            }
        }
        DemoNotice()
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun MealGalleryCard(
    meal: DemoMeal,
    selected: Boolean,
    favorite: Boolean = false,
    onLongClick: () -> Unit = {},
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                  onLongClick = onLongClick
            ),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(
            width = 1.dp,
            color =
                if (selected) CommunityTab.MEALS.accent
                else colors.outlineVariant
        ),
        shadowElevation = 0.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.18f)
            ) {
                TipidArtwork(
                    modifier = Modifier.fillMaxSize(),
                    seed = meal.seed
                )

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    shape = CircleShape,
                    color = Color(0xFFF7F2E8),
                    contentColor = Color(0xFF27231E)
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "%.1f ★",
                            meal.rating
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(
                            horizontal = 9.dp,
                            vertical = 5.dp
                        )
                    )
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                TipidEyebrow(text = if (favorite) "\u2665 " + meal.category else meal.category)

                Text(
                    text = meal.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "₱${meal.costPerServing}/serving",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface
                )

                Text(
                    text = "${meal.pantryMatch}% pantry match",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MealDetailCard(
    meal: DemoMeal
) {
    val colors = MaterialTheme.colorScheme
    val accent = CommunityTab.MEALS.accent

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(
            width = 1.dp,
            color = accent.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    TipidEyebrow(text = "Demo recipe")

                    Text(
                        text = meal.title,
                        style = MaterialTheme.typography.titleLarge
                    )
                }

                CommunityPill(
                    text = "${meal.servings} servings",
                    dark = false,
                    onClick = null
                )
            }

            MetricStrip(
                metrics = listOf(
                    "${meal.rating}" to "${meal.ratingCount} ratings",
                    "${meal.pantryMatch}%" to "pantry match",
                    "${meal.repeatPercent}%" to "cook again"
                )
            )

            DetailSection(
                title = "Ingredients",
                rows = meal.ingredients
            )

            DetailSection(
                title = "Method",
                rows = meal.steps,
                numbered = true
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = colors.surfaceContainer
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TipidEyebrow(text = "Demo household note")

                    Text(
                        text = meal.review,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun GroceryGallery() {
    var expandedId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GalleryHeading(
            eyebrow = "Shared groceries",
            title = "Demo household baskets",
            supporting = "Compare basket structure, category spending and saving choices."
        )

        CommunityDemoData.baskets.forEach { basket ->
            key(basket.id) {
                GroceryBasketCard(
                    basket = basket,
                    expanded = basket.id == expandedId,
                    onClick = {
                        expandedId =
                            if (expandedId == basket.id) {
                                null
                            } else {
                                basket.id
                            }
                    }
                )
            }
        }
    }
}

@Composable
private fun GroceryBasketCard(
    basket: DemoBasket,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val accent = CommunityTab.GROCERIES.accent

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(
                role = Role.Button,
                onClick = onClick
            ),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(
            width = 1.dp,
            color =
                if (expanded) accent
                else colors.outlineVariant
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
            ) {
                TipidArtwork(
                    modifier = Modifier.fillMaxSize(),
                    seed = basket.seed
                )

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    shape = CircleShape,
                    color = Color(0xFFF7F2E8),
                    contentColor = Color(0xFF27231E)
                ) {
                    Text(
                        text = basket.household,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(
                            horizontal = 10.dp,
                            vertical = 5.dp
                        )
                    )
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = basket.title,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text(
                            text = "${basket.store} · ${basket.date}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }

                    Text(
                        text = "₱${formatInteger(basket.total)}",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CommunityPill(
                        text = "${basket.itemCount} items",
                        dark = false,
                        onClick = null
                    )

                    CommunityPill(
                        text = "Saved ₱${formatInteger(basket.saved)}",
                        dark = false,
                        onClick = null
                    )
                }

                if (expanded) {
                    HorizontalDivider(
                        color = colors.outlineVariant
                    )

                    TipidEyebrow(text = "Category spend")

                    basket.categories.forEachIndexed {
                            index,
                            category ->
                        CategorySpendRow(
                            name = category.first,
                            amount = category.second,
                            total = basket.total,
                            accent = accent
                        )

                        if (index < basket.categories.lastIndex) {
                            HorizontalDivider(
                                color = colors.outlineVariant
                            )
                        }
                    }

                    TipidEyebrow(text = "What helped")

                    basket.highlights.forEach { highlight ->
                        BulletRow(
                            text = highlight,
                            accent = accent
                        )
                    }
                } else {
                    Text(
                        text = "Tap to inspect this demo basket",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetGallery() {
    val accent = CommunityTab.BUDGETS.accent

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GalleryHeading(
            eyebrow = "Shared budgets",
            title = "Demo weekly spending ranges",
            supporting = "Grouped examples show useful comparisons without exposing exact household budgets."
        )

val budgetColumns = tipidPageColumnsFor(tipidScreenWidth())
if (budgetColumns == 1) {
    CommunityDemoData.budgets.forEach { budget ->
        BudgetRangeCard(budget = budget, accent = accent)
    }
} else {
    TipidListGrid(items = CommunityDemoData.budgets, columns = budgetColumns) { budget ->
        BudgetRangeCard(budget = budget, accent = accent)
    }
}

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TipidEyebrow(text = "Privacy model")

                Text(
                    text = "Live community budgets should use broad ranges and household-size groups. Exact totals and receipt details remain private.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BudgetRangeCard(
    budget: DemoBudget,
    accent: Color
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(
            1.dp,
            colors.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = budget.household,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "${budget.size}-person comparison group",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                CommunityPill(
                    text = budget.emphasis,
                    dark = false,
                    onClick = null
                )
            }

            Text(
                text = "₱${formatInteger(budget.low)} – ₱${formatInteger(budget.high)}",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onSurface
            )

            RangeBar(
                startShare = 0.18f,
                endShare = 0.78f,
                accent = accent
            )

            MetricStrip(
                metrics = listOf(
                    "${budget.meals}" to "meals/week",
                    "₱${formatInteger(budget.low / budget.meals)}+" to "per meal",
                    "${budget.size}" to "people"
                )
            )

            Text(
                text = budget.note,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MyKitchenRatings() {
    val model: MealRatingViewModel =
        androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()
    val cooked by model.ratings.collectAsState()
      val reactionModel: MealReactionViewModel =
          androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()
      val quick by reactionModel.reactions.collectAsState()
      val recipeFavModel: RecipeFavoritesViewModel =
          androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()
      val recipeFavorites by recipeFavModel.favoriteRecipes.collectAsState()
      val favorites = (quick.values.filter { it.favorite && !it.mealKey.startsWith("recipe:") } +
          recipeFavorites.map {
              com.julesmeister.tipid.data.local.cooking.MealReactionEntity(
                  "recipe:" + it.id, it.name, true, 0, null, 0L
              )
          })
          .sortedByDescending { it.updatedAtEpochMillis }
      val mine = (
          cooked.map { KitchenRating(it.recipeName, it.stars, it.review, it.updatedAtEpochMillis) } +
              quick.values.filter { it.stars in 1..5 && !it.mealKey.startsWith("cooked:") }
                  .map { KitchenRating(it.title, it.stars, it.review, it.updatedAtEpochMillis) }
          ).sortedByDescending { it.at }
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TipidEyebrow(text = "Your kitchen")
            if (mine.isEmpty()) {
                Text(
                    text = "Rate a cooked meal, or long-press any meal, and it appears here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            } else {
                val average = mine.map { it.stars }.average()
                Text(
                    text = String.format(
                        Locale.US,
                        "%.1f average from %d rated meals",
                        average,
                        mine.size
                    ),
                    style = MaterialTheme.typography.titleMedium
                )
                mine.take(5).forEach { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            RatingStars(stars = item.stars)
                        }
                        val note = item.review
                        if (note != null) {
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
              if (favorites.isNotEmpty()) {
                  TipidEyebrow(text = "Favorites (" + favorites.size + ")")
                  favorites.take(8).forEach { fav ->
                      Text(
                          text = "\u2665 " + fav.title,
                          style = MaterialTheme.typography.bodyMedium
                      )
                  }
              }
            Text(
                text = "Stored on this device. Nothing is shared until live community sharing arrives.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RatingsGallery() {
    val accent = CommunityTab.RATINGS.accent

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GalleryHeading(
            eyebrow = "Shared ratings",
            title = "Most loved in the demo",
            supporting = "Ratings, repeat intent and practical notes from synthetic community examples."
        )

val ratingColumns = tipidPageColumnsFor(tipidScreenWidth())
if (ratingColumns == 1) {
    CommunityDemoData.ratings.forEach { rating ->
        RatingCard(rating = rating, accent = accent)
    }
} else {
    TipidListGrid(items = CommunityDemoData.ratings, columns = ratingColumns) { rating ->
        RatingCard(rating = rating, accent = accent)
    }
}
    }
}

@Composable
private fun RatingCard(
    rating: DemoRating,
    accent: Color
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(
            1.dp,
            colors.outlineVariant
        )
    ) {
        Row {
            Box(
                modifier = Modifier
                    .width(104.dp)
                    .aspectRatio(0.80f)
            ) {
                TipidArtwork(
                    modifier = Modifier.fillMaxSize(),
                    seed = rating.seed
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                TipidEyebrow(text = rating.tag)

                Text(
                    text = rating.meal,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = String.format(
                        Locale.US,
                        "%.1f ★ · %d ratings",
                        rating.rating,
                        rating.count
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface
                )

                Text(
                    text = "${rating.repeatPercent}% would cook again",
                    style = MaterialTheme.typography.bodySmall,
                    color = accent
                )

                Text(
                    text = "“${rating.comment}”",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GalleryHeading(
    eyebrow: String,
    title: String,
    supporting: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TipidEyebrow(text = eyebrow)

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = supporting,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MetricStrip(
    metrics: List<Pair<String, String>>
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        metrics.forEachIndexed { index, metric ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = metric.first,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = metric.second,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1
                )
            }

            if (index < metrics.lastIndex) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(30.dp)
                        .background(colors.outlineVariant)
                )
            }
        }
    }
}

@Composable
private fun DetailSection(
    title: String,
    rows: List<String>,
    numbered: Boolean = false
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TipidEyebrow(text = title)

        rows.forEachIndexed { index, row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            CommunityTab.MEALS.accent.copy(
                                alpha = 0.16f
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text =
                            if (numbered) {
                                (index + 1).toString()
                            } else {
                                "•"
                            },
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                Text(
                    text = row,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CategorySpendRow(
    name: String,
    amount: Int,
    total: Int,
    accent: Color
) {
    val share =
        if (total <= 0) {
            0f
        } else {
            (amount.toFloat() / total.toFloat())
                .coerceIn(0f, 1f)
        }

    Column(
        modifier = Modifier.padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = "₱${formatInteger(amount)}",
                style = MaterialTheme.typography.labelLarge
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHigh
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(share)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
    }
}

@Composable
private fun RangeBar(
    startShare: Float,
    endShare: Float,
    accent: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(9.dp)
            .clip(CircleShape)
            .background(
                MaterialTheme.colorScheme.surfaceContainerHigh
            )
    ) {
        Row(
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .weight(startShare.coerceAtLeast(0.01f))
                    .fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .weight(
                        (endShare - startShare)
                            .coerceAtLeast(0.01f)
                    )
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(accent)
            )

            Box(
                modifier = Modifier
                    .weight(
                        (1f - endShare)
                            .coerceAtLeast(0.01f)
                    )
                    .fillMaxSize()
            )
        }
    }
}

@Composable
private fun BulletRow(
    text: String,
    accent: Color
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(accent)
        )

        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CommunityPill(
    text: String,
    dark: Boolean,
    onClick: (() -> Unit)?
) {
    val colors = MaterialTheme.colorScheme

    val container =
        if (dark) {
            colors.inverseOnSurface.copy(alpha = 0.12f)
        } else {
            colors.surfaceContainer
        }

    val content =
        if (dark) {
            colors.inverseOnSurface
        } else {
            colors.onSurface
        }

    val base = Modifier
        .clip(CircleShape)
        .background(container)

    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = content,
        maxLines = 1,
        modifier =
            (
                if (onClick != null) {
                    base.clickable(
                        role = Role.Button,
                        onClick = onClick
                    )
                } else {
                    base
                }
            ).padding(
                horizontal = 11.dp,
                vertical = 6.dp
            )
    )
}

@Composable
private fun CommunityPrivacyCard() {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TipidEyebrow(text = "Prototype boundary")

            Text(
                text = "These gallery entries are synthetic. When live sharing arrives, pantry contents, exact budgets, receipts and identity stay private unless explicitly shared.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }
    }
}

private fun formatInteger(
    value: Int
): String =
    String.format(
        Locale.US,
        "%,d",
        value
    )

private val CommunitySearchSuggestions = listOf(
    "Chicken",
    "Garlic",
    "Weeknight",
    "Produce",
    "4-person",
    "Comfort"
)

private fun communitySearchHits(query: String): List<DiscoverSearchHit> {
    val hits = mutableListOf<DiscoverSearchHit>()

    CommunityDemoData.meals.forEach { meal ->
        val score = DiscoverSearch.score(
            query,
            meal.title,
            listOf(meal.category, meal.review) + meal.ingredients + meal.steps
        )
        if (score > 0) {
            hits.add(
                DiscoverSearchHit(
                    id = meal.id,
                    group = CommunityTab.MEALS.name,
                    groupLabel = "Meals",
                    title = meal.title,
                    detail = meal.category + " \u00B7 " + meal.pantryMatch + "% pantry match",
                    meta = "\u20B1" + meal.costPerServing + "/serving",
                    accent = CommunityTab.MEALS.accent,
                    seed = meal.seed,
                    score = score
                )
            )
        }
    }

    CommunityDemoData.baskets.forEach { basket ->
        val score = DiscoverSearch.score(
            query,
            basket.title,
            listOf(basket.household, basket.store, basket.date) +
                basket.highlights +
                basket.categories.map { it.first }
        )
        if (score > 0) {
            hits.add(
                DiscoverSearchHit(
                    id = basket.id,
                    group = CommunityTab.GROCERIES.name,
                    groupLabel = "Groceries",
                    title = basket.title,
                    detail = basket.household + " \u00B7 " + basket.store,
                    meta = "\u20B1" + formatInteger(basket.total),
                    accent = CommunityTab.GROCERIES.accent,
                    seed = basket.seed,
                    score = score
                )
            )
        }
    }

    CommunityDemoData.budgets.forEach { budget ->
        val score = DiscoverSearch.score(
            query,
            budget.household,
            listOf(budget.emphasis, budget.note, "${budget.size}-person", "budget", "spending")
        )
        if (score > 0) {
            hits.add(
                DiscoverSearchHit(
                    id = "budget-${budget.size}",
                    group = CommunityTab.BUDGETS.name,
                    groupLabel = "Budgets",
                    title = budget.household,
                    detail = "${budget.meals} meals/week \u00B7 ${budget.emphasis}",
                    meta = "\u20B1" + formatInteger(budget.low) + "\u2013" + formatInteger(budget.high),
                    accent = CommunityTab.BUDGETS.accent,
                    seed = 600 + budget.size,
                    score = score
                )
            )
        }
    }

    CommunityDemoData.ratings.forEach { rating ->
        val score = DiscoverSearch.score(
            query,
            rating.meal,
            listOf(rating.tag, rating.comment, "rating", "review")
        )
        if (score > 0) {
            hits.add(
                DiscoverSearchHit(
                    id = rating.id,
                    group = CommunityTab.RATINGS.name,
                    groupLabel = "Ratings",
                    title = rating.meal,
                    detail = rating.tag + " \u00B7 " + rating.repeatPercent + "% would cook again",
                    meta = String.format(Locale.US, "%.1f \u2605", rating.rating),
                    accent = CommunityTab.RATINGS.accent,
                    seed = rating.seed,
                    score = score
                )
            )
        }
    }

    return hits
}
