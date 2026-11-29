package com.julesmeister.tipid.feature.home
import com.julesmeister.tipid.ui.icons.TipidIcons
import androidx.compose.material3.Icon
import com.julesmeister.tipid.feature.planner.CookMealSheet
import com.julesmeister.tipid.feature.planner.MealRatingSheet
import com.julesmeister.tipid.feature.planner.MealRatingViewModel
import com.julesmeister.tipid.feature.planner.CalendarViewModel
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import android.widget.Toast
import com.julesmeister.tipid.ui.components.TipidTabs
import com.julesmeister.tipid.ui.components.TipidSearchField
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidListSectionHeader
import com.julesmeister.tipid.ui.components.TipidListRing
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListEmpty
import com.julesmeister.tipid.ui.components.TipidListDensity
import com.julesmeister.tipid.ui.components.TipidListChevron
import com.julesmeister.tipid.ui.components.TipidListBadge

import java.time.LocalDate
import com.julesmeister.tipid.domain.model.MealSlot
import androidx.compose.material3.Button
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEmptyState
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidFullScreenLoading
import java.math.BigDecimal
import java.util.Locale

private val RecipeUrgent = Color(0xFFB87968)
private val RecipeReady = Color(0xFF78966D)
private val RecipeAlmost = Color(0xFFB89B61)

