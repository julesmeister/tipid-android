package com.julesmeister.tipid.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first

/** Landscape tablet: wide enough for list plus panel, and a tablet-sized screen. */
@Composable
fun tipidUseSidePanel(): Boolean {
    val configuration = LocalConfiguration.current
    return configuration.screenWidthDp >= 840 && configuration.smallestScreenWidthDp >= 600
}

@Composable
fun tipidSidePanelWidth(): Dp = (tipidScreenWidth() * 0.4f).coerceIn(340.dp, 440.dp)

private val PanelEnter = expandHorizontally(tween(260), expandFrom = Alignment.End) + fadeIn(tween(200))
private val PanelExit = shrinkHorizontally(tween(220), shrinkTowards = Alignment.End) + fadeOut(tween(160))

/** Slides in, and slides out before onClose runs. Back and the close button both animate out. */
@Composable
fun TipidSidePanel(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val state = remember { MutableTransitionState(false).apply { targetState = true } }
    val latestClose by rememberUpdatedState(onClose)
    val requestClose: () -> Unit = { state.targetState = false }
    BackHandler(onBack = requestClose)
    LaunchedEffect(state) {
        snapshotFlow { !state.currentState && !state.targetState }.first { it }
        latestClose()
    }
    AnimatedVisibility(visibleState = state, modifier = modifier, enter = PanelEnter, exit = PanelExit) {
        PanelChrome(onClose = requestClose, content = content)
    }
}

/** A panel that stays in the tree. It animates in and out as open changes. */
@Composable
fun TipidSidePanelHost(
    open: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(enabled = open, onBack = onClose)
    AnimatedVisibility(visible = open, modifier = modifier, enter = PanelEnter, exit = PanelExit) {
        PanelChrome(onClose = onClose, content = content)
    }
}

@Composable
private fun PanelChrome(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .width(tipidSidePanelWidth())
            .fillMaxHeight()
            .background(colors.background)
    ) {
        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(colors.outlineVariant))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainer)
                        .clickable(role = Role.Button, onClickLabel = "Close panel", onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "\u2715", style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                }
            }
            content()
        }
    }
}

/** Phones and portrait keep the bottom sheet; landscape tablets use the side panel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TipidSheetOrPanel(
    asPanel: Boolean,
    onDismiss: () -> Unit,
    skipPartiallyExpanded: Boolean = true,
    sheetMaxWidth: Dp = BottomSheetDefaults.SheetMaxWidth,
    content: @Composable ColumnScope.() -> Unit
) {
    if (asPanel) {
        TipidSidePanel(onClose = onDismiss, content = content)
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetMaxWidth = sheetMaxWidth,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded),
            containerColor = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
            dragHandle = { TipidSheetGrip() },
            content = content
        )
    }
}

@Composable
private fun TipidSheetGrip() {
    Box(modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)) {
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outline)
        )
    }
}
