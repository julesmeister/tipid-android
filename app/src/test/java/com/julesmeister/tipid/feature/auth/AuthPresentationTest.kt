package com.julesmeister.tipid.feature.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthPresentationTest {

    @Test
    fun everyModeHasSpecificPrimaryCopy() {
        assertEquals(
            "Sign in",
            AuthPresentation.copy(AuthMode.SIGN_IN).primaryAction
        )
        assertEquals(
            "Create account",
            AuthPresentation.copy(AuthMode.SIGN_UP).primaryAction
        )
        assertEquals(
            "Verify email",
            AuthPresentation.copy(AuthMode.VERIFY).primaryAction
        )
        assertEquals(
            "Send reset code",
            AuthPresentation.copy(AuthMode.FORGOT).primaryAction
        )
        assertEquals(
            "Update password",
            AuthPresentation.copy(AuthMode.RESET).primaryAction
        )
    }

    @Test
    fun selectorOnlyAppearsForEntryModes() {
        assertTrue(AuthPresentation.showsModeSelector(AuthMode.SIGN_IN))
        assertTrue(AuthPresentation.showsModeSelector(AuthMode.SIGN_UP))
        assertFalse(AuthPresentation.showsModeSelector(AuthMode.VERIFY))
        assertFalse(AuthPresentation.showsModeSelector(AuthMode.FORGOT))
        assertFalse(AuthPresentation.showsModeSelector(AuthMode.RESET))
    }

    @Test
    fun backActionIsAvailableForSecondaryFlows() {
        assertFalse(AuthPresentation.showsBackAction(AuthMode.SIGN_IN))
        assertTrue(AuthPresentation.showsBackAction(AuthMode.SIGN_UP))
        assertTrue(AuthPresentation.showsBackAction(AuthMode.VERIFY))
        assertTrue(AuthPresentation.showsBackAction(AuthMode.FORGOT))
        assertTrue(AuthPresentation.showsBackAction(AuthMode.RESET))
    }

    @Test
    fun emailObfuscationKeepsDomainReadable() {
        assertEquals(
            "j\u2022\u2022\u2022\u2022\u2022@example.com",
            AuthPresentation.obfuscatedEmail("julesmeister@example.com")
        )
        assertEquals(
            "a@b.co",
            AuthPresentation.obfuscatedEmail("a@b.co")
        )
    }
}
