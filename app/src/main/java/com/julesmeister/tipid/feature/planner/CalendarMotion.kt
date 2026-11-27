package com.julesmeister.tipid.feature.planner

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Shared Calendar motion.
 *
 * The installed Compose version supports togetherWith but does not expose
 * androidx.compose.animation.using. The directional transition therefore
 * uses the compatible ContentTransform directly. The resulting motion still
 * combines a short horizontal glide and cross-fade.
 */
object CalendarMotion {
    const val QUICK = 140
    const val STANDARD = 240
    const val RELAXED = 360
    const val STAGGER = 45L
}

/**
 * Content glides one sixth of its width in the travel direction while fading.
 */
fun calendarSlide(
    direction: Int
): ContentTransform {
    val sign = if (direction < 0) -1 else 1

    val enter =
        slideInHorizontally(
            animationSpec = tween(
                durationMillis = CalendarMotion.STANDARD,
                easing = FastOutSlowInEasing
            )
        ) { width ->
            sign * width / 6
        } + fadeIn(
            animationSpec = tween(
                durationMillis = CalendarMotion.STANDARD
            )
        )

    val exit =
        slideOutHorizontally(
            animationSpec = tween(
                durationMillis = CalendarMotion.STANDARD,
                easing = FastOutSlowInEasing
            )
        ) { width ->
            -sign * width / 6
        } + fadeOut(
            animationSpec = tween(
                durationMillis = CalendarMotion.QUICK
            )
        )

    return enter togetherWith exit
}

/**
 * Quiet cross-fade for changing Calendar layouts and detail panes.
 */
fun calendarFade(): ContentTransform =
    fadeIn(
        animationSpec = tween(
            durationMillis = CalendarMotion.STANDARD,
            delayMillis = 60
        )
    ) togetherWith fadeOut(
        animationSpec = tween(
            durationMillis = CalendarMotion.QUICK
        )
    )

/**
 * Staggered rise-and-fade entrance, replayed whenever the supplied key changes.
 */
@Composable
fun Modifier.calendarEntrance(
    key: Any,
    index: Int
): Modifier {
    val progress = remember(key) {
        Animatable(0f)
    }

    LaunchedEffect(key) {
        delay(index * CalendarMotion.STAGGER)

        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = CalendarMotion.RELAXED,
                easing = FastOutSlowInEasing
            )
        )
    }

    return graphicsLayer {
        alpha = progress.value
        translationY =
            (1f - progress.value) * 18.dp.toPx()
    }
}
