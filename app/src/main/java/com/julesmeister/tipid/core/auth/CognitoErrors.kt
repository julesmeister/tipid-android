package com.julesmeister.tipid.core.auth

class CognitoException(
    val code: String,
    message: String
) : Exception(message)

object CognitoErrors {

    const val NETWORK_ERROR = "NetworkError"

    private const val DEFAULT_MESSAGE = "Something went wrong. Please try again."

    fun message(code: String, fallback: String?): String =
        when (code) {
            "NotAuthorizedException",
            "UserNotFoundException" -> "Incorrect email or password."
            "UserNotConfirmedException" -> "Please verify your email first."
            "UsernameExistsException" -> "An account with this email already exists."
            "InvalidPasswordException" ->
                fallback?.takeIf { it.isNotBlank() }
                    ?: "Password doesn't meet the requirements."
            "CodeMismatchException" -> "That code is incorrect."
            "ExpiredCodeException" -> "That code has expired. Request a new one."
            "LimitExceededException",
            "TooManyRequestsException",
            "TooManyFailedAttemptsException" -> "Too many attempts. Please wait a moment and try again."
            NETWORK_ERROR -> "Couldn't reach the sign-in service. Check your connection."
            else -> fallback?.takeIf { it.isNotBlank() } ?: DEFAULT_MESSAGE
        }
}
