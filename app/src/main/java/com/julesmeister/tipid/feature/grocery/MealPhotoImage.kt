package com.julesmeister.tipid.feature.grocery

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.julesmeister.tipid.data.local.photo.MealPhotoCodec
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Loads a saved meal photo off the main thread and fades it in. */
@Composable
internal fun MealPhotoImage(
    file: File,
    version: Long,
    modifier: Modifier = Modifier,
    maxEdge: Int = 720,
    contentScale: ContentScale = ContentScale.Crop,
    description: String? = null,
    placeholder: Color = Color.Unspecified
) {
    val image by produceState<ImageBitmap?>(null, file.path, version, maxEdge) {
        value = withContext(Dispatchers.IO) {
            MealPhotoCodec.decodeFile(file, maxEdge)?.asImageBitmap()
        }
    }
    val fill = if (placeholder == Color.Unspecified) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        placeholder
    }
    Box(modifier = modifier.background(fill)) {
        Crossfade(targetState = image, animationSpec = tween(280), label = "mealPhotoFade") { shown ->
            if (shown != null) {
                Image(
                    bitmap = shown,
                    contentDescription = description,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = contentScale
                )
            } else {
                Box(modifier = Modifier.fillMaxSize())
            }
        }
    }
}
