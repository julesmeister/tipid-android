package com.julesmeister.tipid
import kotlinx.coroutines.flow.collect
import com.julesmeister.tipid.data.sync.PurchaseSyncScheduler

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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@HiltViewModel
class AppViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userProfileRepository: UserProfileRepository,
    private val purchaseSyncScheduler: PurchaseSyncScheduler
) : ViewModel() {

    private val mutableUiState = MutableStateFlow<AppUiState>(AppUiState.Loading)

    val uiState: StateFlow<AppUiState> = mutableUiState.asStateFlow()

    init {
        purchaseSyncScheduler.scheduleRecovery()
        viewModelScope.launch {
            authRepository.session.map { purchaseSyncScheduler.ownerOf(it.accessToken) }
                .distinctUntilChanged().collect { owner ->
                    if (owner != null) purchaseSyncScheduler.kick()
                }
        }
        viewModelScope.launch {
            authRepository.session
                .map { it.isAuthenticated }
                .distinctUntilChanged()
                .collectLatest { isAuthenticated ->
                    if (isAuthenticated) {
                        loadProfile()
                    } else {
                        mutableUiState.value = AppUiState.Guest
                    }
                }
        }
    }

    fun refreshProfile() {
        viewModelScope.launch {
            loadProfile()
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
        }
    }

    private suspend fun loadProfile() {
        mutableUiState.value = AppUiState.Loading

        userProfileRepository.me()
            .onSuccess { profile ->
                mutableUiState.value =
                    if (profile == null) AppUiState.ProfileRequired else AppUiState.Ready(profile)
            }
            .onFailure { error ->
                mutableUiState.value =
                    if (!authRepository.session.value.isAuthenticated) {
                        AppUiState.Guest
                    } else {
                        AppUiState.Error(error.message ?: "Unable to load your profile.")
                    }
            }
    }
}
