package com.example.myapplication.auth.data

import com.example.myapplication.auth.AuthConfig
import com.example.myapplication.auth.domain.AuthRepository
import com.example.myapplication.auth.domain.AuthResult
import com.example.myapplication.auth.domain.AuthTokens
import com.example.myapplication.auth.domain.SocialProvider
import kotlinx.coroutines.delay
import java.util.UUID

/**
 * Deterministic stand-in for the real backend (there is none yet).
 *
 * Password sign-in (after a short simulated network delay):
 *  - [DEMO_EMAIL] + [DEMO_PASSWORD]          -> success
 *  - [NETWORK_ERROR_EMAIL] (any password)    -> network error
 *  - [SERVER_ERROR_EMAIL] (any password)     -> server error
 *  - anything else                           -> invalid credentials
 *
 * Passkey: always issues a request for [AuthConfig.PASSKEY_RP_ID]; any assertion that Credential
 * Manager returns is accepted.
 *
 * Social: if the provider's email equals [DEMO_EMAIL] the fake reports that an account already
 * exists ([AuthResult.AccountLinkRequired]); otherwise success. Linking always succeeds.
 *
 * TODO(SCRUM-1): replace with a real HTTPS implementation of [AuthRepository].
 */
class FakeAuthRepository(
    private val networkDelayMillis: Long = DEFAULT_DELAY_MILLIS,
) : AuthRepository {

    override suspend fun signInWithPassword(
        email: String,
        password: String,
        rememberMe: Boolean,
    ): AuthResult {
        delay(networkDelayMillis)
        val normalized = email.trim().lowercase()
        return when {
            normalized == NETWORK_ERROR_EMAIL -> AuthResult.NetworkError
            normalized == SERVER_ERROR_EMAIL -> AuthResult.ServerError
            normalized == DEMO_EMAIL && password == DEMO_PASSWORD -> AuthResult.Success(newTokens())
            else -> AuthResult.InvalidCredentials
        }
    }

    override suspend fun createPasskeyRequest(): Result<String> {
        delay(networkDelayMillis / 2)
        // Hex chars are valid base64url; a real backend issues a cryptographically random challenge.
        val challenge = UUID.randomUUID().toString().replace("-", "")
        return Result.success(
            """{"challenge":"$challenge","rpId":"${AuthConfig.PASSKEY_RP_ID}",""" +
                """"allowCredentials":[],"timeout":60000,"userVerification":"required"}"""
        )
    }

    override suspend fun signInWithPasskey(assertionResponseJson: String, rememberMe: Boolean): AuthResult {
        delay(networkDelayMillis)
        return AuthResult.Success(newTokens())
    }

    override suspend fun signInWithSocial(
        provider: SocialProvider,
        idToken: String,
        rememberMe: Boolean,
    ): AuthResult {
        delay(networkDelayMillis)
        // A real backend would read the email from the verified ID token; the fake encodes it as
        // "fake-id-token:<email>" (see AppleWebOAuthSignInProvider).
        val email = idToken.substringAfter("fake-id-token:", missingDelimiterValue = "")
        return if (email.equals(DEMO_EMAIL, ignoreCase = true)) {
            AuthResult.AccountLinkRequired(email)
        } else {
            AuthResult.Success(newTokens())
        }
    }

    override suspend fun linkSocialAccount(
        provider: SocialProvider,
        idToken: String,
        rememberMe: Boolean,
    ): AuthResult {
        delay(networkDelayMillis)
        return AuthResult.Success(newTokens())
    }

    private fun newTokens() = AuthTokens(
        accessToken = "fake-access-${UUID.randomUUID()}",
        refreshToken = "fake-refresh-${UUID.randomUUID()}",
    )

    companion object {
        const val DEFAULT_DELAY_MILLIS = 1_200L
        const val DEMO_EMAIL = "demo@example.com"
        const val DEMO_PASSWORD = "Password123!"
        const val NETWORK_ERROR_EMAIL = "network-error@example.com"
        const val SERVER_ERROR_EMAIL = "server-error@example.com"
    }
}
