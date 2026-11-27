package com.julesmeister.tipid.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidTextField
import com.julesmeister.tipid.ui.theme.TipidThemeTokens

@Composable
fun AuthScreen(
    onClose: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = TipidThemeTokens.spacing
    val enabled = !state.isBusy

    BackHandler {
        if (!viewModel.goBack()) {
            onClose()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.medium),
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tipid",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                TextButton(
                    onClick = {
                        if (!viewModel.goBack()) {
                            onClose()
                        }
                    }
                ) {
                    Text(if (state.mode == AuthMode.SIGN_IN) "Not now" else "Back")
                }
            }

            Spacer(modifier = Modifier.height(spacing.large))

            Text(
                text = title(state.mode),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = subtitle(state.mode),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            state.info?.let { message ->
                MessageBanner(
                    message = message,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            state.error?.let { message ->
                MessageBanner(
                    message = message,
                    container = MaterialTheme.colorScheme.errorContainer,
                    content = MaterialTheme.colorScheme.onErrorContainer
                )
            }

            when (state.mode) {
                AuthMode.SIGN_IN -> {
                    EmailField(state.email, viewModel::onEmailChange, enabled)
                    TipidTextField(
                        value = state.password,
                        onValueChange = viewModel::onPasswordChange,
                        label = "Password",
                        enabled = enabled,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    TextButton(
                        onClick = { viewModel.switchMode(AuthMode.FORGOT) },
                        enabled = enabled
                    ) {
                        Text("Forgot password?")
                    }
                }

                AuthMode.SIGN_UP -> {
                    TipidTextField(
                        value = state.displayName,
                        onValueChange = viewModel::onDisplayNameChange,
                        label = "Your name",
                        enabled = enabled
                    )
                    EmailField(state.email, viewModel::onEmailChange, enabled)
                    TipidTextField(
                        value = state.password,
                        onValueChange = viewModel::onPasswordChange,
                        label = "Password",
                        supportingText = "8+ characters with uppercase, lowercase, a number, and a symbol.",
                        enabled = enabled,
                        visualTransformation = PasswordVisualTransformation()
                    )
                }

                AuthMode.VERIFY -> {
                    TipidTextField(
                        value = state.code,
                        onValueChange = viewModel::onCodeChange,
                        label = "6-digit code",
                        supportingText = "Sent to ${state.email.trim()}",
                        enabled = enabled
                    )
                    TextButton(onClick = viewModel::resendCode, enabled = enabled) {
                        Text("Resend code")
                    }
                }

                AuthMode.FORGOT -> {
                    EmailField(state.email, viewModel::onEmailChange, enabled)
                }

                AuthMode.RESET -> {
                    TipidTextField(
                        value = state.code,
                        onValueChange = viewModel::onCodeChange,
                        label = "6-digit code",
                        enabled = enabled
                    )
                    TipidTextField(
                        value = state.newPassword,
                        onValueChange = viewModel::onNewPasswordChange,
                        label = "New password",
                        supportingText = "8+ characters with uppercase, lowercase, a number, and a symbol.",
                        enabled = enabled,
                        visualTransformation = PasswordVisualTransformation()
                    )
                    TextButton(onClick = viewModel::resendResetCode, enabled = enabled) {
                        Text("Send a new code")
                    }
                }
            }

            TipidPrimaryButton(
                text = if (state.isBusy) "Please wait..." else primaryLabel(state.mode),
                onClick = viewModel::submit,
                enabled = enabled
            )

            when (state.mode) {
                AuthMode.SIGN_IN -> TextButton(
                    onClick = { viewModel.switchMode(AuthMode.SIGN_UP) },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("New to Tipid? Create an account")
                }

                AuthMode.SIGN_UP -> TextButton(
                    onClick = { viewModel.switchMode(AuthMode.SIGN_IN) },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Already have an account? Sign in")
                }

                else -> Unit
            }

            Spacer(modifier = Modifier.height(spacing.large))

            Text(
                text = "Your password goes directly to Amazon Cognito. Tipid never stores it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun EmailField(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean
) {
    TipidTextField(
        value = value,
        onValueChange = onValueChange,
        label = "Email",
        enabled = enabled
    )
}

@Composable
private fun MessageBanner(
    message: String,
    container: Color,
    content: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = container,
        contentColor = content
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(TipidThemeTokens.spacing.medium)
        )
    }
}

private fun title(mode: AuthMode): String =
    when (mode) {
        AuthMode.SIGN_IN -> "Welcome back"
        AuthMode.SIGN_UP -> "Create your account"
        AuthMode.VERIFY -> "Verify your email"
        AuthMode.FORGOT -> "Reset your password"
        AuthMode.RESET -> "Choose a new password"
    }

private fun subtitle(mode: AuthMode): String =
    when (mode) {
        AuthMode.SIGN_IN -> "Sign in to sync your pantry and plan meals."
        AuthMode.SIGN_UP -> "It only takes a minute."
        AuthMode.VERIFY -> "Enter the code we emailed you."
        AuthMode.FORGOT -> "We'll email you a code to reset it."
        AuthMode.RESET -> "Enter the code and your new password."
    }

private fun primaryLabel(mode: AuthMode): String =
    when (mode) {
        AuthMode.SIGN_IN -> "Sign in"
        AuthMode.SIGN_UP -> "Create account"
        AuthMode.VERIFY -> "Verify email"
        AuthMode.FORGOT -> "Send reset code"
        AuthMode.RESET -> "Update password"
    }
