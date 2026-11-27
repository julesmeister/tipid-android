package com.julesmeister.tipid.feature.profile.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.feature.auth.AuthMessage
import com.julesmeister.tipid.feature.auth.AuthSoftField
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.theme.TipidThemeTokens

// The artwork is always light-toned, so overlay text uses fixed ink in both themes.
private val PreviewInk = Color(0xFF1A1A18)
private val PreviewInkSoft = Color(0xFF4A4740)

@Composable
fun CompleteProfileScreen(
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CompleteProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val spacing = TipidThemeTokens.spacing
    val enabled = !uiState.isSubmitting

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Tipid",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )

                ProfilePreviewCard(
                    displayName = uiState.displayName,
                    username = uiState.username
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
                ) {
                    TipidEyebrow(text = "One last step")

                    Text(
                        text = "Set up your profile",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Text(
                        text = "Choose how you'll appear across Tipid.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                uiState.errorMessage?.let { message ->
                    AuthMessage(
                        message = message,
                        isError = true
                    )
                }

                AuthSoftField(
                    value = uiState.displayName,
                    onValueChange = viewModel::onDisplayNameChanged,
                    label = "Display name",
                    placeholder = "e.g. Jules",
                    enabled = enabled,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    )
                )

                AuthSoftField(
                    value = uiState.username,
                    onValueChange = viewModel::onUsernameChanged,
                    label = "Username",
                    placeholder = "e.g. julesmeister",
                    supportingText = "3-30 letters, numbers, or underscores.",
                    enabled = enabled,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        imeAction = ImeAction.Done
                    )
                )

                Spacer(modifier = Modifier.height(spacing.micro))

                TipidPrimaryButton(
                    text = if (uiState.isSubmitting) "Saving..." else "Continue",
                    onClick = {
                        viewModel.submit(onSuccess = onCompleted)
                    },
                    enabled = enabled
                )

                Text(
                    text = "Your profile is linked to your signed-in account. Tipid never asks for your password again here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = spacing.extraSmall)
                )

                Spacer(modifier = Modifier.height(spacing.medium))
            }
        }
    }
}

@Composable
private fun ProfilePreviewCard(
    displayName: String,
    username: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(MaterialTheme.shapes.extraLarge)
    ) {
        TipidArtwork(
            modifier = Modifier.fillMaxSize(),
            seed = 3
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(PreviewInk),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ProfileSetupPresentation.initials(displayName, username),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color(0xFFF6F4EF)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = ProfileSetupPresentation.previewName(displayName),
                    style = MaterialTheme.typography.titleLarge,
                    color = PreviewInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = ProfileSetupPresentation.handle(username),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PreviewInkSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
