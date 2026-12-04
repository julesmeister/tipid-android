package com.julesmeister.tipid.feature.cooking

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.toneColor
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

/** Everything the cooking screen can ask the session to do. Timer values are in seconds. */
data class CookingModeActions(
    val onMinimize: () -> Unit,
    val onGoTo: (Int) -> Unit,
    val onSetTimer: (Int, Int) -> Unit,
    val onToggleTimer: (Int) -> Unit,
    val onAdjustTimer: (Int, Int) -> Unit,
    val onResetTimer: (Int) -> Unit,
    val onRemoveTimer: (Int) -> Unit,
    val onFinish: () -> Unit,
    val onDiscard: () -> Unit,
    val onSetRemaining: (Int, Int) -> Unit = { _, _ -> },
    val onDialTimer: (Int, Int) -> Unit = { _, _ -> },
    val onSetEstimates: (Map<Int, Int>) -> Unit = { },
    val onStopAlarm: () -> Unit = { }
)

private fun copyCookingText(context: Context, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    manager.setPrimaryClip(ClipData.newPlainText("Tipid step times", text))
}

private fun readCookingClipboard(context: Context): String? {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = manager.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()
}

/** Full cooking mode: highlighted step, a timer card with a draggable bar, and a rotary dial beside it. */
@Composable
fun CookingModeScreen(session: CookingSession, now: () -> Long, actions: CookingModeActions, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val current = session.current.coerceIn(0, session.steps.lastIndex)
    var confirmEnd by remember { mutableStateOf(false) }
    var soundName by remember { mutableStateOf(CookingAlarmPlayer.soundName(context)) }
    LaunchedEffect(confirmEnd) {
        if (confirmEnd) {
            delay(3_000L)
            confirmEnd = false
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val picked = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            CookingAlarmPlayer.save(context, picked)
            soundName = CookingAlarmPlayer.soundName(context)
            CookingAlarmPlayer.preview(context)
        }
    }
    val pickSound: () -> Unit = {
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Cooking alarm sound")
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, CookingAlarmPlayer.soundUri(context))
        runCatching { picker.launch(intent) }
    }
    BackHandler { actions.onMinimize() }
    val listState = rememberLazyListState()
    LaunchedEffect(current) { listState.animateScrollToItem(current) }
    val timer = session.timers[current]
    val estimate = session.estimates[current] ?: CookingSessionLogic.suggestedSeconds(session.steps[current])
    Surface(modifier = modifier.fillMaxSize(), color = colors.background) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f).padding(top = 2.dp)) {
                    Text("COOKING NOW", style = MaterialTheme.typography.labelSmall, color = colors.primary)
                    Text(session.title, style = MaterialTheme.typography.headlineSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                HeaderPill("Minimize", colors.surfaceContainerHigh, colors.onSurface, onClick = actions.onMinimize)
                HeaderPill(
                    label = if (confirmEnd) "End cooking?" else "\u2715",
                    container = if (confirmEnd) colors.error else colors.surfaceContainerHigh,
                    ink = if (confirmEnd) colors.onError else colors.onSurface,
                    round = !confirmEnd,
                    onClick = { if (confirmEnd) actions.onDiscard() else confirmEnd = true }
                )
            }
            LinearProgressIndicator(
                progress = { (current + 1).toFloat() / session.steps.size },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                color = colors.primary,
                trackColor = colors.surfaceContainerHigh
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Step " + (current + 1) + " of " + session.steps.size, style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                HeaderLink("Copy times") {
                    copyCookingText(context, CookingSessionLogic.stepTimesPrompt(session.title, session.steps))
                    Toast.makeText(context, "Prompt copied. Paste it into any AI, then copy its reply.", Toast.LENGTH_LONG).show()
                }
                HeaderLink("Paste times") {
                    val parsed = CookingSessionLogic.parseStepTimes(readCookingClipboard(context).orEmpty(), session.steps.size)
                    if (parsed.isEmpty()) {
                        Toast.makeText(context, "No step times found. Copy the AI reply first.", Toast.LENGTH_LONG).show()
                    } else {
                        actions.onSetEstimates(parsed)
                        Toast.makeText(context, "Added times for " + parsed.size + " steps.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 520.dp
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.weight(1f)) {
                        StepTimerPanel(current, timer, estimate, now, actions, !wide, soundName, pickSound)
                    }
                    val dialMinutes = ((timer?.durationSeconds ?: estimate ?: 0) + 30) / 60
                    TimerDial(dialMinutes, if (wide) 176.dp else 128.dp) { minutes ->
                        actions.onDialTimer(current, minutes * 60)
                    }
                }
            }
            LazyColumn(modifier = Modifier.weight(1f), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(session.steps) { index, text ->
                    val aiEstimate = session.estimates[index]
                    val stepEstimate = remember(text, aiEstimate) { aiEstimate ?: CookingSessionLogic.suggestedSeconds(text) }
                    CookingStepCard(index, text, index == current, index < current, session.timers[index], stepEstimate,
                        session.estimates.containsKey(index), now) { actions.onGoTo(index) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { actions.onGoTo(current - 1) }, enabled = current > 0,
                    modifier = Modifier.weight(1f).height(52.dp)) { Text("Previous") }
                Button(
                    onClick = { if (current < session.steps.lastIndex) actions.onGoTo(current + 1) else actions.onFinish() },
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Text(if (current < session.steps.lastIndex) "Next step" else "Finish cooking")
                }
            }
        }
    }
}

