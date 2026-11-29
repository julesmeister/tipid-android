package com.julesmeister.tipid.feature.planner
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.julesmeister.tipid.data.local.cooking.MealReactionEntity
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEyebrow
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
    val source = remember { MutableInteractionSource() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(interactionSource = source, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                      .padding(horizontal = 20.dp)
                    .clickable(interactionSource = source, indication = null, onClick = {}),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(shape = MaterialTheme.shapes.large, color = colors.surface) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(56.dp).clip(MaterialTheme.shapes.medium)) {
                            TipidArtwork(modifier = Modifier.fillMaxSize(), seed = seed)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (favorite) "\u2665" else "\u2661",
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (favorite) colors.tertiary else colors.outline,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onToggleFavorite)
                                .padding(8.dp)
                        )
                    }
                }
                Surface(shape = MaterialTheme.shapes.large, color = colors.surface) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TipidEyebrow(text = "Your rating")
                        RatingStars(stars = stars, onSelect = { stars = it })
                        OutlinedTextField(
                            value = review,
                            onValueChange = { review = it.take(500) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Review (optional)") },
                            minLines = 2,
                            maxLines = 4
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(onClick = { onRate(stars, review) }, enabled = stars in 1..5) {
                                Text("Save rating")
                            }
                            if ((reaction?.stars ?: 0) in 1..5) {
                                TextButton(onClick = onClearRating) { Text("Remove") }
                            }
                        }
                    }
                }
            }
        }
    }
}
