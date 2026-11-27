package com.julesmeister.tipid.feature.auth

enum class AuthMode {
    SIGN_IN,
    SIGN_UP,
    VERIFY,
    FORGOT,
    RESET
}

object AuthValidation {

    private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    fun isValidEmail(email: String): Boolean = EMAIL.matches(email.trim())

    fun isValidCode(code: String): Boolean = code.length == 6 && code.all { it.isDigit() }

    /* Mirrors the default Cognito password policy. */
    fun passwordProblem(password: String): String? =
        when {
            password.length < 8 -> "Password must be at least 8 characters."
            password.none { it.isUpperCase() } -> "Add at least one uppercase letter."
            password.none { it.isLowerCase() } -> "Add at least one lowercase letter."
            password.none { it.isDigit() } -> "Add at least one number."
            password.none { !it.isLetterOrDigit() && !it.isWhitespace() } -> "Add at least one symbol."
            else -> null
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
