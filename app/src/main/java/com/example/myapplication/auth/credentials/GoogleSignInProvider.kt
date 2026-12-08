package com.example.myapplication.auth.credentials

import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.myapplication.auth.AuthConfig
import com.example.myapplication.auth.domain.SocialProvider
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/** Google sign-in via Credential Manager + [GetGoogleIdOption]. */
class CredentialManagerGoogleSignInProvider(
    private val activityHolder: CurrentActivityHolder,
    private val serverClientId: String = AuthConfig.GOOGLE_SERVER_CLIENT_ID,
) : SocialSignInProvider {

    override val provider = SocialProvider.GOOGLE

    override suspend fun signIn(): SocialSignInResult {
        // TODO(SCRUM-1): set the real OAuth web client id in AuthConfig.GOOGLE_SERVER_CLIENT_ID.
        if (serverClientId.startsWith("REPLACE_ME")) return SocialSignInResult.Failure
        val activity = activityHolder.current() ?: return SocialSignInResult.Failure

        val option = GetGoogleIdOption.Builder()
            .setServerClientId(serverClientId)
            .setFilterByAuthorizedAccounts(false)
            .build()
        return try {
            val response = CredentialManager.create(activity)
                .getCredential(activity, GetCredentialRequest(listOf(option)))
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                SocialSignInResult.Success(GoogleIdTokenCredential.createFrom(credential.data).idToken)
            } else {
                SocialSignInResult.Failure
            }
        } catch (e: GetCredentialCancellationException) {
            SocialSignInResult.Cancelled
        } catch (e: GetCredentialException) {
            SocialSignInResult.Failure
        } catch (e: GoogleIdTokenParsingException) {
            SocialSignInResult.Failure
        }
    }
}
