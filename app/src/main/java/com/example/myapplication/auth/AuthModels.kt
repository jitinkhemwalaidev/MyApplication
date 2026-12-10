package com.example.myapplication.auth

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** How the user authenticated. Also used as the `method` dimension for analytics. */
enum class AuthMethod(val analyticsName: String) {
    Password("password"),
    Passkey("passkey"),
    Google("google"),
    Apple("apple"),
}

/** Third-party identity providers supported on the login screen. */
enum class SocialProvider(val authMethod: AuthMethod) {
    Google(AuthMethod.Google),
    Apple(AuthMethod.Apple),
}

/**
 * An authenticated session. Tokens are only ever stored via [TokenStorage] (Keystore-backed).
 *
 * [toString] is overridden so tokens can never end up in logs by accident.
 */
data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val issuedAtMillis: Long,
    val expiresAtMillis: Long,
) {
    val duration: Duration get() = (expiresAtMillis - issuedAtMillis).milliseconds

    override fun toString(): String =
        "AuthSession(issuedAtMillis=$issuedAtMillis, expiresAtMillis=$expiresAtMillis, tokens=<redacted>)"
}

/** Result of any call to [AuthRepository]. */
sealed interface AuthResult {
    data class Success(val session: AuthSession) : AuthResult

    /** Wrong email/password. Deliberately does not say which one was wrong. */
    data object InvalidCredentials : AuthResult

    /** The social identity's email matches an existing password account; user must confirm linking. */
    data class LinkRequired(val provider: SocialProvider, val email: String) : AuthResult

    /** No connectivity / timeout. Retryable. */
    data object NetworkError : AuthResult

    /** 5xx or unexpected server response. Retryable. */
    data object ServerError : AuthResult
}

/** Result of the native passkey prompt (Credential Manager). */
sealed interface PasskeyResult {
    /** The assertion (WebAuthn `AuthenticationResponseJSON`) to verify on the server. */
    data class Success(val authenticationResponseJson: String) : PasskeyResult
    data object NoPasskey : PasskeyResult
    data object Cancelled : PasskeyResult
    data object Failure : PasskeyResult
}

/** Result of an OAuth/OIDC flow with a third-party provider. */
sealed interface SocialSignInResult {
    /** [idToken] must be verified by the backend; never trust [email] client-side for auth. */
    data class Success(val idToken: String, val email: String?) : SocialSignInResult {
        override fun toString(): String = "Success(idToken=<redacted>)"
    }
    data object Cancelled : SocialSignInResult
    data object Failure : SocialSignInResult
}
