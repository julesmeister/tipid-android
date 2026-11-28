package com.julesmeister.tipid.feature.planner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidEyebrow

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

@OptIn(ExperimentalMaterial3Api::class)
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TipidEyebrow(text = "How was it?")
            Text(text = mealName, style = MaterialTheme.typography.headlineSmall)
            RatingStars(stars = stars, onSelect = { stars = it })
            OutlinedTextField(
                value = review,
                onValueChange = { review = it.take(500) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Review (optional)") },
                minLines = 3,
                maxLines = 5
            )
            Button(
                onClick = { onSave(stars, review) },
                enabled = stars in 1..5,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save rating") }
            if (onClear != null) {
                TextButton(
                    onClick = onClear,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Remove rating") }
            }
        }
    }
}
