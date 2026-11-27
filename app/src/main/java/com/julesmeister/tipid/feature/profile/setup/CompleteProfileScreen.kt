package com.julesmeister.tipid.feature.profile.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun CompleteProfileScreen(
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CompleteProfileViewModel =
        hiltViewModel()
) {
    val uiState by
        viewModel.uiState
            .collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement =
            Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Complete your profile",
            style =
                MaterialTheme.typography
                    .headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            text =
                "Choose how you will appear " +
                    "inside Tipid.",
            color =
                MaterialTheme.colorScheme
                    .onSurfaceVariant
        )

        OutlinedTextField(
            value = uiState.username,
            onValueChange =
                viewModel::onUsernameChanged,
            label = {
                Text("Username")
            },
            supportingText = {
                Text(
                    "Letters, numbers, and underscores."
                )
            },
            singleLine = true,
            enabled = !uiState.isSubmitting,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = uiState.displayName,
            onValueChange =
                viewModel::onDisplayNameChanged,
            label = {
                Text("Display name")
            },
            singleLine = true,
            enabled = !uiState.isSubmitting,
            modifier = Modifier.fillMaxWidth()
        )

        uiState.errorMessage?.let { message ->
            Text(
                text = message,
                color =
                    MaterialTheme.colorScheme.error
            )
        }

        Button(
            onClick = {
                viewModel.submit(
                    onSuccess = onCompleted
                )
            },
            enabled = !uiState.isSubmitting,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (uiState.isSubmitting) {
                CircularProgressIndicator()
            } else {
                Text("Continue")
            }
        }
    }
}