@Composable
internal fun DiscoverPantryRecipesView(
    onDashboard: () -> Unit,
    viewModel: PantryRecipesViewModel = hiltViewModel(),
    calendarViewModel: CalendarViewModel = hiltViewModel(),
      initialRecipeId: String? = null,
      onCloseRecipe: (() -> Unit)? = null
) {
    val uiState by
        viewModel.uiState.collectAsStateWithLifecycle()

    val cookState by calendarViewModel.uiState.collectAsStateWithLifecycle()
    val cookContext = LocalContext.current
    LaunchedEffect(cookState.cookingMessage) {
        val cookMessage = cookState.cookingMessage
        if (cookMessage != null) {
            Toast.makeText(cookContext, cookMessage, Toast.LENGTH_LONG).show()
            calendarViewModel.consumeCookingMessage()
        }
    }
    val ratingModel: MealRatingViewModel = hiltViewModel()
      cookState.ratingPrompt?.let { prompt ->
          MealRatingSheet(
              mealName = prompt.recipeName,
              initialStars = 0,
              initialReview = "",
              onSave = { stars, review ->
                  ratingModel.save(
                      prompt.cookedMealId,
                      prompt.recipeId,
                      prompt.recipeName,
                      stars,
                      review
                  )
                  calendarViewModel.dismissRatingPrompt()
              },
              onClear = null,
              onDismiss = calendarViewModel::dismissRatingPrompt
          )
      }
      cookState.cookingEditor?.let { cooking ->
        CookMealSheet(
            editor = cooking,
            onQuantityChange = calendarViewModel::updateCookingQuantity,
            onComplete = calendarViewModel::completeCooking,
            onDismiss = calendarViewModel::closeCooking
        )
    }

    var selectedRecipeId by rememberSaveable {
        mutableStateOf<String?>(initialRecipeId)
    }

    val allMatches =
        (
            uiState.recommendations.useTheseFirst +
                uiState.recommendations.cookNow +
                uiState.recommendations.almostThere +
                uiState.recommendations.all
            ).distinctBy { it.recipe.id }

    val selected = allMatches.firstOrNull {
        it.recipe.id == selectedRecipeId
    }

    val editorModel: RecipeEditorViewModel = hiltViewModel()
    val editorState by editorModel.state.collectAsStateWithLifecycle()
    var editorTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var editorErrors by remember { mutableStateOf<List<String>>(emptyList()) }
    val editing = editorTarget
    val editingRecipe = allMatches.firstOrNull { it.recipe.id == editing }?.recipe
    if (editing != null && (editing == RECIPE_EDITOR_NEW || editingRecipe != null)) {
        val newId = remember(editing) { RecipeDraftLogic.newId() }
        RecipeEditorSheet(
            heading = if (editingRecipe == null) "New recipe" else "Edit recipe",
            initial = if (editingRecipe == null) {
                RecipeDraftLogic.blank()
            } else {
                RecipeDraftLogic.fromRecipe(editingRecipe)
            },
            errors = editorErrors + listOfNotNull(editorState.error),
            saving = editorState.saving,
            onSave = { draft ->
                val id = editingRecipe?.id ?: newId
                val seed = editingRecipe?.artworkSeed ?: RecipeDraftLogic.artworkSeed(draft.name)
                when (val result = RecipeDraftLogic.validate(draft, id, seed)) {
                    is RecipeDraftResult.Valid -> {
                        editorErrors = emptyList()
                        editorModel.save(result.recipe) { editorTarget = null }
                    }
                    is RecipeDraftResult.Invalid -> {
                        editorErrors = result.errors
                    }
                }
            },
            onDismiss = {
                editorModel.clearError()
                editorErrors = emptyList()
                editorTarget = null
            }
        )
    }
    BackHandler(enabled = selected != null) {
          onCloseRecipe?.invoke()
        selectedRecipeId = null
    }

    if (uiState.isLoading) {
        TipidFullScreenLoading(
            message = "Matching your pantry..."
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement =
            Arrangement.spacedBy(16.dp)
    ) {
        if (initialRecipeId == null) RecipeHero(
            pantryItemCount = uiState.pantryItemCount,
            recommendationCount = allMatches.size,
            onDashboard = onDashboard
        )

        if (initialRecipeId == null) TypedCatalogNotice(
            priceObservationCount =
                uiState.priceObservationCount
        )

        AnimatedContent(
            targetState = selected,
            transitionSpec = {
                fadeIn(tween(190)) togetherWith
                    fadeOut(tween(110))
            },
            label = "pantryRecipePage"
        ) { match ->
            if (match == null) {
                RecommendationsContent(
                    favoriteIds = uiState.favoriteIds,
                    onToggleFavorite = viewModel::toggleFavorite,
                      onNewRecipe = { editorTarget = RECIPE_EDITOR_NEW },
                    recommendations =
                        uiState.recommendations,
                    onOpen = {
                        selectedRecipeId = it
                    }
                )
            } else {
                val groceryAction by
                    viewModel.groceryActionState
                        .collectAsStateWithLifecycle()

                val mealPlanAction by
                    viewModel.mealPlanActionState
                        .collectAsStateWithLifecycle()

                RecipeDetail(
                    match = match,
                    groceryAction = groceryAction,
                    isFavorite = match.recipe.id in uiState.favoriteIds,
                      isMine = RecipeDraftLogic.isUserRecipe(match.recipe.id),
                      onEdit = { editorTarget = match.recipe.id },
                      onArchive = {
                          editorModel.archive(match.recipe.id)
                          onCloseRecipe?.invoke()
                          selectedRecipeId = null
                      },
                    onToggleFavorite = { viewModel.toggleFavorite(match.recipe.id) },
                    onCookNow = {
                        calendarViewModel.cookRecipeNow(match.recipe, match.recipe.servings)
                    },
                    mealPlanAction = mealPlanAction,
                    onAddMissing = {
                        viewModel.addMissingToGrocery(
                            match
                        )
                    },
                    onDismissGroceryMessage =
                        viewModel::clearGroceryMessage,
                    onPlanMeal = {
                            date,
                            slot,
                            servings ->
                        viewModel.planMeal(
                            match = match,
                            date = date,
                            slot = slot,
                            servings = servings
                        )
                    },
                    onDismissMealPlanMessage =
                        viewModel::clearMealPlanMessage,
                    onBack = {
                          onCloseRecipe?.invoke()
                        selectedRecipeId = null
                    }
                )
            }
        }
    }
}

@Composable
private fun RecipeHero(
    pantryItemCount: Int,
    recommendationCount: Int,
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
            verticalArrangement =
                Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment =
                    Alignment.CenterVertically
            ) {
                TipidEyebrow(
                    text = "Meal ideas",
                    modifier = Modifier.weight(1f)
                )

                TextButton(onClick = onDashboard) {
                    Text(
                        text = "Dashboard",
                        color = colors.inverseOnSurface
                    )
                }
            }

            Text(
                text = "Cook from what you have",
                style =
                    MaterialTheme.typography.headlineSmall
            )

            Text(
                text =
                    "Recommendations use Pantry quantity, compatible units, freshness and your recorded prices.",
                style =
                    MaterialTheme.typography.bodyMedium,
                color = colors.inverseOnSurface.copy(
                    alpha = 0.8f
                )
            )

            Text(
                text =
                    "$pantryItemCount pantry items \u00B7 $recommendationCount matches",
                style =
                    MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun TypedCatalogNotice(
    priceObservationCount: Int
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color =
            MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement =
                Arrangement.spacedBy(3.dp)
        ) {
            TipidEyebrow(text = "Local recommendation engine")
            Text(
                text =
                    "Built-in and AI-generated recipes are saved on this device and matched against your Pantry. The same engine can consume backend recipes later.",
                style =
                    MaterialTheme.typography.bodySmall,
                color =
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text =
                    "$priceObservationCount recorded prices available for missing-spend estimates",
                style =
                    MaterialTheme.typography.labelSmall,
                color =
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecommendationSections(
    recommendations: PantryRecipeRecommendations,
    onOpen: (String) -> Unit
) {
    if (recommendations.isEmpty) {
        TipidEmptyState(
            title = "No Pantry matches yet",
            message =
                "Add ingredients to Pantry to unlock meal recommendations.",
            actionLabel = null,
            onActionClick = null
        )
        return
    }

    Column(
        verticalArrangement =
            Arrangement.spacedBy(18.dp)
    ) {
        RecommendationSection(
            eyebrow = "Use these first",
            title = "Recipes using expiring food",
            supporting =
                "Prioritized when matched Pantry ingredients expire in 0\u20132 days.",
            matches = recommendations.useTheseFirst,
            accent = RecipeUrgent,
            onOpen = onOpen
        )

        RecommendationSection(
            eyebrow = "Cook now",
            title = "Everything required is available",
            supporting =
                "Expired stock never counts toward availability.",
            matches = recommendations.cookNow,
            accent = RecipeReady,
            onOpen = onOpen
        )

        RecommendationSection(
            eyebrow = "Almost there",
            title = "Only one or two ingredients short",
            supporting =
                "Known missing spend uses the lowest compatible recorded unit price.",
            matches = recommendations.almostThere,
            accent = RecipeAlmost,
            onOpen = onOpen
        )
    }
}

@Composable
private fun RecommendationSection(
    eyebrow: String,
    title: String,
    supporting: String,
    matches: List<PantryRecipeMatch>,
    accent: Color,
    onOpen: (String) -> Unit
) {
    if (matches.isEmpty()) {
        return
    }

    Column(
        verticalArrangement =
            Arrangement.spacedBy(10.dp)
    ) {
        TipidEyebrow(text = eyebrow)
        Text(
            text = title,
            style =
                MaterialTheme.typography.titleLarge
        )
        Text(
            text = supporting,
            style =
                MaterialTheme.typography.bodySmall,
            color =
                MaterialTheme.colorScheme.onSurfaceVariant
        )

        matches.forEach { match ->
            RecipeMatchCard(
                match = match,
                accent = accent,
                onClick = {
                    onOpen(match.recipe.id)
                }
            )
        }
    }
}

@Composable
private fun RecipeMatchCard(
    match: PantryRecipeMatch,
    accent: Color,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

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
            1.dp,
            colors.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement =
                Arrangement.spacedBy(12.dp),
            verticalAlignment =
                Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(MaterialTheme.shapes.medium)
            ) {
                TipidArtwork(
                    modifier = Modifier.fillMaxSize(),
                    seed = match.recipe.artworkSeed
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement =
                    Arrangement.spacedBy(4.dp)
            ) {
                TipidEyebrow(
                    text = match.recipe.category
                )
                Text(
                    text = match.recipe.name,
                    style =
                        MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text =
                        "${match.weightedPantryCoverage}% Pantry coverage",
                    style =
                        MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = recommendationMeta(match),
                    style =
                        MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        accent.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text =
                        match.weightedPantryCoverage
                            .toString(),
                    style =
                        MaterialTheme.typography.labelLarge,
                    color = colors.onSurface
                )
            }
        }
    }
}

@Composable
private fun RecipeDetail(
      isMine: Boolean = false,
      onEdit: () -> Unit = {},
      onArchive: () -> Unit = {},
    match: PantryRecipeMatch,
    groceryAction: RecipeGroceryActionState,
    mealPlanAction: RecipeMealPlanActionState,
    onAddMissing: () -> Unit,
    onCookNow: () -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismissGroceryMessage: () -> Unit,
    onPlanMeal: (
        LocalDate,
        MealSlot,
        Int
    ) -> Unit,
    onDismissMealPlanMessage: () -> Unit,
    onBack: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Column(
        verticalArrangement =
            Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment =
                Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement =
                    Arrangement.spacedBy(2.dp)
            ) {
                TipidEyebrow(
                    text = match.recipe.category
                )
                Text(
                    text = match.recipe.name,
                    style =
                        MaterialTheme.typography.headlineSmall
                )
            }

            RecipeHeart(
                isFavorite = isFavorite,
                onToggle = onToggleFavorite
            )

            if (isMine) { TextButton(onClick = onEdit) { Text("Edit") } }
              TextButton(onClick = onBack) {
                Text("\u2190 Recipes")
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.inverseSurface,
            contentColor = colors.inverseOnSurface
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement =
                    Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text =
                        if (match.canCookNow) {
                            "Ready to cook"
                        } else {
                            "${match.missingIngredientCount} missing"
                        },
                    style =
                        MaterialTheme.typography.titleLarge
                )

                MetricStrip(
                    metrics = listOf(
                        "${match.weightedPantryCoverage}%" to
                            "coverage",
                        match.expiringIngredientsUsed
                            .toString() to
                            "use soon",
                        match.recipe.servings
                            .toString() to
                            "servings"
                    )
                )

                Text(
                    text = missingSpendLabel(match),
                    style =
                        MaterialTheme.typography.bodyMedium,
                    color = colors.inverseOnSurface.copy(
                        alpha = 0.8f
                    )
                )
            }
        }

        IngredientSection(
            title = "You have",
            rows = match.ingredients.filter {
                it.availableQuantity > 0.0
            },
            available = true
        )

        IngredientSection(
            title = "Missing",
            rows = match.missingIngredients,
            available = false
        )

        Column(
            verticalArrangement =
                Arrangement.spacedBy(8.dp)
        ) {
            TipidEyebrow(text = "Method")

            match.recipe.steps.forEachIndexed {
                    index,
                    step ->
                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(10.dp),
                    verticalAlignment =
                        Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(
                                colors.surfaceContainer
                            ),
                        contentAlignment =
                            Alignment.Center
                    ) {
                        Text(
                            text = (index + 1).toString(),
                            style =
                                MaterialTheme.typography.labelSmall
                        )
                    }

                    Text(
                        text = step,
                        style =
                            MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (match.canCookNow) {
            Button(
                onClick = onCookNow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cook now")
            }
        }

        PlanMealCard(
            match = match,
            action = mealPlanAction,
            onPlanMeal = onPlanMeal,
            onDismissMessage =
                onDismissMealPlanMessage
        )

        if (match.missingIngredients.isNotEmpty()) {
            Button(
                onClick = onAddMissing,
                enabled = !groceryAction.isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (groceryAction.isSaving) "Adding..." else "Add missing to Grocery")
            }
        }
        if (isMine) {
              var confirmArchive by rememberSaveable(match.recipe.id) { mutableStateOf(false) }
              TextButton(
                  onClick = { if (confirmArchive) { onArchive() } else { confirmArchive = true } },
                  modifier = Modifier.fillMaxWidth()
              ) {
                  Text(
                      text = if (confirmArchive) "Tap again to archive" else "Archive this recipe",
                      color = MaterialTheme.colorScheme.error
                  )
              }
          }
          
if (groceryAction.recipeId == match.recipe.id) {
            groceryAction.message?.let { message ->
                Text(text = message, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onDismissGroceryMessage) { Text("Dismiss") }
            }
        }
    }
}

