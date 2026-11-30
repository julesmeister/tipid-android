package com.julesmeister.tipid.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.feature.pantry.PantryOptionGroup
import com.julesmeister.tipid.feature.pantry.PantryQuantityStepper
import com.julesmeister.tipid.feature.pantry.PantrySoftField

/*
 * Tipid shared form controls.
 * One API for sheets and screens; the look matches the New ingredient sheet.
 * Field, stepper, and option chips currently delegate to the Pantry
 * implementations so both forms render identically.
 */

@Composable
fun TipidSheetHandle() {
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

@Composable
fun TipidSheetTitle(
    eyebrow: String,
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionEnabled: Boolean = true
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            TipidEyebrow(text = eyebrow)
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction, enabled = actionEnabled) { Text(actionLabel) }
        }
    }
}

@Composable
fun TipidFormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    modifier: Modifier = Modifier
) {
    PantrySoftField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = placeholder,
        modifier = modifier,
        keyboardOptions = keyboardOptions
    )
}

@Composable
fun TipidFormStepper(
    value: String,
    onValueChange: (String) -> Unit,
    unitLabel: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    PantryQuantityStepper(
        value = value,
        onValueChange = onValueChange,
        unitLabel = unitLabel,
        onDecrement = onDecrement,
        onIncrement = onIncrement
    )
}

@Composable
fun <T> TipidFormOptions(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit
) {
    PantryOptionGroup(
        title = title,
        options = options,
        selected = selected,
        label = label,
        onSelect = onSelect
    )
}

/** Soft grouped block, like the Dates section in New ingredient. */
@Composable
fun TipidFormSection(
    title: String,
    caption: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TipidEyebrow(text = title)
            if (!caption.isNullOrBlank()) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            content()
        }
    }
}

/** Tappable value row for dates and pickers. */
@Composable
fun TipidFormValueRow(
    label: String,
    value: String,
    supporting: String? = null,
    actionLabel: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(colors.surfaceContainer)
            .then(
                if (onClick != null) {
                    Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            TipidEyebrow(text = label)
            Text(text = value, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            if (!supporting.isNullOrBlank()) {
                Text(text = supporting, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
        if (actionLabel != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) colors.onSurface else colors.onSurfaceVariant
            )
        }
    }
}

/** Multi-line soft field, same look as TipidFormField. */
@Composable
fun TipidFormTextArea(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    minLines: Int = 3,
    maxLines: Int = Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    var focused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val container by animateColorAsState(
        targetValue = if (focused) colors.surface else colors.surfaceContainer,
        label = "tipidTextAreaContainer"
    )
    val outline by animateColorAsState(
        targetValue = if (focused) colors.onBackground.copy(alpha = 0.16f) else Color.Transparent,
        label = "tipidTextAreaOutline"
    )
    Column(
        modifier = modifier.fillMaxWidth().clip(shape).background(container)
            .border(1.dp, outline, shape).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        TipidEyebrow(text = label)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.onBackground),
            keyboardOptions = keyboardOptions,
            minLines = minLines,
            maxLines = maxLines,
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                    inner()
                }
            }
        )
    }
}
