package com.example.myapplication.auth

import kotlinx.coroutines.delay

/** Starts an OAuth/OIDC flow with a third-party provider and returns its ID token. */
interface SocialSignInClient {
    suspend fun signIn(provider: SocialProvider): SocialSignInResult
}

/**
 * Placeholder until the real providers are integrated. Returns fake ID tokens understood by
 * [FakeAuthRepository]: Google maps to the existing test account (link confirmation path), Apple maps
 * to a new account (direct success path).
 *
 * TODO(SCRUM-1): Google — Credential Manager + `GetSignInWithGoogleOption` (googleid library).
 * TODO(SCRUM-1): Apple — OAuth/OIDC authorization-code flow (PKCE) in a Custom Tab with an app-link
 *  redirect; there is no native Apple SDK on Android.
 */
class StubSocialSignInClient : SocialSignInClient {
    override suspend fun signIn(provider: SocialProvider): SocialSignInResult {
        delay(300)
        return when (provider) {
            SocialProvider.Google -> SocialSignInResult.Success(FakeAuthRepository.FAKE_GOOGLE_ID_TOKEN, null)
            SocialProvider.Apple -> SocialSignInResult.Success(FakeAuthRepository.FAKE_APPLE_ID_TOKEN, null)
        }
    }
}
