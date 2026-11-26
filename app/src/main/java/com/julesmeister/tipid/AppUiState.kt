package com.julesmeister.tipid

import com.julesmeister.tipid.domain.model.UserProfile

sealed interface AppUiState {

    data object Loading : AppUiState

    data object SignedOut : AppUiState

    data object ProfileRequired : AppUiState

    data class Ready(
        val profile: UserProfile
    ) : AppUiState

    data class Error(
        val message: String
    ) : AppUiState
}
