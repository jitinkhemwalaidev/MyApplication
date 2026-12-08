package com.example.myapplication.auth.credentials

import com.example.myapplication.auth.domain.SocialProvider

sealed interface SocialSignInResult {
    /** Provider ID token, to be exchanged with our backend. */
    class Success(val idToken: String) : SocialSignInResult {
        override fun toString() = "SocialSignInResult.Success(<redacted>)"
    }
    data object Cancelled : SocialSignInResult
    data object Failure : SocialSignInResult
}

/** A third-party identity provider (Google, Apple, ...). */
interface SocialSignInProvider {
    val provider: SocialProvider
    suspend fun signIn(): SocialSignInResult
}
