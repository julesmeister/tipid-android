package com.julesmeister.tipid.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.theme.TipidThemeTokens

@Composable
fun AuthScreen(
    onClose: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pageCopy = AuthPresentation.copy(state.mode)

    BackHandler {
        if (!viewModel.goBack()) {
            onClose()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val useWideLayout = maxWidth >= 760.dp

            if (useWideLayout) {
                Row(
                    modifier = Modifier.fillMaxSize()
                ) {
                    AuthArtworkPanel(
                        modifier = Modifier
                            .weight(0.88f)
                            .fillMaxHeight(),
                        mode = state.mode
                    )

                    AuthFormPanel(
                        state = state,
                        pageCopy = pageCopy,
                        onClose = onClose,
                        viewModel = viewModel,
                        modifier = Modifier
                            .weight(1.12f)
                            .fillMaxHeight()
                    )
                }
            } else {
                AuthFormPanel(
                    state = state,
                    pageCopy = pageCopy,
                    onClose = onClose,
                    viewModel = viewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun AuthFormPanel(
    state: AuthUiState,
    pageCopy: AuthPageCopy,
    onClose: () -> Unit,
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier
) {
    val spacing = TipidThemeTokens.spacing
    val enabled = !state.isBusy

    var passwordVisible by rememberSaveable {
        mutableStateOf(false)
    }

    var newPasswordVisible by rememberSaveable {
        mutableStateOf(false)
    }

    Column(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.medium
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AuthTopLine(
                mode = state.mode,
                onClose = onClose,
                onBack = {
                    if (!viewModel.goBack()) {
                        onClose()
                    }
                }
            )

            if (AuthPresentation.showsModeSelector(state.mode)) {
                AuthModeSelector(
                    selected = state.mode,
                    onSelect = viewModel::switchMode
                )
            }

            if (state.mode == AuthMode.SIGN_IN) {
                AuthMobileArtwork()
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(
                    spacing.extraSmall
                )
            ) {
                TipidEyebrow(text = pageCopy.eyebrow)

                Text(
                    text = pageCopy.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Text(
                    text = pageCopy.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color =
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            state.info?.let { message ->
                AuthMessage(
                    message = message,
                    isError = false
                )
            }

            state.error?.let { message ->
                AuthMessage(
                    message = message,
                    isError = true
                )
            }

            AuthFields(
                state = state,
                enabled = enabled,
                passwordVisible = passwordVisible,
                newPasswordVisible = newPasswordVisible,
                onPasswordVisibilityChange = {
                    passwordVisible = !passwordVisible
                },
                onNewPasswordVisibilityChange = {
                    newPasswordVisible = !newPasswordVisible
                },
                viewModel = viewModel
            )

            AuthSecondaryActions(
                state = state,
                enabled = enabled,
                viewModel = viewModel
            )

            TipidPrimaryButton(
                text =
                    if (state.isBusy) {
                        "Please wait..."
                    } else {
                        pageCopy.primaryAction
                    },
                onClick = viewModel::submit,
                enabled = enabled
            )

            AuthSecurityNote(
                modifier = Modifier.padding(
                    top = spacing.extraSmall
                )
            )

            Spacer(
                modifier = Modifier.height(spacing.medium)
            )
        }
    }
}

@Composable
private fun AuthTopLine(
    mode: AuthMode,
    onClose: () -> Unit,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Tipid",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )

        TextButton(
            onClick =
                if (AuthPresentation.showsBackAction(mode)) {
                    onBack
                } else {
                    onClose
                }
        ) {
            Text(
                if (AuthPresentation.showsBackAction(mode)) {
                    "Back"
                } else {
                    "Not now"
                }
            )
        }
    }
}

@Composable
private fun AuthFields(
    state: AuthUiState,
    enabled: Boolean,
    passwordVisible: Boolean,
    newPasswordVisible: Boolean,
    onPasswordVisibilityChange: () -> Unit,
    onNewPasswordVisibilityChange: () -> Unit,
    viewModel: AuthViewModel
) {
    when (state.mode) {
        AuthMode.SIGN_IN -> {
            EmailField(
                value = state.email,
                enabled = enabled,
                onValueChange = viewModel::onEmailChange
            )

            PasswordField(
                value = state.password,
                enabled = enabled,
                visible = passwordVisible,
                label = "Password",
                placeholder = "Your password",
                onValueChange = viewModel::onPasswordChange,
                onVisibilityChange =
                    onPasswordVisibilityChange
            )
        }

        AuthMode.SIGN_UP -> {
            AuthSoftField(
                value = state.displayName,
                onValueChange =
                    viewModel::onDisplayNameChange,
                label = "Your name",
                placeholder = "What should Tipid call you?",
                enabled = enabled,
                keyboardOptions = KeyboardOptions(
                    capitalization =
                        KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                )
            )

            EmailField(
                value = state.email,
                enabled = enabled,
                onValueChange = viewModel::onEmailChange
            )

            PasswordField(
                value = state.password,
                enabled = enabled,
                visible = passwordVisible,
                label = "Password",
                placeholder = "Create a secure password",
                supportingText =
                    "8+ characters with uppercase, lowercase, " +
                        "a number, and a symbol.",
                onValueChange = viewModel::onPasswordChange,
                onVisibilityChange =
                    onPasswordVisibilityChange
            )
        }

        AuthMode.VERIFY -> {
            AuthSoftField(
                value = state.code,
                onValueChange = viewModel::onCodeChange,
                label = "Verification code",
                placeholder = "6-digit code",
                supportingText =
                    "Sent to " +
                        AuthPresentation.obfuscatedEmail(
                            state.email
                        ),
                enabled = enabled,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done
                )
            )
        }

        AuthMode.FORGOT -> {
            EmailField(
                value = state.email,
                enabled = enabled,
                onValueChange = viewModel::onEmailChange,
                imeAction = ImeAction.Done
            )
        }

        AuthMode.RESET -> {
            AuthSoftField(
                value = state.code,
                onValueChange = viewModel::onCodeChange,
                label = "Reset code",
                placeholder = "6-digit code",
                enabled = enabled,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Next
                )
            )

            PasswordField(
                value = state.newPassword,
                enabled = enabled,
                visible = newPasswordVisible,
                label = "New password",
                placeholder = "Choose a secure password",
                supportingText =
                    "8+ characters with uppercase, lowercase, " +
                        "a number, and a symbol.",
                onValueChange =
                    viewModel::onNewPasswordChange,
                onVisibilityChange =
                    onNewPasswordVisibilityChange
            )
        }
    }
}

@Composable
private fun EmailField(
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    imeAction: ImeAction = ImeAction.Next
) {
    AuthSoftField(
        value = value,
        onValueChange = onValueChange,
        label = "Email",
        placeholder = "you@example.com",
        enabled = enabled,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = imeAction
        )
    )
}

@Composable
private fun PasswordField(
    value: String,
    enabled: Boolean,
    visible: Boolean,
    label: String,
    placeholder: String,
    supportingText: String? = null,
    onValueChange: (String) -> Unit,
    onVisibilityChange: () -> Unit
) {
    AuthSoftField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = placeholder,
        supportingText = supportingText,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        ),
        visualTransformation =
            if (visible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
        trailingAction = {
            PasswordVisibilityAction(
                visible = visible,
                onClick = onVisibilityChange
            )
        }
    )
}

@Composable
private fun AuthSecondaryActions(
    state: AuthUiState,
    enabled: Boolean,
    viewModel: AuthViewModel
) {
    when (state.mode) {
        AuthMode.SIGN_IN -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = {
                        viewModel.switchMode(AuthMode.FORGOT)
                    },
                    enabled = enabled
                ) {
                    Text("Forgot password?")
                }
            }
        }

        AuthMode.VERIFY -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = viewModel::resendCode,
                    enabled = enabled
                ) {
                    Text("Send another code")
                }
            }
        }

        AuthMode.RESET -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = viewModel::resendResetCode,
                    enabled = enabled
                ) {
                    Text("Send another code")
                }
            }
        }

        AuthMode.SIGN_UP,
        AuthMode.FORGOT -> Unit
    }
}

@Composable
private fun AuthMobileArtwork() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(MaterialTheme.shapes.extraLarge)
    ) {
        TipidArtwork(
            modifier = Modifier.fillMaxSize(),
            seed = 7
        )
    }
}

@Composable
private fun AuthArtworkPanel(
    mode: AuthMode,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
    ) {
        TipidArtwork(
            modifier = Modifier.fillMaxSize(),
            seed = mode.ordinal + 7
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(36.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TipidEyebrow(text = "Waste less")

            Text(
                text = "Buy with intention.\nCook with what you have.",
                style = MaterialTheme.typography.headlineLarge,
                color = androidx.compose.ui.graphics.Color(
                    0xFF1A1A18
                )
            )
        }
    }
}