@Composable
private fun PlanMealCard(
    match: PantryRecipeMatch,
    action: RecipeMealPlanActionState,
    onPlanMeal: (
        LocalDate,
        MealSlot,
        Int
    ) -> Unit,
    onDismissMessage: () -> Unit
) {
    var dateEpochDay by rememberSaveable(
        match.recipe.id
    ) {
        mutableStateOf(
            LocalDate.now().toEpochDay()
        )
    }

    var slotName by rememberSaveable(
        match.recipe.id
    ) {
        mutableStateOf(MealSlot.DINNER.name)
    }

    var servings by rememberSaveable(
        match.recipe.id
    ) {
        mutableStateOf(
            match.recipe.servings
                .coerceAtLeast(1)
        )
    }

    val date =
        LocalDate.ofEpochDay(dateEpochDay)

    val slot =
        MealSlot.valueOf(slotName)

    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement =
                Arrangement.spacedBy(10.dp)
        ) {
            TipidEyebrow(text = "Plan meal")

            Text(
                text = date.toString(),
                style =
                    MaterialTheme.typography.titleMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = {
                        dateEpochDay--
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Previous day")
                }

                TextButton(
                    onClick = {
                        dateEpochDay =
                            LocalDate.now()
                                .toEpochDay()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Today")
                }

                TextButton(
                    onClick = {
                        dateEpochDay++
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Next day")
                }
            }

            Text(
                text = "Meal slot",
                style =
                    MaterialTheme.typography.labelLarge
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    MealSlot.BREAKFAST,
                    MealSlot.LUNCH,
                    MealSlot.DINNER
                ).forEach { option ->
                    TextButton(
                        onClick = {
                            slotName = option.name
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text =
                                if (option == slot) {
                                    "• " +
                                        option.name
                                            .lowercase()
                                            .replaceFirstChar {
                                                it.uppercase()
                                            }
                                } else {
                                    option.name
                                        .lowercase()
                                        .replaceFirstChar {
                                            it.uppercase()
                                        }
                                }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.SpaceBetween,
                verticalAlignment =
                    Alignment.CenterVertically
            ) {
                Text(
                    text = "Servings",
                    style =
                        MaterialTheme.typography.labelLarge
                )

                Row(
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            servings =
                                (servings - 1)
                                    .coerceAtLeast(1)
                        }
                    ) {
                        Text("−")
                    }

                    Text(
                        text = servings.toString(),
                        style =
                            MaterialTheme.typography.titleMedium
                    )

                    TextButton(
                        onClick = {
                            servings =
                                (servings + 1)
                                    .coerceAtMost(20)
                        }
                    ) {
                        Text("+")
                    }
                }
            }

            Text(
                text =
                    "${match.weightedPantryCoverage}% Pantry coverage • " +
                        "${match.missingIngredientCount} missing at planning",
                style =
                    MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )

            Button(
                onClick = {
                    onPlanMeal(
                        date,
                        slot,
                        servings
                    )
                },
                enabled = !action.isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (action.isSaving) {
                        "Planning..."
                    } else {
                        "Plan meal"
                    }
                )
            }

            if (
                action.recipeId ==
                match.recipe.id
            ) {
                action.message?.let { message ->
                    Text(
                        text = message,
                        style =
                            MaterialTheme.typography.bodySmall,
                        color = colors.primary
                    )

                    TextButton(
                        onClick = onDismissMessage
                    ) {
                        Text("Dismiss")
                    }
                }
            }
        }
    }
}
@Composable
private fun IngredientSection(
    title: String,
    rows: List<PantryRecipeIngredientMatch>,
    available: Boolean
) {
    if (rows.isEmpty()) {
        return
    }

    val colors = MaterialTheme.colorScheme

    Column(
        verticalArrangement =
            Arrangement.spacedBy(8.dp)
    ) {
        TipidEyebrow(text = title)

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
                modifier = Modifier.padding(
                    horizontal = 14.dp
                )
            ) {
                rows.forEachIndexed { index, row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 11.dp),
                        horizontalArrangement =
                            Arrangement.spacedBy(10.dp),
                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (available) {
                                        if (row.hasUrgentStock) {
                                            RecipeUrgent
                                        } else {
                                            RecipeReady
                                        }
                                    } else {
                                        RecipeAlmost
                                    }
                                )
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement =
                                Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text =
                                    row.ingredient.displayName,
                                style =
                                    MaterialTheme.typography.titleSmall
                            )

                            Text(
                                text =
                                    ingredientQuantityLabel(row),
                                style =
                                    MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }

                        if (
                            !available &&
                            row.estimatedMissingSpend != null
                        ) {
                            Text(
                                text =
                                    "~" +
                                        DiscoverLogic.formatPeso(
                                            row.estimatedMissingSpend
                                        ),
                                style =
                                    MaterialTheme.typography.labelLarge
                            )
                        } else if (
                            !available &&
                            !row.missingPriceKnown
                        ) {
                            Text(
                                text = "Price unavailable",
                                style =
                                    MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }

                    if (index < rows.lastIndex) {
                        HorizontalDivider(
                            color = colors.outlineVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricStrip(
    metrics: List<Pair<String, String>>
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment =
            Alignment.CenterVertically
    ) {
        metrics.forEachIndexed { index, metric ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment =
                    Alignment.CenterHorizontally
            ) {
                Text(
                    text = metric.first,
                    style =
                        MaterialTheme.typography.titleMedium
                )
                Text(
                    text = metric.second,
                    style =
                        MaterialTheme.typography.labelSmall,
                    color = colors.inverseOnSurface.copy(
                        alpha = 0.7f
                    )
                )
            }

            if (index < metrics.lastIndex) {
                Box(
                    modifier = Modifier
                        .size(
                            width = 1.dp,
                            height = 30.dp
                        )
                        .background(
                            colors.inverseOnSurface.copy(
                                alpha = 0.18f
                            )
                        )
                )
            }
        }
    }
}

private fun recommendationMeta(
    match: PantryRecipeMatch
): String =
    when {
        match.canCookNow ->
            "Everything required is available"
        match.unknownPriceCount > 0 ->
            "${match.missingIngredientCount} missing \u00B7 ${match.unknownPriceCount} price unavailable"
        else ->
            "${match.missingIngredientCount} missing \u00B7 ~${DiscoverLogic.formatPeso(match.estimatedAdditionalSpend)}"
    }

private fun missingSpendLabel(
    match: PantryRecipeMatch
): String =
    when {
        match.canCookNow ->
            "No required ingredients are missing."
        match.unknownPriceCount == 0 ->
            "Estimated missing spend: ~${DiscoverLogic.formatPeso(match.estimatedAdditionalSpend)}"
        match.estimatedAdditionalSpend > 0.0 ->
            "Known missing spend: ~${DiscoverLogic.formatPeso(match.estimatedAdditionalSpend)} + ${match.unknownPriceCount} price unavailable"
        else ->
            "${match.unknownPriceCount} missing ingredient prices are unavailable."
    }

private fun ingredientQuantityLabel(
    row: PantryRecipeIngredientMatch
): String {
    val available =
        formatRecipeQuantity(row.availableQuantity)
    val required =
        formatRecipeQuantity(row.requiredQuantity)
    val unit = row.displayUnit.abbreviation

    return "$available of $required $unit available"
}

private fun formatRecipeQuantity(
    value: Double
): String =
    if (value % 1.0 == 0.0) {
        value.toLong().toString()
    } else {
        BigDecimal.valueOf(value)
            .stripTrailingZeros()
            .toPlainString()
    }

private enum class RecipeLibraryFilter(val label: String) {
    ALL("All"),
    READY("Ready"),
    AI("AI"),
    FAVORITES("Favorites")
}

private fun PantryRecipeMatch.isAiRecipe(): Boolean =
    recipe.id.startsWith("ai-")

@Composable
private fun RecommendationsContent(
      onNewRecipe: () -> Unit,
    recommendations: PantryRecipeRecommendations,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onOpen: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
          Button(onClick = onNewRecipe, modifier = Modifier.fillMaxWidth()) { Text("New recipe") }
        RecommendationSections(
            recommendations = recommendations,
            onOpen = onOpen
        )
        RecipeLibrarySection(
            favoriteIds = favoriteIds,
            onToggleFavorite = onToggleFavorite,
            recipes = recommendations.all,
            onOpen = onOpen
        )
    }
}

