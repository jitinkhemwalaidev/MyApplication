package com.example.myapplication

import android.content.Context
import com.example.myapplication.analytics.Analytics
import com.example.myapplication.analytics.LogcatAnalytics
import com.example.myapplication.auth.AuthRepository
import com.example.myapplication.auth.FakeAuthRepository
import com.example.myapplication.auth.KeystoreTokenStorage
import com.example.myapplication.auth.LockoutConfig
import com.example.myapplication.auth.PasskeyAuthenticator
import com.example.myapplication.auth.SessionConfig
import com.example.myapplication.auth.SocialSignInClient
import com.example.myapplication.auth.StubPasskeyAuthenticator
import com.example.myapplication.auth.StubSocialSignInClient
import com.example.myapplication.auth.TokenStorage

/** Manual dependency container (the project has no DI framework yet). */
class AppContainer(context: Context) {
    // TODO(SCRUM-1): Swap FakeAuthRepository for the real API implementation.
    val authRepository: AuthRepository = FakeAuthRepository()

    // TODO(SCRUM-1): Swap for a Credential Manager implementation.
    val passkeyAuthenticator: PasskeyAuthenticator = StubPasskeyAuthenticator()

    // TODO(SCRUM-1): Swap for Google Sign-In (Credential Manager) and Apple OAuth implementations.
    val socialSignInClient: SocialSignInClient = StubSocialSignInClient()

    val tokenStorage: TokenStorage = KeystoreTokenStorage(context)
    val analytics: Analytics = LogcatAnalytics()
    val sessionConfig = SessionConfig()
    val lockoutConfig = LockoutConfig()
}
