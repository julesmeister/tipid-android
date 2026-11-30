package com.julesmeister.tipid.feature.grocery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import com.julesmeister.tipid.data.local.photo.MealPhotoCover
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEyebrow

/** Horizontal meal gallery, styled after the Community Meals cards. */
@Composable
internal fun NextGroceryMealGallery(
    recipes: List<PantryRecipe>,
    selected: Map<String, Int>,
    onToggle: (String, Int) -> Unit,
    onServings: (String, Int) -> Unit,
    covers: Map<String, MealPhotoCover> = emptyMap(),
    onOpenPhotos: (String) -> Unit = {}
) {
    if (recipes.isEmpty()) return
    val chosen = selected.size
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            TipidEyebrow(text = "Choose meals")
            Text(
                text = if (chosen == 0) {
                    "Tap to plan \u00B7 long-press for photos"
                } else {
                    chosen.toString() + (if (chosen == 1) " meal" else " meals") + " selected"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items = recipes, key = { it.id }) { recipe ->
                MealCard(recipe, selected[recipe.id], onToggle, onServings, covers[recipe.id], onOpenPhotos)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MealCard(
    recipe: PantryRecipe,
    servings: Int?,
    onToggle: (String, Int) -> Unit,
    onServings: (String, Int) -> Unit,
    cover: MealPhotoCover? = null,
    onOpenPhotos: (String) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val active = servings != null
    Surface(
        modifier = Modifier
            .width(176.dp)
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(
                role = Role.Checkbox,
                onClick = { onToggle(recipe.id, recipe.servings) },
                onLongClick = { onOpenPhotos(recipe.id) }
            ),
        shape = MaterialTheme.shapes.large,
        color = if (active) colors.primaryContainer else colors.surface,
        border = BorderStroke(
            if (active) 2.dp else 1.dp,
            if (active) colors.primary else colors.outlineVariant
        )
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.4f)) {
                if (cover != null) {
                    MealPhotoImage(
                        file = cover.file,
                        version = cover.version,
                        modifier = Modifier.fillMaxSize(),
                        description = recipe.name
                    )
                    Text(
                        text = cover.count.toString() + (if (cover.count == 1) " photo" else " photos"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                } else {
                    TipidArtwork(modifier = Modifier.fillMaxSize(), seed = recipe.artworkSeed)
                }
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                    shape = CircleShape,
                    color = Color(0xFFF7F2E8),
                    contentColor = Color(0xFF27231E)
                ) {
                    Text(
                        text = if (active) "\u2713 Selected" else "+ Add",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TipidEyebrow(text = recipe.category)
                Text(
                    text = recipe.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = recipe.ingredients.size.toString() + " ingredients",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Box(modifier = Modifier.height(32.dp)) {
                    if (servings != null) {
                        ServingsStepper(value = servings, onChange = { onServings(recipe.id, it) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ServingsStepper(value: Int, onChange: (Int) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepDot(symbol = "\u2212", enabled = value > 1, onClick = { onChange(value - 1) })
        Text(
            text = value.toString() + (if (value == 1) " serving" else " servings"),
            style = MaterialTheme.typography.labelMedium
        )
        StepDot(symbol = "+", enabled = value < 50, onClick = { onChange(value + 1) })
    }
}

@Composable
private fun StepDot(symbol: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.35f)
        )
    }
}
