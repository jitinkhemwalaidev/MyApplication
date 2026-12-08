package com.example.myapplication.ui.login

import com.example.myapplication.auth.domain.AuthMethod
import com.example.myapplication.auth.domain.EmailValidator
import com.example.myapplication.auth.domain.SocialProvider

data class LoginUiState(
    val email: String = "",
    /** Held in memory only (never saved to disk or SavedStateHandle) and redacted in [toString]. */
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val rememberMe: Boolean = false,
    /** Shown only after the email field loses focus with an invalid value. */
    val showEmailError: Boolean = false,
    /** Non-null while a sign-in request is running; all sign-in actions are blocked meanwhile. */
    val inProgress: AuthMethod? = null,
    val banner: LoginBanner? = null,
    /**
     * Result of a passkey/social attempt made while locked out. Shown in addition to the
     * [LoginBanner.LockedOut] banner (which stays in [banner]) so the lockout reason isn't hidden.
     */
    val secondaryBanner: LoginBanner? = null,
    /** Epoch millis until which password login is locked after repeated failures. */
    val lockedUntilMillis: Long? = null,
    val pendingAccountLink: PendingAccountLink? = null,
) {
    val isEmailValid: Boolean get() = EmailValidator.isValid(email)
    val isLoading: Boolean get() = inProgress != null
    val isLockedOut: Boolean get() = lockedUntilMillis != null

    /** Log in is enabled only for a valid email + non-empty password, and not while busy/locked. */
    val isLoginEnabled: Boolean
        get() = isEmailValid && password.isNotEmpty() && !isLoading && !isLockedOut

    override fun toString(): String =
        "LoginUiState(emailLength=${email.length}, password=<redacted>, " +
            "isPasswordVisible=$isPasswordVisible, rememberMe=$rememberMe, " +
            "showEmailError=$showEmailError, inProgress=$inProgress, banner=$banner, secondaryBanner=$secondaryBanner, " +
            "lockedUntilMillis=$lockedUntilMillis, pendingAccountLink=$pendingAccountLink)"
}

/** A message shown above the Log in button. [retryable] messages offer a Retry action. */
sealed interface LoginBanner {
    val retryable: Boolean get() = false

    /** Generic on purpose: never reveal whether the email or the password was wrong. */
    data object InvalidCredentials : LoginBanner
    data class NetworkError(val method: AuthMethod) : LoginBanner {
        override val retryable get() = method == AuthMethod.PASSWORD
    }
    data class ServerError(val method: AuthMethod) : LoginBanner {
        override val retryable get() = method == AuthMethod.PASSWORD
    }
    data class LockedOut(val minutes: Long) : LoginBanner
    data object PasskeyNotFound : LoginBanner
    data object PasskeyCancelled : LoginBanner
    data object PasskeyFailed : LoginBanner
    data class SocialCancelled(val provider: SocialProvider) : LoginBanner
    data class SocialFailed(val provider: SocialProvider) : LoginBanner
}

/** A social sign-in matched an existing account; waiting for the user to confirm linking. */
data class PendingAccountLink(val provider: SocialProvider, val email: String)

sealed interface LoginEvent {
    data object LoginSucceeded : LoginEvent
    data class NavigateToForgotPassword(val email: String) : LoginEvent
    data class OpenSignUp(val url: String) : LoginEvent
}
