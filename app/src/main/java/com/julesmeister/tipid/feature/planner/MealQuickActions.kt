package com.julesmeister.tipid.feature.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.data.local.cooking.MealReactionEntity
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidChip
import com.julesmeister.tipid.ui.components.TipidChipSize
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidSecondaryButton
import com.julesmeister.tipid.ui.components.TipidSheetOrPanel
import com.julesmeister.tipid.ui.components.TipidSheetTitle
import com.julesmeister.tipid.ui.components.tipidUseSidePanel

/** Favorite and rate a meal. Same behavior as before, on the shared sheet. */
@Composable
internal fun MealQuickActions(
    title: String,
    subtitle: String,
    seed: Int,
    reaction: MealReactionEntity?,
    onToggleFavorite: () -> Unit,
    onRate: (Int, String) -> Unit,
    onClearRating: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var stars by remember { mutableIntStateOf(reaction?.stars ?: 0) }
    var review by remember { mutableStateOf(reaction?.review.orEmpty()) }
    val favorite = reaction?.favorite == true
    val rated = (reaction?.stars ?: 0) in 1..5
    val wide = tipidUseSidePanel()
    val gutter = if (wide) 28.dp else 20.dp
    TipidSheetOrPanel(asPanel = false, onDismiss = onDismiss, sheetMaxWidth = if (wide) 840.dp else 640.dp) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                .padding(horizontal = gutter).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TipidSheetTitle(eyebrow = "Meal", title = title, actionLabel = "Done", onAction = onDismiss)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.medium)) {
                        TipidArtwork(modifier = Modifier.fillMaxSize(), seed = seed)
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TipidChip(
                        label = if (favorite) "\u2665 Favorite" else "\u2661 Favorite",
                        selected = favorite,
                        size = TipidChipSize.Medium,
                        onClick = onToggleFavorite
                    )
                }
            }
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) { RatingPicker(stars) { stars = it } }
                    Column(modifier = Modifier.weight(1f)) { RatingReviewField(review) { review = it } }
                }
            } else {
                RatingPicker(stars) { stars = it }
                RatingReviewField(review) { review = it }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = gutter)
                .padding(top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TipidPrimaryButton(text = "Save rating", onClick = { onRate(stars, review) }, enabled = stars in 1..5)
            if (rated) TipidSecondaryButton(text = "Remove rating", onClick = onClearRating)
        }
    }
}
