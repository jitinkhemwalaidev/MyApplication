package com.example.myapplication.auth

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class EmailValidatorTest {
    @Test
    fun `accepts common addresses`() {
        listOf("name@example.com", "first.last+tag@sub.example.co.uk", "  a@b.io ").forEach {
            assertTrue(it, EmailValidator.isValid(it))
        }
    }

    @Test
    fun `rejects malformed addresses`() {
        listOf("", "name", "name@", "@example.com", "name@example", "name@exa mple.com", "name@@example.com")
            .forEach { assertFalse(it, EmailValidator.isValid(it)) }
    }
}

class AuthConfigTest {
    @Test
    fun `placeholder defaults match the ticket`() {
        assertEquals(30.days, SessionConfig().durationFor(rememberMe = true))
        assertEquals(12.hours, SessionConfig().durationFor(rememberMe = false))
        assertEquals(5, LockoutConfig().maxFailedAttempts)
        assertEquals(5.minutes, LockoutConfig().lockoutDuration)
        assertTrue(AuthUrls.SIGN_UP_URL.startsWith("https://"))
    }
}

class FakeAuthRepositoryTest {
    private val repo = FakeAuthRepository(clock = { 1_000L })

    @Test
    fun `test account logs in with the requested session length`() = runTest {
        val result = repo.loginWithPassword(FakeAuthRepository.TEST_EMAIL, FakeAuthRepository.TEST_PASSWORD, 12.hours)
        assertTrue(result is AuthResult.Success)
        assertEquals(12.hours, (result as AuthResult.Success).session.duration)
    }

    @Test
    fun `wrong password is invalid credentials`() = runTest {
        assertEquals(
            AuthResult.InvalidCredentials,
            repo.loginWithPassword(FakeAuthRepository.TEST_EMAIL, "nope", 12.hours),
        )
    }

    @Test
    fun `simulated errors`() = runTest {
        assertEquals(AuthResult.NetworkError, repo.loginWithPassword(FakeAuthRepository.NETWORK_ERROR_EMAIL, "x", 12.hours))
        assertEquals(AuthResult.ServerError, repo.loginWithPassword(FakeAuthRepository.SERVER_ERROR_EMAIL, "x", 12.hours))
    }

    @Test
    fun `google account matching the password account requires link confirmation`() = runTest {
        val first = repo.loginWithSocial(SocialProvider.Google, FakeAuthRepository.FAKE_GOOGLE_ID_TOKEN, 12.hours, false)
        assertEquals(AuthResult.LinkRequired(SocialProvider.Google, FakeAuthRepository.TEST_EMAIL), first)
        val confirmed = repo.loginWithSocial(SocialProvider.Google, FakeAuthRepository.FAKE_GOOGLE_ID_TOKEN, 12.hours, true)
        assertTrue(confirmed is AuthResult.Success)
    }

    @Test
    fun `session toString redacts tokens`() {
        val session = AuthSession("secret-access", "secret-refresh", 0, 1)
        assertFalse(session.toString().contains("secret"))
    }
}
