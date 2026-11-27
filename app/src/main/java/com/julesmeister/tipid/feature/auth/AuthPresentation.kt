package com.julesmeister.tipid.feature.auth

data class AuthPageCopy(
    val eyebrow: String,
    val title: String,
    val subtitle: String,
    val primaryAction: String
)

object AuthPresentation {

    fun copy(mode: AuthMode): AuthPageCopy =
        when (mode) {
            AuthMode.SIGN_IN -> AuthPageCopy(
                eyebrow = "Welcome back",
                title = "Sign in to Tipid",
                subtitle = "Keep your pantry, shopping list, and meal plans together.",
                primaryAction = "Sign in"
            )

            AuthMode.SIGN_UP -> AuthPageCopy(
                eyebrow = "New account",
                title = "Make food go further",
                subtitle = "Create an account to sync your pantry and save your plans.",
                primaryAction = "Create account"
            )

            AuthMode.VERIFY -> AuthPageCopy(
                eyebrow = "Almost there",
                title = "Check your email",
                subtitle = "Enter the 6-digit verification code sent by Amazon Cognito.",
                primaryAction = "Verify email"
            )

            AuthMode.FORGOT -> AuthPageCopy(
                eyebrow = "Account recovery",
                title = "Reset your password",
                subtitle = "Enter your email and Tipid will request a reset code.",
                primaryAction = "Send reset code"
            )

            AuthMode.RESET -> AuthPageCopy(
                eyebrow = "Choose a password",
                title = "Create a new password",
                subtitle = "Enter the code from your email and choose a secure password.",
                primaryAction = "Update password"
            )
        }

    fun showsModeSelector(mode: AuthMode): Boolean =
        mode == AuthMode.SIGN_IN || mode == AuthMode.SIGN_UP

    fun showsBackAction(mode: AuthMode): Boolean =
        mode != AuthMode.SIGN_IN

    fun obfuscatedEmail(email: String): String {
        val trimmed = email.trim()
        val separator = trimmed.indexOf('@')

        if (separator <= 1 || separator == trimmed.lastIndex) {
            return trimmed
        }

        val local = trimmed.substring(0, separator)
        val domain = trimmed.substring(separator)

        return local.first() +
            "\u2022".repeat((local.length - 1).coerceAtMost(5)) +
            domain
    }
}
