package com.julesmeister.tipid

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.core.auth.AuthRepository
import com.julesmeister.tipid.domain.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@HiltViewModel
class AppViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userProfileRepository:
        UserProfileRepository
) : ViewModel() {

    private val mutableUiState =
        MutableStateFlow<AppUiState>(
            AppUiState.Loading
        )

    val uiState: StateFlow<AppUiState> =
        mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.session.collectLatest {
                    session ->
                if (!session.isAuthenticated) {
                    mutableUiState.value =
                        AppUiState.SignedOut
                } else {
                    loadProfile()
                }
            }
        }
    }

    fun refreshProfile() {
        viewModelScope.launch {
            loadProfile()
        }
    }

    fun logout() {
        authRepository.logout()
    }

    private suspend fun loadProfile() {
        mutableUiState.value =
            AppUiState.Loading

        userProfileRepository.me()
            .onSuccess { profile ->
                mutableUiState.value =
                    if (profile == null) {
                        AppUiState.ProfileRequired
                    } else {
                        AppUiState.Ready(profile)
                    }
            }
            .onFailure { throwable ->
                mutableUiState.value =
                    AppUiState.Error(
                        throwable.message
                            ?: "Unable to load your profile."
                    )
            }
    }
}
