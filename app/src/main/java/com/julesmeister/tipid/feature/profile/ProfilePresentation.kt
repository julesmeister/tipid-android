package com.julesmeister.tipid.feature.profile

import com.julesmeister.tipid.domain.model.UserProfile
import com.julesmeister.tipid.feature.profile.setup.ProfileSetupPresentation

data class ProfileDetail(
    val label: String,
    val value: String
)

data class GuestBenefit(
    val title: String,
    val description: String
)

/**
 * Deterministic presentation rules for the Profile tab.
 */
object ProfilePresentation {

    fun accountDetails(profile: UserProfile): List<ProfileDetail> =
        listOf(
            ProfileDetail("Display name", profile.displayName.trim().ifBlank { "Not set" }),
            ProfileDetail("Username", ProfileSetupPresentation.handle(profile.username)),
            ProfileDetail("Email", profile.email?.trim()?.ifBlank { null } ?: "Not provided")
        )

    fun identitySubtitle(profile: UserProfile?): String {
        if (profile == null) {
            return "Signed in"
        }
        val email = profile.email?.trim().orEmpty()
        val handle = ProfileSetupPresentation.handle(profile.username)
        return if (email.isEmpty()) handle else "$handle \u00B7 $email"
    }

    fun artworkSeed(profile: UserProfile?): Int =
        profile?.username?.lowercase()?.hashCode() ?: 0

    val guestBenefits: List<GuestBenefit> =
        listOf(
            GuestBenefit("Save your profile", "Choose how you appear across Tipid."),
            GuestBenefit("Keep your pantry", "Your ingredients stay tied to your account."),
            GuestBenefit("Plan meals", "Schedule meals and build shopping lists.")
        )
}
