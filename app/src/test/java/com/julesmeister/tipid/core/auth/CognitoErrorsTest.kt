package com.julesmeister.tipid.core.auth

import org.junit.Assert.assertEquals
import org.junit.Test

class CognitoErrorsTest {

    @Test
    fun knownErrorsUseFriendlyMessages() {
        assertEquals(
            "Incorrect email or password.",
            CognitoErrors.message("NotAuthorizedException", "Incorrect username or password.")
        )
        assertEquals(
            "An account with this email already exists.",
            CognitoErrors.message("UsernameExistsException", null)
        )
        assertEquals("That code is incorrect.", CognitoErrors.message("CodeMismatchException", null))
    }

    @Test
    fun passwordPolicyErrorsKeepCognitoDetail() {
        assertEquals(
            "Password must have symbol characters",
            CognitoErrors.message("InvalidPasswordException", "Password must have symbol characters")
        )
    }

    @Test
    fun unknownErrorsFallBack() {
        assertEquals("Custom detail", CognitoErrors.message("SomethingNew", "Custom detail"))
        assertEquals(
            "Something went wrong. Please try again.",
            CognitoErrors.message("SomethingNew", "")
        )
    }
}
