package com.julesmeister.tipid.feature.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.theme.TipidThemeTokens

/**
 * Flat, filled authentication field.
 *
 * Focus uses a quiet all-around outline rather than a bottom indicator.
 * The label stays inside the field, keeping the form compact.
 */
@Composable
internal fun AuthSoftField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    supportingText: String? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val spacing = TipidThemeTokens.spacing
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }

    var focused by remember {
        mutableStateOf(false)
    }

    val containerColor by animateColorAsState(
        targetValue =
            if (focused) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        label = "authFieldContainer"
    )

    val outlineColor by animateColorAsState(
        targetValue =
            when {
                errorText != null -> {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                }

                focused -> {
                    MaterialTheme.colorScheme.onBackground.copy(alpha = 0.18f)
                }

                else -> {
                    Color.Transparent
                }
            },
        label = "authFieldOutline"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.micro)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(containerColor)
                .border(
                    width = 1.dp,
                    color = outlineColor,
                    shape = MaterialTheme.shapes.medium
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = remember {
                        MutableInteractionSource()
                    },
                    indication = null
                ) {
                    focusRequester.requestFocus()
                }
                .padding(
                    horizontal = spacing.medium,
                    vertical = 11.dp
                ),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TipidEyebrow(text = label)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(
                    spacing.extraSmall
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .onFocusChanged {
                            focused = it.isFocused
                        },
                    enabled = enabled,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(
                        MaterialTheme.colorScheme.onBackground
                    ),
                    keyboardOptions = keyboardOptions,
                    keyboardActions = KeyboardActions(
                        onNext = {
                            focusManager.moveFocus(FocusDirection.Next)
                        },
                        onDone = {
                            focusManager.clearFocus()
                        }
                    ),
                    visualTransformation = visualTransformation,
                    decorationBox = { innerTextField ->
                        Box(
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (
                                value.isEmpty() &&
                                placeholder.isNotEmpty()
                            ) {
                                Text(
                                    text = placeholder,
                                    style =
                                        MaterialTheme.typography.bodyLarge,
                                    color =
                                        MaterialTheme.colorScheme
                                            .onSurfaceVariant
                                            .copy(alpha = 0.52f)
                                )
                            }

                            innerTextField()
                        }
                    }
                )

                trailingAction?.invoke()
            }
        }

        when {
            errorText != null -> {
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(
                        horizontal = spacing.extraSmall
                    )
                )
            }

            !supportingText.isNullOrBlank() -> {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodySmall,
                    color =
                        MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        horizontal = spacing.extraSmall
                    )
                )
            }
        }
    }
}

@Composable
internal fun PasswordVisibilityAction(
    visible: Boolean,
    onClick: () -> Unit
) {
    Text(
        text =
            if (visible) {
                "Hide"
            } else {
                "Show"
            },
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel =
                    if (visible) {
                        "Hide password"
                    } else {
                        "Show password"
                    },
                onClick = onClick
            )
            .padding(
                horizontal = 8.dp,
                vertical = 6.dp
            )
    )
}

/**
 * Sign-in/Create-account selector using one quiet filled rail.
 */
@Composable
internal fun AuthModeSelector(
    selected: AuthMode,
    onSelect: (AuthMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(
                MaterialTheme.colorScheme.surfaceContainer
            )
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AuthModeOption(
            text = "Sign in",
            selected = selected == AuthMode.SIGN_IN,
            onClick = {
                onSelect(AuthMode.SIGN_IN)
            },
            modifier = Modifier.weight(1f)
        )

        AuthModeOption(
            text = "Create account",
            selected = selected == AuthMode.SIGN_UP,
            onClick = {
                onSelect(AuthMode.SIGN_UP)
            },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AuthModeOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue =
            if (selected) {
                MaterialTheme.colorScheme.onBackground
            } else {
                Color.Transparent
            },
        label = "authModeContainer"
    )

    val contentColor by animateColorAsState(
        targetValue =
            if (selected) {
                MaterialTheme.colorScheme.background
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        label = "authModeContent"
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .clickable(
                role = Role.Tab,
                onClick = onClick
            )
            .padding(
                horizontal = 12.dp,
                vertical = 10.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor
        )
    }
}

@Composable
internal fun AuthMessage(
    message: String,
    isError: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color =
            if (isError) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
        contentColor =
            if (isError) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
        shadowElevation = 0.dp
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(
                horizontal = 14.dp,
                vertical = 12.dp
            )
        )
    }
}

@Composable
internal fun AuthSecurityNote(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .widthIn(max = 380.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary)
        )

        Text(
            text =
                "Credentials go directly to Amazon Cognito. " +
                    "Tipid never stores your password.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
