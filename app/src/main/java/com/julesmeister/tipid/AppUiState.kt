package com.julesmeister.tipid

import com.julesmeister.tipid.domain.model.UserProfile

sealed interface AppUiState {

    data object Loading : AppUiState

    /* Not signed in: tabs are browsable with limited functions. */
    data object Guest : AppUiState

    data object ProfileRequired : AppUiState

    data class Ready(
        val profile: UserProfile
    ) : AppUiState

    /* Signed in, but the profile could not be loaded (for example offline). */
    data class Error(
        val message: String
    ) : AppUiState
}
