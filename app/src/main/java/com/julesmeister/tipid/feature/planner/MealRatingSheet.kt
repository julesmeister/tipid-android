package com.julesmeister.tipid.feature.planner

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidFormTextArea
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidSecondaryButton
import com.julesmeister.tipid.ui.components.TipidSheetOrPanel
import com.julesmeister.tipid.ui.components.TipidSheetTitle
import com.julesmeister.tipid.ui.components.tipidUseSidePanel

/** Small read-only or tappable stars, used in lists. */
@Composable
internal fun RatingStars(
    stars: Int,
    modifier: Modifier = Modifier,
    onSelect: ((Int) -> Unit)? = null
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (value in 1..5) {
            val filled = value in 1..stars
            val colors = MaterialTheme.colorScheme
            val base = Modifier
            val tap = if (onSelect != null) {
                base
                    .clickable(role = Role.RadioButton) { onSelect(value) }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            } else {
                base
            }
            Text(
                text = if (filled) "\u2605" else "\u2606",
                style = MaterialTheme.typography.titleLarge,
                color = if (filled) colors.tertiary else colors.outline,
                modifier = tap
            )
        }
    }
}

private fun ratingLabel(stars: Int): String = when (stars) {
    1 -> "Not for me"
    2 -> "It was okay"
    3 -> "Good"
    4 -> "Really good"
    5 -> "Loved it"
    else -> "Tap a star"
}

/** Large star picker with a one-line verdict, shared by the rating sheets. */
@Composable
internal fun RatingPicker(stars: Int, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainer
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (value in 1..5) {
                    val filled = value in 1..stars
                    val scale by animateFloatAsState(
                        targetValue = if (filled) 1f else 0.88f,
                        animationSpec = tween(160),
                        label = "ratingStarScale"
                    )
                    Text(
                        text = if (filled) "\u2605" else "\u2606",
                        style = MaterialTheme.typography.headlineLarge,
                        color = if (filled) colors.tertiary else colors.outline,
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(CircleShape)
                            .clickable(role = Role.RadioButton, onClick = { onSelect(value) })
                            .padding(6.dp)
                    )
                }
            }
            Text(
                text = ratingLabel(stars),
                style = MaterialTheme.typography.labelLarge,
                color = if (stars > 0) colors.onSurface else colors.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun RatingReviewField(value: String, onChange: (String) -> Unit) {
    TipidFormTextArea(
        value = value,
        onValueChange = { onChange(it.take(500)) },
        label = "Review, optional",
        placeholder = "What did you think? Would you cook it again?",
        minLines = 3
    )
}

@Composable
internal fun MealRatingSheet(
    mealName: String,
    initialStars: Int,
    initialReview: String,
    onSave: (Int, String) -> Unit,
    onClear: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var stars by remember { mutableIntStateOf(initialStars) }
    var review by remember { mutableStateOf(initialReview) }
    val wide = tipidUseSidePanel()
    val gutter = if (wide) 28.dp else 20.dp
    TipidSheetOrPanel(asPanel = false, onDismiss = onDismiss, sheetMaxWidth = if (wide) 840.dp else 640.dp) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                .padding(horizontal = gutter).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TipidSheetTitle(eyebrow = "How was it?", title = mealName, actionLabel = "Cancel", onAction = onDismiss)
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
            TipidPrimaryButton(text = "Save rating", onClick = { onSave(stars, review) }, enabled = stars in 1..5)
            if (onClear != null) TipidSecondaryButton(text = "Remove rating", onClick = onClear)
        }
    }
}
