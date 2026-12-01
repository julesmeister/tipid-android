package com.julesmeister.tipid.feature.grocery

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidListRing
import com.julesmeister.tipid.ui.components.TipidListTone

/**
 * Food thumbnail: the meal cover photo when one exists, otherwise its artwork.
 * The photo fades in over the artwork, decoded at thumbnail size. All rows share one cover map.
 */
@Composable
internal fun MealThumbnail(
    recipeId: String?,
    seed: Int,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    description: String? = null,
    coverage: Float? = null,
    coverageTone: TipidListTone = TipidListTone.Accent
) {
    val model: MealPhotosViewModel = hiltViewModel()
    val covers by model.covers.collectAsStateWithLifecycle()
    val cover = recipeId?.let { covers[it] }
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val edge = with(LocalDensity.current) { size.roundToPx() }.coerceIn(96, 512)
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier.fillMaxSize().clip(shape)
                .border(1.dp, colors.onSurface.copy(alpha = 0.08f), shape)
        ) {
            TipidArtwork(modifier = Modifier.fillMaxSize(), seed = seed)
            if (cover != null) {
                MealPhotoImage(
                    file = cover.file, version = cover.version, modifier = Modifier.fillMaxSize(),
                    maxEdge = edge, description = description, placeholder = Color.Transparent
                )
                if (cover.count > 1 && size >= 60.dp) {
                    Text(
                        text = cover.count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.BottomStart).padding(4.dp).clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
        if (coverage != null) {
            Box(
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = 5.dp, y = 5.dp).size(22.dp)
                    .clip(CircleShape).background(colors.surface).padding(2.dp)
            ) {
                TipidListRing(progress = coverage, tone = coverageTone, diameter = 18.dp)
            }
        }
    }
}
