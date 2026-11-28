package com.julesmeister.tipid.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/*
 * Thin outlined icons drawn as vectors so Tipid does not depend on
 * the deprecated material-icons artifacts. Tint them with Icon(tint = ...).
 */
object TipidIcons {

    val Discover: ImageVector by lazy {
        outlinedIcon("Discover") {
            moveTo(4f, 10.5f)
            lineTo(12f, 4f)
            lineTo(20f, 10.5f)
            moveTo(6.5f, 9f)
            lineTo(6.5f, 19.5f)
            lineTo(17.5f, 19.5f)
            lineTo(17.5f, 9f)
            moveTo(10f, 19.5f)
            lineTo(10f, 14.5f)
            lineTo(14f, 14.5f)
            lineTo(14f, 19.5f)
        }
    }

    val Calendar: ImageVector by lazy {
        outlinedIcon("Calendar") {
            moveTo(5f, 6.5f)
            lineTo(19f, 6.5f)
            lineTo(19f, 19.5f)
            lineTo(5f, 19.5f)
            close()
            moveTo(5f, 10.5f)
            lineTo(19f, 10.5f)
            moveTo(8.5f, 4f)
            lineTo(8.5f, 8f)
            moveTo(15.5f, 4f)
            lineTo(15.5f, 8f)
        }
    }

    val Add: ImageVector by lazy {
        outlinedIcon("Add") {
            moveTo(12f, 5f)
            lineTo(12f, 19f)
            moveTo(5f, 12f)
            lineTo(19f, 12f)
        }
    }

    val Pantry: ImageVector by lazy {
        outlinedIcon("Pantry") {
            moveTo(8f, 3.5f)
            lineTo(16f, 3.5f)
            lineTo(16f, 6.5f)
            lineTo(8f, 6.5f)
            close()
            moveTo(7f, 6.5f)
            lineTo(17f, 6.5f)
            lineTo(18f, 9.5f)
            lineTo(18f, 20f)
            lineTo(6f, 20f)
            lineTo(6f, 9.5f)
            close()
            moveTo(9f, 13f)
            lineTo(15f, 13f)
            moveTo(9f, 16f)
            lineTo(13f, 16f)
        }
    }

    val Profile: ImageVector by lazy {
        outlinedIcon("Profile") {
            circle(12f, 8.5f, 3.5f)
            moveTo(5f, 20f)
            curveTo(5f, 16.2f, 8.2f, 14f, 12f, 14f)
            curveTo(15.8f, 14f, 19f, 16.2f, 19f, 20f)
        }
    }

    val Search: ImageVector by lazy {
        outlinedIcon("Search") {
            circle(11f, 11f, 6f)
            moveTo(15.5f, 15.5f)
            lineTo(20f, 20f)
        }
    }

    val Receipt: ImageVector by lazy {
        outlinedIcon("Receipt") {
            moveTo(6f, 3.5f)
            lineTo(18f, 3.5f)
            lineTo(18f, 20.5f)
            lineTo(15f, 18.5f)
            lineTo(12f, 20.5f)
            lineTo(9f, 18.5f)
            lineTo(6f, 20.5f)
            close()
            moveTo(9f, 8.5f)
            lineTo(15f, 8.5f)
            moveTo(9f, 12f)
            lineTo(15f, 12f)
        }
    }

    val Meal: ImageVector by lazy {
        outlinedIcon("Meal") {
            circle(12f, 12f, 7.5f)
            circle(12f, 12f, 3.5f)
        }
    }

    val Copy: ImageVector by lazy {
        outlinedIcon("Copy") {
            moveTo(8f, 8f)
            lineTo(19f, 8f)
            lineTo(19f, 20f)
            lineTo(8f, 20f)
            close()
            moveTo(5f, 16f)
            lineTo(5f, 4f)
            lineTo(15f, 4f)
        }
    }

    val Paste: ImageVector by lazy {
        outlinedIcon("Paste") {
            moveTo(6f, 5.5f)
            lineTo(18f, 5.5f)
            lineTo(18f, 20f)
            lineTo(6f, 20f)
            close()
            moveTo(9f, 3.5f)
            lineTo(15f, 3.5f)
            lineTo(15f, 7.5f)
            lineTo(9f, 7.5f)
            close()
            moveTo(9f, 12f)
            lineTo(15f, 12f)
            moveTo(9f, 15.5f)
            lineTo(13f, 15.5f)
        }
    }

    val Heart: ImageVector by lazy {
        outlinedIcon("Heart") { heartShape() }
    }

    val HeartFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "Tipid.HeartFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).path(
            fill = SolidColor(Color.Black),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            heartShape()
        }.build()
    }

    val ChevronRight: ImageVector by lazy {
        outlinedIcon("ChevronRight") {
            moveTo(9.5f, 6f)
            lineTo(15.5f, 12f)
            lineTo(9.5f, 18f)
        }
    }
}

private fun outlinedIcon(
    name: String,
    build: PathBuilder.() -> Unit
): ImageVector =
    ImageVector.Builder(
        name = "Tipid.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(
        fill = null,
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round
    ) {
        build()
    }.build()

private fun PathBuilder.circle(
    centerX: Float,
    centerY: Float,
    radius: Float
) {
    moveTo(centerX + radius, centerY)
    arcTo(radius, radius, 0f, true, true, centerX - radius, centerY)
    arcTo(radius, radius, 0f, true, true, centerX + radius, centerY)
    close()
}

private fun PathBuilder.heartShape() {
    moveTo(12f, 20f)
    curveTo(12f, 20f, 4f, 14.5f, 4f, 9f)
    curveTo(4f, 6.5f, 6f, 4.5f, 8.2f, 4.5f)
    curveTo(9.8f, 4.5f, 11.2f, 5.4f, 12f, 6.8f)
    curveTo(12.8f, 5.4f, 14.2f, 4.5f, 15.8f, 4.5f)
    curveTo(18f, 4.5f, 20f, 6.5f, 20f, 9f)
    curveTo(20f, 14.5f, 12f, 20f, 12f, 20f)
    close()
}
