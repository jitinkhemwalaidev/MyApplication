package com.example.myapplication.ui.login

import com.example.myapplication.auth.AuthMethod
import com.example.myapplication.auth.EmailValidator
import com.example.myapplication.auth.SocialProvider

data class LoginUiState(
    val email: String = "",
    /** Held in memory only: never saved to SavedState, disk or logs. */
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val rememberMe: Boolean = false,
    val emailError: EmailError? = null,
    /** Non-null while a request is in flight; identifies which button shows progress. */
    val loadingMethod: AuthMethod? = null,
    val message: LoginMessage? = null,
    val lockedOutUntilMillis: Long? = null,
    val pendingLink: PendingLink? = null,
    val isLoggedIn: Boolean = false,
) {
    val isEmailValid: Boolean get() = EmailValidator.isValid(email)
    val isLoading: Boolean get() = loadingMethod != null
    val isLockedOut: Boolean get() = lockedOutUntilMillis != null

    /** Log in is enabled only for a valid email + non-empty password, and never while busy/locked. */
    val isLoginEnabled: Boolean
        get() = isEmailValid && password.isNotEmpty() && !isLoading && !isLockedOut

    /** Passkey/social are available whenever nothing else is in flight. */
    val areAlternativeMethodsEnabled: Boolean get() = !isLoading

    // Never print the password, even in debug logs or crash reports.
    override fun toString(): String =
        "LoginUiState(email=<redacted>, password=<redacted>, isPasswordVisible=$isPasswordVisible, " +
            "rememberMe=$rememberMe, emailError=$emailError, loadingMethod=$loadingMethod, message=$message, " +
            "lockedOutUntilMillis=$lockedOutUntilMillis, pendingLink=$pendingLink, isLoggedIn=$isLoggedIn)"
}

enum class EmailError { InvalidFormat }

/** The social identity matches an existing password account; ask before linking. */
data class PendingLink(val provider: SocialProvider, val email: String)

/** User-facing messages; mapped to string resources in the UI layer. */
sealed interface LoginMessage {
    /** Retryable messages show a "Try again" action that repeats the [method]'s request. */
    val retryMethod: AuthMethod? get() = null

    /** Single generic message so we never reveal whether the email or the password was wrong. */
    data object InvalidCredentials : LoginMessage

    data class ConnectionError(override val retryMethod: AuthMethod) : LoginMessage
    data class ServerError(override val retryMethod: AuthMethod) : LoginMessage
    data class LockedOut(val minutes: Long) : LoginMessage
    data object PasskeyUnavailable : LoginMessage
    data object PasskeyCancelled : LoginMessage
    data object PasskeyFailed : LoginMessage
    data class SocialCancelled(val provider: SocialProvider) : LoginMessage
    data class SocialFailed(val provider: SocialProvider) : LoginMessage
}
