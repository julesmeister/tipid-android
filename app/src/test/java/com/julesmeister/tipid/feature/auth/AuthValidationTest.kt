package com.julesmeister.tipid.feature.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidationTest {

    @Test
    fun emailValidation() {
        assertTrue(AuthValidation.isValidEmail("jules@example.com"))
        assertTrue(AuthValidation.isValidEmail("  jules@example.com  "))
        assertFalse(AuthValidation.isValidEmail("jules@"))
        assertFalse(AuthValidation.isValidEmail("not an email"))
    }

    @Test
    fun simplePasswordsAreAccepted() {
        assertNull(AuthValidation.passwordProblem("helloworld"))
        assertNull(AuthValidation.passwordProblem("hello1"))
    }

    @Test
    fun onlyVeryShortPasswordsAreRejected() {
        assertEquals(
            "Password must be at least 6 characters.",
            AuthValidation.passwordProblem("hello")
        )
    }

    @Test
    fun codeMustBeSixDigits() {
        assertTrue(AuthValidation.isValidCode("123456"))
        assertFalse(AuthValidation.isValidCode("12345"))
        assertFalse(AuthValidation.isValidCode("12a456"))
    }

    @Test
    fun validateByMode() {
        assertEquals(
            "Enter a valid email address.",
            AuthValidation.validate(AuthMode.SIGN_IN, "bad", "x", "", "", "")
        )
        assertEquals(
            "Enter your password.",
            AuthValidation.validate(AuthMode.SIGN_IN, "a@b.co", "", "", "", "")
        )
        assertEquals(
            "Enter your name.",
            AuthValidation.validate(AuthMode.SIGN_UP, "a@b.co", "helloworld", " ", "", "")
        )
        assertNull(AuthValidation.validate(AuthMode.SIGN_UP, "a@b.co", "helloworld", "Jules", "", ""))
        assertEquals(
            "Enter the 6-digit code.",
            AuthValidation.validate(AuthMode.VERIFY, "a@b.co", "", "", "12", "")
        )
        assertNull(AuthValidation.validate(AuthMode.FORGOT, "a@b.co", "", "", "", ""))
        assertNull(AuthValidation.validate(AuthMode.RESET, "a@b.co", "", "", "123456", "helloworld"))
    }
}
