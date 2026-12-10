package com.example.myapplication.auth

import kotlinx.coroutines.delay

/**
 * Shows the native passkey prompt and returns the assertion.
 *
 * Intended implementation: androidx Credential Manager —
 * `CredentialManager.create(activity).getCredential(activity, GetCredentialRequest(listOf(
 * GetPublicKeyCredentialOption(requestJson))))`, mapping `NoCredentialException` → [PasskeyResult.NoPasskey]
 * and `GetCredentialCancellationException` → [PasskeyResult.Cancelled]. Credential Manager needs an
 * Activity context, so the real implementation should be created per-Activity (or receive one).
 */
interface PasskeyAuthenticator {
    suspend fun authenticate(): PasskeyResult
}

/**
 * Placeholder until Credential Manager and a server-issued WebAuthn challenge are available.
 * Always reports that no passkey exists, so the UI exercises the "continue with password" path.
 *
 * TODO(SCRUM-1): Replace with a Credential Manager implementation (add androidx.credentials and
 *  credentials-play-services-auth); fetch `requestJson` (challenge) from the real API.
 */
class StubPasskeyAuthenticator : PasskeyAuthenticator {
    override suspend fun authenticate(): PasskeyResult {
        delay(300)
        return PasskeyResult.NoPasskey
    }
}
