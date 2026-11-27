package com.julesmeister.tipid.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.core.auth.AuthRepository
import com.julesmeister.tipid.core.auth.CognitoException
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val email: String = "",
    val password: String = "",
    val displayName: String = "",
    val code: String = "",
    val newPassword: String = "",
    val isBusy: Boolean = false,
    val error: String? = null,
    val info: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(AuthUiState())

    val uiState: StateFlow<AuthUiState> = mutableUiState.asStateFlow()

    fun onEmailChange(value: String) {
        update { copy(email = value, error = null) }
    }

    fun onPasswordChange(value: String) {
        update { copy(password = value, error = null) }
    }

    fun onDisplayNameChange(value: String) {
        update { copy(displayName = value, error = null) }
    }

    fun onCodeChange(value: String) {
        update { copy(code = value.filter { it.isDigit() }.take(6), error = null) }
    }

    fun onNewPasswordChange(value: String) {
        update { copy(newPassword = value, error = null) }
    }

    fun switchMode(mode: AuthMode) {
        update { copy(mode = mode, error = null, info = null, code = "", newPassword = "") }
    }

    /* Returns true when the back action was handled inside the auth flow. */
    fun goBack(): Boolean {
        if (mutableUiState.value.mode == AuthMode.SIGN_IN) {
            return false
        }
        switchMode(AuthMode.SIGN_IN)
        return true
    }

    fun submit() {
        val state = mutableUiState.value
        if (state.isBusy) {
            return
        }

        val problem = AuthValidation.validate(
            mode = state.mode,
            email = state.email,
            password = state.password,
            displayName = state.displayName,
            code = state.code,
            newPassword = state.newPassword
        )

        if (problem != null) {
            update { copy(error = problem) }
            return
        }

        update { copy(isBusy = true, error = null, info = null) }

        val email = state.email.trim()

        viewModelScope.launch {
            when (state.mode) {
                AuthMode.SIGN_IN -> {
                    authRepository.signIn(email, state.password)
                        .onSuccess { update { AuthUiState() } }
                        .onFailure { error ->
                            if ((error as? CognitoException)?.code == "UserNotConfirmedException") {
                                authRepository.resendCode(email)
                                update {
                                    copy(
                                        isBusy = false,
                                        mode = AuthMode.VERIFY,
                                        info = "Enter the code we emailed to $email to finish setting up."
                                    )
                                }
                            } else {
                                fail(error)
                            }
                        }
                }

                AuthMode.SIGN_UP -> {
                    authRepository.signUp(email, state.password, state.displayName.trim())
                        .onSuccess {
                            update {
                                copy(
                                    isBusy = false,
                                    mode = AuthMode.VERIFY,
                                    info = "We sent a 6-digit code to $email."
                                )
                            }
                        }
                        .onFailure { fail(it) }
                }

                AuthMode.VERIFY -> {
                    authRepository.confirmSignUp(email, state.code)
                        .onSuccess {
                            if (state.password.isNotEmpty()) {
                                authRepository.signIn(email, state.password)
                                    .onSuccess { update { AuthUiState() } }
                                    .onFailure { signInAfterVerification() }
                            } else {
                                signInAfterVerification()
                            }
                        }
                        .onFailure { fail(it) }
                }

                AuthMode.FORGOT -> {
                    authRepository.requestPasswordReset(email)
                        .onSuccess {
                            update {
                                copy(
                                    isBusy = false,
                                    mode = AuthMode.RESET,
                                    info = "If an account exists for $email, we sent a reset code."
                                )
                            }
                        }
                        .onFailure { fail(it) }
                }

                AuthMode.RESET -> {
                    authRepository.confirmPasswordReset(email, state.code, state.newPassword)
                        .onSuccess {
                            update {
                                copy(
                                    isBusy = false,
                                    mode = AuthMode.SIGN_IN,
                                    password = "",
                                    code = "",
                                    newPassword = "",
                                    info = "Password updated. Sign in with your new password."
                                )
                            }
                        }
                        .onFailure { fail(it) }
                }
            }
        }
    }

    fun resendCode() {
        val email = mutableUiState.value.email.trim()
        if (!AuthValidation.isValidEmail(email)) {
            update { copy(error = "Enter a valid email address.") }
            return
        }
        viewModelScope.launch {
            authRepository.resendCode(email)
                .onSuccess { update { copy(info = "We sent a new code to $email.", error = null) } }
                .onFailure { fail(it) }
        }
    }

    fun resendResetCode() {
        val email = mutableUiState.value.email.trim()
        if (!AuthValidation.isValidEmail(email)) {
            update { copy(error = "Enter a valid email address.") }
            return
        }
        viewModelScope.launch {
            authRepository.requestPasswordReset(email)
                .onSuccess { update { copy(info = "We sent a new reset code to $email.", error = null) } }
                .onFailure { fail(it) }
        }
    }

    private fun signInAfterVerification() {
        update {
            copy(
                isBusy = false,
                mode = AuthMode.SIGN_IN,
                password = "",
                code = "",
                info = "Email verified. Sign in to continue."
            )
        }
    }

    private fun fail(error: Throwable) {
        update { copy(isBusy = false, error = error.message ?: "Something went wrong.") }
    }

    private inline fun update(transform: AuthUiState.() -> AuthUiState) {
        mutableUiState.value = mutableUiState.value.transform()
    }
}
