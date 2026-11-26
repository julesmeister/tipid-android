package com.julesmeister.tipid.feature.profile.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.domain.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CompleteProfileUiState(
    val username: String = "",
    val displayName: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class CompleteProfileViewModel @Inject constructor(
    private val repository:
        UserProfileRepository
) : ViewModel() {

    private val mutableUiState =
        MutableStateFlow(
            CompleteProfileUiState()
        )

    val uiState:
        StateFlow<CompleteProfileUiState> =
        mutableUiState.asStateFlow()

    fun onUsernameChanged(
        value: String
    ) {
        mutableUiState.value =
            mutableUiState.value.copy(
                username = value,
                errorMessage = null
            )
    }

    fun onDisplayNameChanged(
        value: String
    ) {
        mutableUiState.value =
            mutableUiState.value.copy(
                displayName = value,
                errorMessage = null
            )
    }

    fun submit(
        onSuccess: () -> Unit
    ) {
        val state = mutableUiState.value
        val username = state.username.trim()
        val displayName =
            state.displayName.trim()

        if (
            !username.matches(
                Regex(
                    "^[A-Za-z0-9_]{3,30}$"
                )
            )
        ) {
            mutableUiState.value =
                state.copy(
                    errorMessage =
                        "Username must be 3-30 characters " +
                            "using letters, numbers, or underscores."
                )

            return
        }

        if (
            displayName.isBlank() ||
            displayName.length > 80
        ) {
            mutableUiState.value =
                state.copy(
                    errorMessage =
                        "Display name is required " +
                            "and must be 80 characters or fewer."
                )

            return
        }

        mutableUiState.value =
            state.copy(
                isSubmitting = true,
                errorMessage = null
            )

        viewModelScope.launch {
            repository.completeProfile(
                username = username,
                displayName = displayName
            ).onSuccess {
                mutableUiState.value =
                    mutableUiState.value.copy(
                        isSubmitting = false
                    )

                onSuccess()
            }.onFailure { throwable ->
                mutableUiState.value =
                    mutableUiState.value.copy(
                        isSubmitting = false,
                        errorMessage =
                            throwable.message
                                ?: "Unable to complete profile."
                    )
            }
        }
    }
}
