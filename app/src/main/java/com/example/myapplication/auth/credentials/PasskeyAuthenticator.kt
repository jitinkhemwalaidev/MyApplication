package com.example.myapplication.auth.credentials

import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPublicKeyCredentialOption
import androidx.credentials.PublicKeyCredential
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException

sealed interface PasskeyResult {
    /** WebAuthn assertion JSON to send to the backend for verification. */
    class Success(val assertionResponseJson: String) : PasskeyResult {
        override fun toString() = "PasskeyResult.Success(<redacted>)"
    }
    data object NoCredential : PasskeyResult
    data object Cancelled : PasskeyResult
    data object Failure : PasskeyResult
}

interface PasskeyAuthenticator {
    suspend fun authenticate(requestJson: String): PasskeyResult
}

/** [PasskeyAuthenticator] backed by androidx.credentials Credential Manager. */
class CredentialManagerPasskeyAuthenticator(
    private val activityHolder: CurrentActivityHolder,
) : PasskeyAuthenticator {

    override suspend fun authenticate(requestJson: String): PasskeyResult {
        val activity = activityHolder.current() ?: return PasskeyResult.Failure
        return try {
            // Throws IllegalArgumentException for a malformed/empty request JSON from the backend.
            val request = GetCredentialRequest(listOf(GetPublicKeyCredentialOption(requestJson)))
            val response = CredentialManager.create(activity).getCredential(activity, request)
            when (val credential = response.credential) {
                is PublicKeyCredential -> PasskeyResult.Success(credential.authenticationResponseJson)
                else -> PasskeyResult.Failure
            }
        } catch (e: GetCredentialCancellationException) {
            PasskeyResult.Cancelled
        } catch (e: NoCredentialException) {
            PasskeyResult.NoCredential
        } catch (e: GetCredentialException) {
            PasskeyResult.Failure
        } catch (e: IllegalArgumentException) {
            PasskeyResult.Failure
        }
    }
}
