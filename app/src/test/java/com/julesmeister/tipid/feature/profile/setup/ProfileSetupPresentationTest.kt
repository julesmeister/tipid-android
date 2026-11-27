package com.julesmeister.tipid.feature.profile.setup

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileSetupPresentationTest {

    @Test
    fun initialsUseFirstTwoWordsOfDisplayName() {
        assertEquals("JL", ProfileSetupPresentation.initials("Jules Lee", ""))
        assertEquals("J", ProfileSetupPresentation.initials("Jules", ""))
        assertEquals("JL", ProfileSetupPresentation.initials("  jules   leslie lee ", ""))
    }

    @Test
    fun initialsFallBackToUsernameThenPlaceholder() {
        assertEquals("J", ProfileSetupPresentation.initials("", "julesmeister"))
        assertEquals("?", ProfileSetupPresentation.initials(" ", " "))
    }

    @Test
    fun previewNameHasFriendlyFallback() {
        assertEquals("Your name", ProfileSetupPresentation.previewName("  "))
        assertEquals("Jules", ProfileSetupPresentation.previewName(" Jules "))
    }

    @Test
    fun handleIsLowercaseWithAtSign() {
        assertEquals("@username", ProfileSetupPresentation.handle(""))
        assertEquals("@julesmeister", ProfileSetupPresentation.handle(" JulesMeister "))
    }
}