@Composable
private fun HeaderLink(label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = colors.onPrimaryContainer,
        modifier = Modifier.clip(CircleShape).background(colors.primaryContainer.copy(alpha = 0.7f))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
private fun HeaderPill(label: String, container: Color, ink: Color, round: Boolean = false, onClick: () -> Unit) {
    val fill by animateColorAsState(container, tween(200), label = "cookHeaderPill")
    Box(
        modifier = Modifier.height(40.dp).then(if (round) Modifier.width(40.dp) else Modifier.widthIn(min = 40.dp))
            .clip(RoundedCornerShape(20.dp)).background(fill).clickable(onClick = onClick)
            .padding(horizontal = if (round) 0.dp else 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1)
    }
}

@Composable
private fun TimerActionButton(
    label: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
        contentPadding = PaddingValues(horizontal = 24.dp)
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun AlarmSoundChip(name: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val ink = LocalContentColor.current
    Row(
        modifier = modifier.height(52.dp).clip(CircleShape).background(ink.copy(alpha = 0.10f))
            .clickable(onClickLabel = "Change alarm sound", onClick = onClick).padding(start = 6.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(ink.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Text("\uD83D\uDD14", style = MaterialTheme.typography.titleSmall)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text("Alarm sound", style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.7f))
            Text(name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("\u203A", style = MaterialTheme.typography.titleMedium, color = ink.copy(alpha = 0.7f))
    }
}

@Composable
private fun StepTimerPanel(
    index: Int, timer: CookingStepTimer?, estimate: Int?, nowAt: () -> Long, actions: CookingModeActions,
    compact: Boolean, soundName: String, onPickSound: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val now = nowAt()
    val done = timer?.done(now) == true
    val left = timer?.remaining(now) ?: 0
    val fill by animateColorAsState(if (done) colors.errorContainer else colors.primaryContainer, tween(240), label = "cookTimerFill")
    val ink = if (done) colors.onErrorContainer else colors.onPrimaryContainer
    val go = TipidListTone.Positive.toneColor()
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = fill, contentColor = ink) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val split = maxWidth >= 560.dp
            val clockStyle = if (compact && !split) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium
            val readout: @Composable ColumnScope.() -> Unit = {
                if (timer == null) {
                    Text(if (estimate != null) "This step takes about" else "No timer for this step",
                        style = MaterialTheme.typography.labelLarge)
                    Text(CookingSessionLogic.clock(estimate ?: 0), style = clockStyle, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.alpha(if (estimate != null) 1f else 0.45f))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 5, 10, 15).forEach { m -> TimerChip(m.toString() + " min", true) { actions.onSetTimer(index, m * 60) } }
                    }
                } else {
                    Text(if (done) "Time's up" else if (timer.running) "Step timer" else "Paused",
                        style = MaterialTheme.typography.labelLarge)
                    Text(CookingSessionLogic.clock(left), style = clockStyle, fontWeight = FontWeight.SemiBold)
                    DraggableTimeBar(timer.durationSeconds, left, ink) { seconds -> actions.onSetRemaining(index, seconds) }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TimerChip("\u22121 min", left > 0) { actions.onAdjustTimer(index, -60) }
                        TimerChip("+1 min", true) { actions.onAdjustTimer(index, 60) }
                        TimerChip("+5 min", true) { actions.onAdjustTimer(index, 300) }
                        TimerChip("Reset", true) { actions.onStopAlarm(); actions.onResetTimer(index) }
                        TimerChip("Remove", true) { actions.onStopAlarm(); actions.onRemoveTimer(index) }
                    }
                }
            }
            val action: @Composable (Modifier) -> Unit = { m ->
                if (timer == null) {
                    if (estimate != null) TimerActionButton("\u25B6  Start", go, Color.White, m) { actions.onSetTimer(index, estimate) }
                } else {
                    when {
                        done -> TimerActionButton("Got it", colors.error, colors.onError, m) {
                            actions.onStopAlarm(); actions.onResetTimer(index)
                        }
                        timer.running -> TimerActionButton("\u275A\u275A  Pause", colors.inverseSurface, colors.inverseOnSurface, m) {
                            actions.onToggleTimer(index)
                        }
                        else -> TimerActionButton(
                            if (left == timer.durationSeconds) "\u25B6  Start" else "\u25B6  Resume", go, Color.White, m
                        ) { actions.onToggleTimer(index) }
                    }
                }
            }
            if (split) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) { readout() }
                    Column(modifier = Modifier.width(260.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AlarmSoundChip(soundName, onPickSound, Modifier.fillMaxWidth())
                        action(Modifier.fillMaxWidth())
                    }
                }
            } else {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    readout()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AlarmSoundChip(soundName, onPickSound, Modifier.weight(1f))
                        action(Modifier)
                    }
                }
            }
        }
    }
}

