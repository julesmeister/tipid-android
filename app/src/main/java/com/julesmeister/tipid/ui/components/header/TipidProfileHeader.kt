package com.julesmeister.tipid.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalTime

/**
 * Identity header: time-of-day greeting, artwork banner, an avatar that
 * overlaps the banner edge, an auto-fitting name, and status chips.
 */
@Composable
fun TipidProfileHeader(
    name: String,
    initials: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    eyebrow: String = "Profile",
    seed: Int = name.hashCode(),
    positiveChip: String? = null,
    chips: List<String> = emptyList()
) {
    val colors = MaterialTheme.colorScheme
    val greeting = remember {
        val hour = LocalTime.now().hour
        when {
            hour < 12 -> "Good morning"
            hour < 18 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TipidHeaderEyebrow(text = eyebrow)
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = greeting,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
            ) {
                TipidArtwork(modifier = Modifier.fillMaxSize(), seed = seed)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.12f))
                            )
                        )
                )
            }

            Box(
                modifier = Modifier
                    .padding(start = 18.dp, top = 88.dp)
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(colors.background)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(colors.inverseSurface),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.inverseOnSurface
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 112.dp, top = 136.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                TipidAutoSizeText(
                    text = name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onBackground,
                    minFontSize = 16.sp
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (positiveChip != null || chips.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (positiveChip != null) {
                    TipidHeaderChip(text = positiveChip, dot = Color(0xFF78966D))
                }
                chips.forEach { TipidHeaderChip(text = it) }
            }
        }
    }
}
