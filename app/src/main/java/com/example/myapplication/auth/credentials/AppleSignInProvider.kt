package com.example.myapplication.auth.credentials

import com.example.myapplication.auth.data.FakeAuthRepository
import com.example.myapplication.auth.domain.SocialProvider
import kotlinx.coroutines.delay

/**
 * STUB for "Sign in with Apple" via web OAuth (Apple has no native Android SDK).
 *
 * TODO(SCRUM-1): implement the real flow: open https://appleid.apple.com/auth/authorize in a
 *  Custom Tab (response_mode=form_post to our backend), receive the result through an App Link
 *  redirect, and return the resulting ID token. Map a closed tab to [SocialSignInResult.Cancelled].
 *
 * For now it deterministically "signs in" as [FakeAuthRepository.DEMO_EMAIL], so the fake backend
 * reports an existing account and the account-linking prompt can be exercised end to end.
 */
class AppleWebOAuthSignInProvider(
    private val simulatedDelayMillis: Long = 600L,
) : SocialSignInProvider {

    override val provider = SocialProvider.APPLE

    override suspend fun signIn(): SocialSignInResult {
        delay(simulatedDelayMillis)
        return SocialSignInResult.Success(idToken = "fake-id-token:${FakeAuthRepository.DEMO_EMAIL}")
    }
}
