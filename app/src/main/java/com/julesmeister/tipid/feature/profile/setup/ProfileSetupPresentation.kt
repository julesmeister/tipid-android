package com.julesmeister.tipid.feature.profile.setup

import java.util.Locale

/**
 * Deterministic presentation rules for the profile setup preview.
 */
object ProfileSetupPresentation {

    private val WHITESPACE = Regex("\\s+")

    fun initials(displayName: String, username: String): String {
        val source = displayName.trim().ifBlank { username.trim() }
        if (source.isEmpty()) {
            return "?"
        }

        val parts = source.split(WHITESPACE).filter { it.isNotBlank() }

        return if (parts.size >= 2) {
            (parts[0].take(1) + parts[1].take(1)).uppercase(Locale.US)
        } else {
            parts[0].take(1).uppercase(Locale.US)
        }
    }

    fun previewName(displayName: String): String =
        displayName.trim().ifBlank { "Your name" }

    fun handle(username: String): String {
        val trimmed = username.trim().lowercase(Locale.US)
        return if (trimmed.isEmpty()) "@username" else "@$trimmed"
    }
}
