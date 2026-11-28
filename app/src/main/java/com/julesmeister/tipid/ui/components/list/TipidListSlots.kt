package com.julesmeister.tipid.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.icons.TipidIcons

private val TipidAvatarPalette = listOf(
    Color(0xFF78966D),
    Color(0xFFB87968),
    Color(0xFFD39A5E),
    Color(0xFF7892AA),
    Color(0xFF9A7AA8),
    Color(0xFF5E9E9A)
)

private fun tipidAvatarColor(name: String): Color =
    TipidAvatarPalette[(name.hashCode() and Int.MAX_VALUE) % TipidAvatarPalette.size]

private fun tipidInitials(name: String): String =
    name.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "?" }

@Composable
fun TipidListIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tone: TipidListTone = TipidListTone.Neutral,
    emphasized: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val container = if (emphasized) colors.onBackground else tone.toneContainer()
    val ink = if (emphasized) colors.background else tone.toneInk()

    Box(
        modifier = modifier
            .size(TipidListDefaults.LeadingSize)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun TipidListAvatar(
    name: String,
    modifier: Modifier = Modifier,
    tinted: Boolean = false
) {
    val accent = tipidAvatarColor(name)

    Box(
        modifier = modifier
            .size(TipidListDefaults.LeadingSize)
            .clip(CircleShape)
            .background(
                if (tinted) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.inverseSurface
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = tipidInitials(name),
            style = MaterialTheme.typography.labelLarge,
            color = if (tinted) accent else MaterialTheme.colorScheme.inverseOnSurface
        )
    }
}

/** Overlapping avatars for households and shared lists. */
@Composable
fun TipidAvatarStack(
    names: List<String>,
    modifier: Modifier = Modifier,
    max: Int = 4,
    diameter: Dp = 28.dp
) {
    val shown = names.take(max.coerceAtLeast(1))
    val extra = names.size - shown.size
    val slots = shown.size + if (extra > 0) 1 else 0
    val step = diameter * 0.68f
    val ring = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .width(diameter + step * (slots - 1).coerceAtLeast(0))
            .height(diameter)
    ) {
        shown.forEachIndexed { index, name ->
            Box(
                modifier = Modifier
                    .offset(x = step * index)
                    .size(diameter)
                    .clip(CircleShape)
                    .background(ring)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(tipidAvatarColor(name)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tipidInitials(name),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
        if (extra > 0) {
            Box(
                modifier = Modifier
                    .offset(x = step * shown.size)
                    .size(diameter)
                    .clip(CircleShape)
                    .background(ring)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+$extra",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun TipidListThumbnail(
    seed: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(TipidListDefaults.LeadingSize)
            .clip(MaterialTheme.shapes.medium)
    ) {
        TipidArtwork(modifier = Modifier.fillMaxSize(), seed = seed)
    }
}

@Composable
fun TipidListDot(
    tone: TipidListTone,
    modifier: Modifier = Modifier
) {
    val color = if (tone == TipidListTone.Neutral) MaterialTheme.colorScheme.outline else tone.toneColor()

    Box(
        modifier = modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color)
    )
}

/** Circular progress for coverage, budgets, and freshness. */
@Composable
fun TipidListRing(
    progress: Float,
    modifier: Modifier = Modifier,
    tone: TipidListTone = TipidListTone.Accent,
    diameter: Dp = TipidListDefaults.LeadingSize,
    label: String? = null
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(500),
        label = "tipidListRing"
    )
    val track = MaterialTheme.colorScheme.surfaceContainer
    val arc = if (tone == TipidListTone.Neutral) MaterialTheme.colorScheme.onBackground else tone.toneColor()

    Box(
        modifier = modifier.size(diameter),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 3.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = track,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = arc,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun TipidListChevron(modifier: Modifier = Modifier) {
    Icon(
        imageVector = TipidIcons.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.size(18.dp)
    )
}

@Composable
fun TipidListCount(
    count: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 20.dp)
            .widthIn(min = 20.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun TipidListBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: TipidListTone = TipidListTone.Neutral
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(tone.toneContainer())
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tone.toneInk(),
            maxLines = 1
        )
    }
}

@Composable
fun TipidListCheck(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        targetValue = if (checked) colors.onBackground else Color.Transparent,
        animationSpec = tween(160),
        label = "tipidListCheckFill"
    )
    val ring by animateColorAsState(
        targetValue = if (checked) colors.onBackground else colors.outline,
        animationSpec = tween(160),
        label = "tipidListCheckRing"
    )
    val mark by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(160),
        label = "tipidListCheckMark"
    )
    val ink = colors.background

    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(fill)
            .border(1.5.dp, ring, CircleShape)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = onCheckedChange
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(12.dp)) {
            val path = Path().apply {
                moveTo(size.width * 0.08f, size.height * 0.55f)
                lineTo(size.width * 0.40f, size.height * 0.84f)
                lineTo(size.width * 0.94f, size.height * 0.18f)
            }
            drawPath(
                path = path,
                color = ink,
                alpha = mark,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}
