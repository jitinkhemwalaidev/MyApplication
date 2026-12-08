package com.example.myapplication.auth

import com.example.myapplication.auth.data.FakeAuthRepository
import com.example.myapplication.auth.domain.AuthResult
import com.example.myapplication.auth.domain.SocialProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class AuthConfigAndFakeRepositoryTest {

    @Test
    fun `urls are https only`() {
        assertTrue(AuthConfig.API_BASE_URL.startsWith("https://"))
        assertTrue(AuthConfig.REGISTRATION_URL.startsWith("https://"))
    }

    @Test
    fun `placeholder policy values`() {
        assertEquals(30.days, AuthConfig.REMEMBER_ME_SESSION)
        assertEquals(12.hours, AuthConfig.STANDARD_SESSION)
        assertEquals(5, AuthConfig.LOCKOUT_MAX_FAILED_ATTEMPTS)
        assertEquals(5.minutes, AuthConfig.LOCKOUT_DURATION)
    }

    @Test
    fun `fake repository is deterministic`() = runTest {
        val repo = FakeAuthRepository(networkDelayMillis = 10)
        assertTrue(
            repo.signInWithPassword(FakeAuthRepository.DEMO_EMAIL, FakeAuthRepository.DEMO_PASSWORD, false)
                is AuthResult.Success
        )
        assertEquals(
            AuthResult.InvalidCredentials,
            repo.signInWithPassword(FakeAuthRepository.DEMO_EMAIL, "wrong", false),
        )
        assertEquals(
            AuthResult.InvalidCredentials,
            repo.signInWithPassword("other@example.com", FakeAuthRepository.DEMO_PASSWORD, false),
        )
        assertEquals(
            AuthResult.NetworkError,
            repo.signInWithPassword(FakeAuthRepository.NETWORK_ERROR_EMAIL, "x", false),
        )
        assertEquals(
            AuthResult.ServerError,
            repo.signInWithPassword(FakeAuthRepository.SERVER_ERROR_EMAIL, "x", false),
        )
        assertEquals(
            AuthResult.AccountLinkRequired(FakeAuthRepository.DEMO_EMAIL),
            repo.signInWithSocial(SocialProvider.APPLE, "fake-id-token:${FakeAuthRepository.DEMO_EMAIL}", false),
        )
    }
}
