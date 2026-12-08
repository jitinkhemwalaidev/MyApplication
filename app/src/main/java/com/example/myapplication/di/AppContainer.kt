package com.example.myapplication.di

import android.content.Context
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.myapplication.analytics.AnalyticsTracker
import com.example.myapplication.analytics.LogcatAnalyticsTracker
import com.example.myapplication.auth.credentials.AppleWebOAuthSignInProvider
import com.example.myapplication.auth.credentials.CredentialManagerGoogleSignInProvider
import com.example.myapplication.auth.credentials.CredentialManagerPasskeyAuthenticator
import com.example.myapplication.auth.credentials.CurrentActivityHolder
import com.example.myapplication.auth.data.FakeAuthRepository
import com.example.myapplication.auth.data.KeystoreTokenStore
import com.example.myapplication.auth.data.TokenStore
import com.example.myapplication.auth.domain.AuthRepository
import com.example.myapplication.ui.login.LoginViewModel

/** Manual dependency container (the project has no DI framework). */
class AppContainer(context: Context) {
    val activityHolder = CurrentActivityHolder()

    // TODO(SCRUM-1): swap FakeAuthRepository for the real HTTPS-backed implementation.
    val authRepository: AuthRepository = FakeAuthRepository()
    val tokenStore: TokenStore = KeystoreTokenStore(context)

    // TODO(SCRUM-1): replace with the real analytics backend.
    val analytics: AnalyticsTracker = LogcatAnalyticsTracker()

    val loginViewModelFactory = viewModelFactory {
        initializer {
            LoginViewModel(
                authRepository = authRepository,
                tokenStore = tokenStore,
                passkeyAuthenticator = CredentialManagerPasskeyAuthenticator(activityHolder),
                socialProviders = listOf(
                    CredentialManagerGoogleSignInProvider(activityHolder),
                    AppleWebOAuthSignInProvider(),
                ),
                analytics = analytics,
            )
        }
    }
}
