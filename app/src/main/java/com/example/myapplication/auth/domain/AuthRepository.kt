package com.example.myapplication.auth.domain

/**
 * Backend authentication API.
 *
 * TODO(SCRUM-1): implement against the real backend at AuthConfig.API_BASE_URL (HTTPS only).
 *  Until then the app uses [com.example.myapplication.auth.data.FakeAuthRepository].
 */
interface AuthRepository {
    /** The password is only passed through to the server; implementations must never log or persist it. */
    suspend fun signInWithPassword(email: String, password: String, rememberMe: Boolean): AuthResult

    /** Fetches a WebAuthn `PublicKeyCredentialRequestOptions` JSON (with a fresh challenge). */
    suspend fun createPasskeyRequest(): Result<String>

    /** Verifies the WebAuthn assertion JSON returned by Credential Manager. */
    suspend fun signInWithPasskey(assertionResponseJson: String, rememberMe: Boolean): AuthResult

    /** Exchanges a provider ID token. May return [AuthResult.AccountLinkRequired]. */
    suspend fun signInWithSocial(provider: SocialProvider, idToken: String, rememberMe: Boolean): AuthResult

    /** Called after the user agreed to link [provider] to the existing account with the same email. */
    suspend fun linkSocialAccount(provider: SocialProvider, idToken: String, rememberMe: Boolean): AuthResult
}
