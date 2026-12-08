package com.example.myapplication.auth

import kotlin.time.Duration

/**
 * Authentication backend. Implementations must never log or persist the password.
 *
 * TODO(SCRUM-1): Implement against the real auth API (HTTPS only) once it exists; [FakeAuthRepository]
 *  is used until then.
 */
interface AuthRepository {
    suspend fun loginWithPassword(email: String, password: String, sessionDuration: Duration): AuthResult

    /** Verifies a passkey assertion obtained from [PasskeyAuthenticator]. */
    suspend fun loginWithPasskey(authenticationResponseJson: String, sessionDuration: Duration): AuthResult

    /**
     * Exchanges a provider ID token for a session. Returns [AuthResult.LinkRequired] if the social
     * email matches an existing password account and [linkConfirmed] is false.
     */
    suspend fun loginWithSocial(
        provider: SocialProvider,
        idToken: String,
        sessionDuration: Duration,
        linkConfirmed: Boolean,
    ): AuthResult
}
