package com.julesmeister.tipid.feature.auth

enum class AuthMode {
    SIGN_IN,
    SIGN_UP,
    VERIFY,
    FORGOT,
    RESET
}

object AuthValidation {

    /* Cognito's lowest allowed minimum; there are no character-type rules. */
    const val MIN_PASSWORD_LENGTH = 6

    private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    fun isValidEmail(email: String): Boolean = EMAIL.matches(email.trim())

    fun isValidCode(code: String): Boolean = code.length == 6 && code.all { it.isDigit() }

    fun passwordProblem(password: String): String? =
        if (password.length < MIN_PASSWORD_LENGTH) {
            "Password must be at least $MIN_PASSWORD_LENGTH characters."
        } else {
            null
        }

    fun validate(
        mode: AuthMode,
        email: String,
        password: String,
        displayName: String,
        code: String,
        newPassword: String
    ): String? {
        if (!isValidEmail(email)) {
            return "Enter a valid email address."
        }

        return when (mode) {
            AuthMode.SIGN_IN -> if (password.isEmpty()) "Enter your password." else null
            AuthMode.SIGN_UP ->
                if (displayName.isBlank()) "Enter your name." else passwordProblem(password)
            AuthMode.VERIFY -> if (!isValidCode(code)) "Enter the 6-digit code." else null
            AuthMode.FORGOT -> null
            AuthMode.RESET ->
                if (!isValidCode(code)) "Enter the 6-digit code." else passwordProblem(newPassword)
        }
    }
}
