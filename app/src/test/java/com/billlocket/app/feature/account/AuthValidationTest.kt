package com.billlocket.app.feature.account

import com.billlocket.app.network.jwtSubject
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidationTest {
    @Test
    fun `username follows a-z0-9_ with 3 to 20 characters`() {
        assertTrue(AuthValidation.isValidUserName("thy_01"))
        assertTrue(AuthValidation.isValidUserName("abc"))
        assertTrue(AuthValidation.isValidUserName("a".repeat(20)))
        assertFalse(AuthValidation.isValidUserName("ab"))
        assertFalse(AuthValidation.isValidUserName("a".repeat(21)))
        assertFalse(AuthValidation.isValidUserName("Thy"))
        assertFalse(AuthValidation.isValidUserName("thy.01"))
        assertFalse(AuthValidation.isValidUserName("thủy"))
    }

    @Test
    fun `password needs 8 chars with upper, lower, digit and symbol`() {
        assertTrue(AuthValidation.isValidPassword("Abcdef1!"))
        assertFalse(AuthValidation.isValidPassword("Abcde1!"))
        assertFalse(AuthValidation.isValidPassword("abcdef1!"))
        assertFalse(AuthValidation.isValidPassword("ABCDEF1!"))
        assertFalse(AuthValidation.isValidPassword("Abcdefg!"))
        assertFalse(AuthValidation.isValidPassword("Abcdefg1"))
    }

    @Test
    fun `register collects every field error`() {
        val errors = AuthValidation.validateRegister("bad", "short", "other", "X", " ")
        assertEquals(
            setOf(AuthFieldError.EMAIL, AuthFieldError.PASSWORD, AuthFieldError.PASSWORD_MISMATCH, AuthFieldError.USER_NAME, AuthFieldError.DISPLAY_NAME),
            errors,
        )
        assertTrue(AuthValidation.validateRegister("a@x.com", "Abcdef1!", "Abcdef1!", "thy_01", "Thy").isEmpty())
    }

    @Test
    fun `jwt subject is read from the payload`() {
        val payload = Base64.getUrlEncoder().withoutPadding().encodeToString("""{"sub":"5f0c-ab","email":"a@x.com"}""".toByteArray())
        assertEquals("5f0c-ab", jwtSubject("h.$payload.s"))
        assertEquals(null, jwtSubject("not-a-jwt"))
    }
}
