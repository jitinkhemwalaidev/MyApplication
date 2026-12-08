package com.example.myapplication.auth

import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * In-memory stand-in for the auth API until the backend exists.
 *
 * - [TEST_EMAIL] / [TEST_PASSWORD] logs in successfully.
 * - [NETWORK_ERROR_EMAIL] simulates a network failure, [SERVER_ERROR_EMAIL] a server failure.
 * - Any other credentials → [AuthResult.InvalidCredentials].
 * - Social sign-in whose email equals [TEST_EMAIL] requires link confirmation.
 *
 * TODO(SCRUM-1): Replace with a real HTTPS implementation of [AuthRepository].
 */
class FakeAuthRepository(
    private val latency: Duration = 1_200.milliseconds,
    private val clock: () -> Long = System::currentTimeMillis,
) : AuthRepository {

    override suspend fun loginWithPassword(
        email: String,
        password: String,
        sessionDuration: Duration,
    ): AuthResult {
        delay(latency)
        return when {
            email.equals(NETWORK_ERROR_EMAIL, ignoreCase = true) -> AuthResult.NetworkError
            email.equals(SERVER_ERROR_EMAIL, ignoreCase = true) -> AuthResult.ServerError
            email.equals(TEST_EMAIL, ignoreCase = true) && password == TEST_PASSWORD ->
                AuthResult.Success(newSession(sessionDuration))
            else -> AuthResult.InvalidCredentials
        }
    }

    override suspend fun loginWithPasskey(
        authenticationResponseJson: String,
        sessionDuration: Duration,
    ): AuthResult {
        delay(latency)
        // TODO(SCRUM-1): POST the assertion to the real API for WebAuthn verification.
        return AuthResult.Success(newSession(sessionDuration))
    }

    override suspend fun loginWithSocial(
        provider: SocialProvider,
        idToken: String,
        sessionDuration: Duration,
        linkConfirmed: Boolean,
    ): AuthResult {
        delay(latency)
        // TODO(SCRUM-1): Send the ID token to the real API; the server verifies it and decides on linking.
        val email = FAKE_SOCIAL_EMAILS[idToken]
        if (email != null && email.equals(TEST_EMAIL, ignoreCase = true) && !linkConfirmed) {
            return AuthResult.LinkRequired(provider, email)
        }
        return AuthResult.Success(newSession(sessionDuration))
    }

    private fun newSession(duration: Duration): AuthSession {
        val now = clock()
        return AuthSession(
            accessToken = "fake-access-${UUID.randomUUID()}",
            refreshToken = "fake-refresh-${UUID.randomUUID()}",
            issuedAtMillis = now,
            expiresAtMillis = now + duration.inWholeMilliseconds,
        )
    }

    companion object {
        const val TEST_EMAIL = "test@example.com"
        const val TEST_PASSWORD = "Password123!"
        const val NETWORK_ERROR_EMAIL = "network@example.com"
        const val SERVER_ERROR_EMAIL = "server@example.com"

        const val FAKE_GOOGLE_ID_TOKEN = "fake-google-id-token"
        const val FAKE_APPLE_ID_TOKEN = "fake-apple-id-token"

        /** Fake provider tokens → email claim. Google maps to the existing password account. */
        private val FAKE_SOCIAL_EMAILS = mapOf(
            FAKE_GOOGLE_ID_TOKEN to TEST_EMAIL,
            FAKE_APPLE_ID_TOKEN to "relay@privaterelay.appleid.com",
        )
    }
}
