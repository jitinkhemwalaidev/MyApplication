package com.example.myapplication.ui.login

import com.example.myapplication.analytics.Analytics
import com.example.myapplication.analytics.AnalyticsEvent
import com.example.myapplication.auth.AuthRepository
import com.example.myapplication.auth.AuthResult
import com.example.myapplication.auth.AuthSession
import com.example.myapplication.auth.PasskeyAuthenticator
import com.example.myapplication.auth.PasskeyResult
import com.example.myapplication.auth.SocialProvider
import com.example.myapplication.auth.SocialSignInClient
import com.example.myapplication.auth.SocialSignInResult
import com.example.myapplication.auth.TokenStorage
import kotlinx.coroutines.delay
import kotlin.time.Duration

const val NETWORK_DELAY_MS = 1_000L

fun sessionFor(duration: Duration) = AuthSession(
    accessToken = "access",
    refreshToken = "refresh",
    issuedAtMillis = 0L,
    expiresAtMillis = duration.inWholeMilliseconds,
)

class FakeRepository : AuthRepository {
    var passwordResult: (Duration) -> AuthResult = { AuthResult.Success(sessionFor(it)) }
    var socialResults = ArrayDeque<AuthResult>()

    val passwordCalls = mutableListOf<Triple<String, String, Duration>>()
    val passkeyCalls = mutableListOf<String>()
    val socialCalls = mutableListOf<Pair<SocialProvider, Boolean>>()

    override suspend fun loginWithPassword(email: String, password: String, sessionDuration: Duration): AuthResult {
        passwordCalls += Triple(email, password, sessionDuration)
        delay(NETWORK_DELAY_MS)
        return passwordResult(sessionDuration)
    }

    override suspend fun loginWithPasskey(authenticationResponseJson: String, sessionDuration: Duration): AuthResult {
        passkeyCalls += authenticationResponseJson
        delay(NETWORK_DELAY_MS)
        return AuthResult.Success(sessionFor(sessionDuration))
    }

    override suspend fun loginWithSocial(
        provider: SocialProvider,
        idToken: String,
        sessionDuration: Duration,
        linkConfirmed: Boolean,
    ): AuthResult {
        socialCalls += provider to linkConfirmed
        delay(NETWORK_DELAY_MS)
        return socialResults.removeFirstOrNull() ?: AuthResult.Success(sessionFor(sessionDuration))
    }
}

class FakePasskeyAuthenticator(var result: PasskeyResult = PasskeyResult.NoPasskey) : PasskeyAuthenticator {
    var calls = 0
    override suspend fun authenticate(): PasskeyResult {
        calls++
        return result
    }
}

class FakeSocialClient(var result: SocialSignInResult = SocialSignInResult.Success("id-token", null)) :
    SocialSignInClient {
    override suspend fun signIn(provider: SocialProvider): SocialSignInResult = result
}

class InMemoryTokenStorage : TokenStorage {
    var session: AuthSession? = null
    override fun save(session: AuthSession) {
        this.session = session
    }
    override fun load(): AuthSession? = session
    override fun clear() {
        session = null
    }
}

class RecordingAnalytics : Analytics {
    val events = mutableListOf<AnalyticsEvent>()
    val names: List<String> get() = events.map { e -> listOf(e.name, e.params["method"]).filterNotNull().joinToString(":") }
    override fun track(event: AnalyticsEvent) {
        events += event
    }
}