@Composable
private fun RecipeLibrarySection(
    recipes: List<PantryRecipeMatch>,
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onOpen: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filterIndex by rememberSaveable { mutableStateOf(0) }
    if (recipes.isEmpty()) return

    val filters = RecipeLibraryFilter.entries
    val activeFilter = filters[filterIndex.coerceIn(0, filters.lastIndex)]
    val byFilter = recipes.filter { match ->
        when (activeFilter) {
            RecipeLibraryFilter.ALL -> true
            RecipeLibraryFilter.READY -> match.canCookNow
            RecipeLibraryFilter.AI -> match.isAiRecipe()
            RecipeLibraryFilter.FAVORITES -> match.recipe.id in favoriteIds
        }
    }
    val needle = query.trim().lowercase(Locale.US)
    val visible = if (needle.isEmpty()) {
        byFilter
    } else {
        byFilter.filter { match ->
            match.recipe.name.lowercase(Locale.US).contains(needle) ||
                match.recipe.ingredients.any {
                    it.displayName.lowercase(Locale.US).contains(needle)
                }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TipidListSectionHeader(
            title = "Recipe library",
            count = recipes.size,
            subtitle = "Built-in and AI recipes saved on this device"
        )
        TipidSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Search recipes or ingredients"
        )
        TipidTabs(
            tabs = filters.map { it.label },
            selectedIndex = filterIndex,
            onSelect = { filterIndex = it },
            counts = listOf(
                recipes.size,
                recipes.count { it.canCookNow },
                recipes.count { it.isAiRecipe() },
                recipes.count { it.recipe.id in favoriteIds }
            )
        )
        if (visible.isEmpty()) {
            TipidListEmpty(
                title = "No recipes found",
                message = if (activeFilter == RecipeLibraryFilter.FAVORITES && needle.isEmpty()) {
                    "Tap the heart on a recipe to save it here."
                } else {
                    "Try another search or filter."
                }
            )
        } else {
            TipidListGroup {
                visible.forEachIndexed { index, match ->
                    val tone = when {
                        match.canCookNow -> TipidListTone.Positive
                        match.weightedPantryCoverage >= 40 -> TipidListTone.Warning
                        else -> TipidListTone.Neutral
                    }
                    TipidListItem(
                        title = match.recipe.name,
                        overline = match.recipe.category,
                        supporting = match.weightedPantryCoverage.toString() + "% coverage \u00B7 " +
                            match.recipe.servings + " servings",
                        value = if (match.canCookNow) "Ready" else match.missingIngredientCount.toString() + " missing",
                        tone = tone,
                        leading = {
                            TipidListRing(
                                progress = match.weightedPantryCoverage / 100f,
                                tone = tone,
                                label = match.weightedPantryCoverage.toString()
                            )
                        },
                        trailing = {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (match.isAiRecipe()) {
                                    TipidListBadge(text = "AI", tone = TipidListTone.Accent)
                                }
                                RecipeHeart(
                    isFavorite = match.recipe.id in favoriteIds,
                    onToggle = { onToggleFavorite(match.recipe.id) }
                )
                TipidListChevron()
                            }
                        },
                        density = TipidListDensity.Comfortable,
                        showDivider = index < visible.lastIndex,
                        onClick = { onOpen(match.recipe.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RecipeHeart(
    isFavorite: Boolean,
    onToggle: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isFavorite) TipidIcons.HeartFilled else TipidIcons.Heart,
            contentDescription = if (isFavorite) {
                "Remove from favorites"
            } else {
                "Add to favorites"
            },
            tint = if (isFavorite) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(18.dp)
        )
    }
}

private const val RECIPE_EDITOR_NEW = "__new__"
