package com.julesmeister.tipid.feature.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.feature.planner.RatingStars
import com.julesmeister.tipid.ui.components.TipidSectionTitle
import com.julesmeister.tipid.ui.theme.TipidThemeTokens
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun ProfileKitchenCard() {
    val model: ProfileKitchenViewModel = hiltViewModel()
    val stats by model.stats.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val spacing = TipidThemeTokens.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
        TipidSectionTitle(text = "Your kitchen")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KitchenStat("Cooked", stats.cooked?.toString() ?: "-", Modifier.weight(1f))
                    KitchenStat("Rated", stats.rated.toString(), Modifier.weight(1f))
                    KitchenStat("Favorites", stats.favorites.toString(), Modifier.weight(1f))
                }
                val average = stats.average
                if (average != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RatingStars(stars = average.roundToInt())
                        Text(
                            text = String.format(Locale.US, "%.1f average", average),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = "Rate a meal and your average shows up here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun KitchenStat(label: String, value: String, modifier: Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
