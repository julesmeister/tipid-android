package com.julesmeister.tipid.feature.profile

import com.julesmeister.tipid.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Test

class ProfilePresentationTest {

    private fun profile(email: String?) = UserProfile(
        id = "user-1",
        username = "JulesMeister",
        displayName = "Jules",
        email = email
    )

    @Test
    fun accountDetailsAreReadable() {
        val details = ProfilePresentation.accountDetails(profile("jules@example.com"))
        assertEquals(
            listOf("Display name", "Username", "Email"),
            details.map { it.label }
        )
        assertEquals(
            listOf("Jules", "@julesmeister", "jules@example.com"),
            details.map { it.value }
        )
    }

    @Test
    fun missingEmailHasFallback() {
        val details = ProfilePresentation.accountDetails(profile(null))
        assertEquals("Not provided", details.last().value)
    }

    @Test
    fun identitySubtitleCombinesHandleAndEmail() {
        assertEquals(
            "@julesmeister \u00B7 jules@example.com",
            ProfilePresentation.identitySubtitle(profile("jules@example.com"))
        )
        assertEquals("@julesmeister", ProfilePresentation.identitySubtitle(profile(null)))
        assertEquals("Signed in", ProfilePresentation.identitySubtitle(null))
    }

    @Test
    fun artworkSeedIsStablePerUser() {
        assertEquals(
            ProfilePresentation.artworkSeed(profile(null)),
            ProfilePresentation.artworkSeed(profile("other@example.com"))
        )
        assertEquals(0, ProfilePresentation.artworkSeed(null))
    }

    @Test
    fun guestBenefitsAreListed() {
        assertEquals(3, ProfilePresentation.guestBenefits.size)
    }
}
