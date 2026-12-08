package com.example.myapplication.auth.domain

/** How the user is signing in. [analyticsName] is the `method` value sent with analytics. */
enum class AuthMethod(val analyticsName: String) {
    PASSWORD("password"),
    PASSKEY("passkey"),
    GOOGLE("google"),
    APPLE("apple"),
}

enum class SocialProvider(val method: AuthMethod) {
    GOOGLE(AuthMethod.GOOGLE),
    APPLE(AuthMethod.APPLE),
}

/** Tokens returned by the backend. `toString` is redacted so tokens never end up in logs. */
class AuthTokens(val accessToken: String, val refreshToken: String) {
    override fun toString(): String = "AuthTokens(<redacted>)"
}

sealed interface AuthResult {
    data class Success(val tokens: AuthTokens) : AuthResult

    /** Wrong email or password. Deliberately does not say which one. */
    data object InvalidCredentials : AuthResult

    /** Could not reach the server (offline, timeout, ...). Retryable. */
    data object NetworkError : AuthResult

    /** Server returned an unexpected error (5xx, ...). Retryable. */
    data object ServerError : AuthResult

    /** A social sign-in matched an existing account by email; the user must confirm linking. */
    data class AccountLinkRequired(val email: String) : AuthResult
}
