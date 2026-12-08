package com.example.myapplication.testutil

import com.example.myapplication.analytics.AnalyticsEvent
import com.example.myapplication.analytics.AnalyticsTracker
import com.example.myapplication.auth.credentials.PasskeyAuthenticator
import com.example.myapplication.auth.credentials.PasskeyResult
import com.example.myapplication.auth.credentials.SocialSignInProvider
import com.example.myapplication.auth.credentials.SocialSignInResult
import com.example.myapplication.auth.data.StoredSession
import com.example.myapplication.auth.data.TokenStore
import com.example.myapplication.auth.domain.AuthRepository
import com.example.myapplication.auth.domain.AuthResult
import com.example.myapplication.auth.domain.AuthTokens
import com.example.myapplication.auth.domain.SocialProvider
import kotlinx.coroutines.delay

const val REPO_DELAY_MS = 1_000L

class ScriptedAuthRepository : AuthRepository {
    var passwordResult: AuthResult = AuthResult.Success(AuthTokens("access", "refresh"))
    var socialResult: AuthResult = AuthResult.Success(AuthTokens("access", "refresh"))
    var passwordCalls = 0
    var linkCalls = 0
    var passkeyResult: AuthResult = AuthResult.Success(AuthTokens("access", "refresh"))
    var lastRememberMe: Boolean? = null

    override suspend fun signInWithPassword(email: String, password: String, rememberMe: Boolean): AuthResult {
        passwordCalls++
        lastRememberMe = rememberMe
        delay(REPO_DELAY_MS)
        return passwordResult
    }

    override suspend fun createPasskeyRequest(): Result<String> = Result.success("{}")

    override suspend fun signInWithPasskey(assertionResponseJson: String, rememberMe: Boolean): AuthResult {
        lastRememberMe = rememberMe
        delay(REPO_DELAY_MS)
        return passkeyResult
    }

    override suspend fun signInWithSocial(provider: SocialProvider, idToken: String, rememberMe: Boolean): AuthResult {
        lastRememberMe = rememberMe
        delay(REPO_DELAY_MS)
        return socialResult
    }

    override suspend fun linkSocialAccount(provider: SocialProvider, idToken: String, rememberMe: Boolean): AuthResult {
        linkCalls++
        lastRememberMe = rememberMe
        delay(REPO_DELAY_MS)
        return AuthResult.Success(AuthTokens("access", "refresh"))
    }
}

class InMemoryTokenStore : TokenStore {
    var session: StoredSession? = null

    /** Simulates a Keystore failure: save throws [saveException] if set, else returns [saveSucceeds]. */
    var saveException: Exception? = null
    var saveSucceeds: Boolean = true

    override suspend fun save(session: StoredSession): Boolean {
        saveException?.let { throw it }
        if (!saveSucceeds) return false
        this.session = session
        return true
    }
    override suspend fun read(): StoredSession? = session
    override suspend fun clear() { session = null }
}

class ScriptedPasskeyAuthenticator(var result: PasskeyResult = PasskeyResult.Cancelled) : PasskeyAuthenticator {
    override suspend fun authenticate(requestJson: String): PasskeyResult = result
}

class ScriptedSocialProvider(
    override val provider: SocialProvider,
    var result: SocialSignInResult = SocialSignInResult.Cancelled,
) : SocialSignInProvider {
    override suspend fun signIn(): SocialSignInResult = result
}

class RecordingAnalytics : AnalyticsTracker {
    val events = mutableListOf<AnalyticsEvent>()
    override fun track(event: AnalyticsEvent) { events += event }
    fun names() = events.map { it.name }
}