/** Time-left bar you can tap or drag, even while the timer runs. */
@Composable
private fun DraggableTimeBar(duration: Int, left: Int, ink: Color, onSet: (Int) -> Unit) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val set by rememberUpdatedState(onSet)
    val total = duration.coerceAtLeast(1)
    val shown = dragging ?: (left.toFloat() / total).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(
            modifier = Modifier.fillMaxWidth().height(28.dp)
                .pointerInput(total) {
                    detectTapGestures { o ->
                        set(((1f - (o.x / size.width).coerceIn(0f, 1f)) * total).roundToInt())
                    }
                }
                .pointerInput(total) {
                    detectHorizontalDragGestures(
                        onDragStart = { o -> dragging = 1f - (o.x / size.width).coerceIn(0f, 1f) },
                        onDragEnd = {
                            val value = dragging
                            if (value != null) set((value * total).roundToInt())
                            dragging = null
                        },
                        onDragCancel = { dragging = null }
                    ) { change, _ ->
                        change.consume()
                        dragging = 1f - (change.position.x / size.width).coerceIn(0f, 1f)
                    }
                }
        ) {
            val active = dragging != null
            Canvas(modifier = Modifier.fillMaxSize()) {
                val y = size.height / 2f
                val x = size.width * (1f - shown)
                val stroke = 6.dp.toPx()
                drawLine(ink.copy(alpha = 0.18f), Offset(0f, y), Offset(size.width, y), strokeWidth = stroke, cap = StrokeCap.Round)
                drawLine(ink, Offset(0f, y), Offset(x, y), strokeWidth = stroke, cap = StrokeCap.Round)
                drawCircle(ink, radius = (if (active) 11.dp else 8.dp).toPx(), center = Offset(x, y))
            }
        }
        val value = dragging
        if (value != null) {
            Text("Set to " + CookingSessionLogic.clock((value * total).roundToInt()) + " left",
                style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Clock dial: drag the hand round to set minutes. Ticks with sound and vibration; full turns go past 60. */
@Composable
private fun TimerDial(minutes: Int, diameter: Dp, onCommit: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val tick = remember { runCatching { ToneGenerator(AudioManager.STREAM_SYSTEM, 40) }.getOrNull() }
    DisposableEffect(Unit) { onDispose { tick?.release() } }
    val commit by rememberUpdatedState(onCommit)
    val lastTick = remember { longArrayOf(0L) }
    var value by remember(minutes) { mutableIntStateOf(minutes.coerceIn(0, 180)) }
    var dragging by remember { mutableStateOf(false) }
    var lastAngle by remember { mutableFloatStateOf(0f) }
    var accumulated by remember { mutableFloatStateOf(0f) }
    fun angleOf(p: Offset, w: Int, h: Int): Float {
        val deg = Math.toDegrees(atan2((p.x - w / 2f).toDouble(), (h / 2f - p.y).toDouble())).toFloat()
        return if (deg < 0f) deg + 360f else deg
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier.size(diameter).pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { o ->
                        dragging = true
                        lastAngle = angleOf(o, size.width, size.height)
                        accumulated = value * 6f
                    },
                    onDragEnd = { dragging = false; commit(value) },
                    onDragCancel = { dragging = false }
                ) { change, _ ->
                    change.consume()
                    val a = angleOf(change.position, size.width, size.height)
                    var d = a - lastAngle
                    if (d > 180f) d -= 360f
                    if (d < -180f) d += 360f
                    lastAngle = a
                    accumulated = (accumulated + d).coerceIn(0f, 180f * 6f)
                    val next = (accumulated / 6f).roundToInt()
                    if (next != value) {
                        value = next
                        val tickAt = android.os.SystemClock.uptimeMillis()
                        if (tickAt - lastTick[0] >= 45L) {
                            lastTick[0] = tickAt
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            runCatching { tick?.startTone(ToneGenerator.TONE_PROP_BEEP, 15) }
                        }
                    }
                }
            },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ring = 10.dp.toPx()
                val r = size.minDimension / 2f - ring
                val c = center
                drawCircle(colors.surfaceContainerHigh, radius = r, center = c, style = Stroke(ring))
                for (i in 0 until 60) {
                    val rad = Math.toRadians(i * 6.0)
                    val major = i % 5 == 0
                    val inner = r - (if (major) 14.dp else 8.dp).toPx()
                    val outer = r - 3.dp.toPx()
                    drawLine(
                        colors.onSurfaceVariant.copy(alpha = if (major) 0.6f else 0.25f),
                        Offset(c.x + (inner * sin(rad)).toFloat(), c.y - (inner * cos(rad)).toFloat()),
                        Offset(c.x + (outer * sin(rad)).toFloat(), c.y - (outer * cos(rad)).toFloat()),
                        strokeWidth = (if (major) 2.dp else 1.dp).toPx()
                    )
                }
                val sweep = if (value > 0 && value % 60 == 0) 360f else (value % 60) * 6f
                drawArc(colors.primary, -90f, sweep, false, topLeft = Offset(c.x - r, c.y - r), size = Size(r * 2f, r * 2f),
                    style = Stroke(ring, cap = StrokeCap.Round))
                val rad = Math.toRadians(value * 6.0)
                val tip = Offset(c.x + (r * sin(rad)).toFloat(), c.y - (r * cos(rad)).toFloat())
                val hand = Offset(c.x + ((r - 22.dp.toPx()) * sin(rad)).toFloat(), c.y - ((r - 22.dp.toPx()) * cos(rad)).toFloat())
                drawLine(colors.primary, c, hand, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(colors.primary, radius = 4.dp.toPx(), center = c)
                drawCircle(colors.primary, radius = (if (dragging) 12.dp else 9.dp).toPx(), center = tip)
                drawCircle(colors.onPrimary, radius = 3.dp.toPx(), center = tip)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (value >= 60) (value / 60).toString() + "h " + (value % 60) + "m" else value.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (value < 60) Text("min", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
        }
        Text(if (dragging) "Release to set" else "Drag to set", style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant)
    }
}

@Composable
private fun TimerChip(label: String, enabled: Boolean, onClick: () -> Unit) {
    val ink = LocalContentColor.current
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.alpha(if (enabled) 1f else 0.4f).clip(CircleShape).background(ink.copy(alpha = 0.12f))
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun CookingStepCard(
    index: Int, step: String, active: Boolean, done: Boolean, timer: CookingStepTimer?, estimate: Int?,
    fromAi: Boolean, nowAt: () -> Long, onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val focus = active && timer?.running == true
    val fill by animateColorAsState(
        when { focus -> colors.primaryContainer; active -> colors.surface; else -> colors.surfaceContainer },
        tween(220), label = "cookStepFill"
    )
    val ink = if (focus) colors.onPrimaryContainer else if (done) colors.onSurfaceVariant else colors.onSurface
    val hasDetail = timer != null || estimate != null
    Surface(
        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).clickable(onClick = onClick),
        shape = MaterialTheme.shapes.extraLarge,
        color = fill,
        border = if (active) BorderStroke(if (focus) 3.dp else 2.dp, colors.primary) else null
    ) {
        Row(
            modifier = Modifier.padding(if (focus) 20.dp else 14.dp),
            horizontalArrangement = Arrangement.spacedBy(if (focus) 16.dp else 12.dp),
            verticalAlignment = if (hasDetail || focus) Alignment.Top else Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(if (focus) 44.dp else 32.dp).clip(CircleShape).background(
                    if (active) colors.primary else if (done) colors.secondaryContainer else colors.surfaceContainerHigh
                ),
                contentAlignment = Alignment.Center
            ) {
                Text(if (done) "\u2713" else (index + 1).toString(),
                    style = if (focus) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                    color = if (active) colors.onPrimary else colors.onSurface)
            }
            Column(
                modifier = Modifier.weight(1f).padding(top = if (focus) 8.dp else if (hasDetail) 5.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(if (focus) 12.dp else 4.dp)
            ) {
                if (focus) {
                    Text("DOING NOW", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold,
                        color = ink.copy(alpha = 0.7f))
                }
                Text(
                    text = step,
                    style = when {
                        focus -> MaterialTheme.typography.headlineSmall
                        active -> MaterialTheme.typography.bodyLarge
                        else -> MaterialTheme.typography.bodyMedium
                    },
                    fontWeight = if (focus) FontWeight.SemiBold else if (active) FontWeight.Medium else FontWeight.Normal,
                    color = ink,
                    textDecoration = if (done) TextDecoration.LineThrough else null
                )
                if (timer != null) {
                    StepCountdownLabel(timer, nowAt, focus)
                } else if (estimate != null) {
                    Text("\u23F1 about " + CookingSessionLogic.clock(estimate) + (if (fromAi) " \u00B7 AI estimate" else ""),
                        style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                }
            }
        }
    }
}

/** Only this label reads the clock, so the rest of the list does not redraw every tick. */
@Composable
private fun StepCountdownLabel(timer: CookingStepTimer, nowAt: () -> Long, large: Boolean) {
    val colors = MaterialTheme.colorScheme
    val now = nowAt()
    val over = timer.done(now)
    val label = if (over) "Time's up" else
        CookingSessionLogic.clock(timer.remaining(now)) + (if (timer.running) " left" else " \u00B7 paused")
    if (large) {
        Text(
            text = "\u23F1 " + label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (over) colors.onError else colors.onPrimary,
            modifier = Modifier.clip(CircleShape).background(if (over) colors.error else colors.primary)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        )
    } else {
        Text("\u23F1 " + label, style = MaterialTheme.typography.labelMedium, color = if (over) colors.error else colors.primary)
    }
}
