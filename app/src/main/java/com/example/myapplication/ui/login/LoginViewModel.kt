package com.example.myapplication.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.analytics.Analytics
import com.example.myapplication.analytics.AnalyticsEvent
import com.example.myapplication.auth.AuthMethod
import com.example.myapplication.auth.AuthRepository
import com.example.myapplication.auth.AuthResult
import com.example.myapplication.auth.EmailValidator
import com.example.myapplication.auth.LockoutConfig
import com.example.myapplication.auth.PasskeyAuthenticator
import com.example.myapplication.auth.PasskeyResult
import com.example.myapplication.auth.SessionConfig
import com.example.myapplication.auth.SocialProvider
import com.example.myapplication.auth.SocialSignInClient
import com.example.myapplication.auth.SocialSignInResult
import com.example.myapplication.auth.TokenStorage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val passkeyAuthenticator: PasskeyAuthenticator,
    private val socialSignInClient: SocialSignInClient,
    private val tokenStorage: TokenStorage,
    private val analytics: Analytics,
    private val sessionConfig: SessionConfig = SessionConfig(),
    private val lockoutConfig: LockoutConfig = LockoutConfig(),
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private var consecutiveFailedAttempts = 0
    private var lockoutJob: Job? = null

    /** Provider ID token awaiting the user's link confirmation. Kept out of UI state. */
    private var pendingSocialIdToken: String? = null

    // region Field input

    fun onEmailChange(value: String) {
        _uiState.update {
            it.copy(
                email = value,
                // Clear the format error as soon as the address becomes valid; otherwise wait for blur.
                emailError = if (it.emailError != null && !EmailValidator.isValid(value)) it.emailError else null,
                message = it.message.takeUnless { m -> m == LoginMessage.InvalidCredentials },
            )
        }
    }

    /** Validate format when the email field loses focus (not while typing). */
    fun onEmailFocusLost() {
        _uiState.update {
            it.copy(emailError = if (it.email.isNotBlank() && !it.isEmailValid) EmailError.InvalidFormat else null)
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update {
            it.copy(password = value, message = it.message.takeUnless { m -> m == LoginMessage.InvalidCredentials })
        }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onRememberMeChange(checked: Boolean) {
        _uiState.update { it.copy(rememberMe = checked) }
    }

    fun onDismissMessage() {
        _uiState.update { it.copy(message = it.message.takeIf { m -> m is LoginMessage.LockedOut }) }
    }

    fun onRetry() {
        when (_uiState.value.message?.retryMethod) {
            AuthMethod.Password -> onLoginClick()
            AuthMethod.Passkey -> onPasskeyClick()
            AuthMethod.Google -> onSocialClick(SocialProvider.Google)
            AuthMethod.Apple -> onSocialClick(SocialProvider.Apple)
            null -> onDismissMessage()
        }
    }

    // endregion

    // region Password

    fun onLoginClick() {
        val state = _uiState.value
        if (state.isLockedOut) {
            showLockoutMessage()
            return
        }
        // Blocks double taps: loading is set synchronously before any suspension.
        if (!state.isLoginEnabled) return

        _uiState.update { it.copy(loadingMethod = AuthMethod.Password, message = null, emailError = null) }
        analytics.track(AnalyticsEvent.LoginAttempt(AuthMethod.Password))

        viewModelScope.launch {
            val result = authRepository.loginWithPassword(
                email = state.email.trim(),
                password = state.password,
                sessionDuration = sessionConfig.durationFor(state.rememberMe),
            )
            if (result == AuthResult.InvalidCredentials) {
                onInvalidCredentials()
            } else {
                handleAuthResult(AuthMethod.Password, result)
            }
        }
    }

    private fun onInvalidCredentials() {
        analytics.track(AnalyticsEvent.LoginFailure(AuthMethod.Password, "invalid_credentials"))
        consecutiveFailedAttempts++
        if (consecutiveFailedAttempts >= lockoutConfig.maxFailedAttempts) {
            consecutiveFailedAttempts = 0
            startLockout()
        } else {
            _uiState.update { it.copy(loadingMethod = null, message = LoginMessage.InvalidCredentials) }
        }
    }

    private fun startLockout() {
        val until = clock() + lockoutConfig.lockoutDuration.inWholeMilliseconds
        _uiState.update { it.copy(loadingMethod = null, lockedOutUntilMillis = until) }
        showLockoutMessage()
        analytics.track(AnalyticsEvent.LoginFailure(AuthMethod.Password, "locked_out"))
        lockoutJob?.cancel()
        lockoutJob = viewModelScope.launch {
            delay(lockoutConfig.lockoutDuration)
            _uiState.update {
                it.copy(
                    lockedOutUntilMillis = null,
                    message = it.message.takeUnless { m -> m is LoginMessage.LockedOut },
                )
            }
        }
    }

    private fun showLockoutMessage() {
        val until = _uiState.value.lockedOutUntilMillis ?: return
        val remainingMs = (until - clock()).coerceAtLeast(0)
        val minutes = (remainingMs + 59_999) / 60_000 // round up
        _uiState.update { it.copy(message = LoginMessage.LockedOut(minutes.coerceAtLeast(1))) }
    }

    // endregion

    // region Passkey

    fun onPasskeyClick() {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(loadingMethod = AuthMethod.Passkey, message = null) }
        analytics.track(AnalyticsEvent.LoginAttempt(AuthMethod.Passkey))

        viewModelScope.launch {
            when (val passkey = passkeyAuthenticator.authenticate()) {
                is PasskeyResult.Success -> handleAuthResult(
                    AuthMethod.Passkey,
                    authRepository.loginWithPasskey(
                        passkey.authenticationResponseJson,
                        sessionConfig.durationFor(_uiState.value.rememberMe),
                    ),
                )
                PasskeyResult.NoPasskey -> failWith(AuthMethod.Passkey, "no_passkey", LoginMessage.PasskeyUnavailable)
                PasskeyResult.Cancelled -> failWith(AuthMethod.Passkey, "cancelled", LoginMessage.PasskeyCancelled)
                PasskeyResult.Failure -> failWith(AuthMethod.Passkey, "error", LoginMessage.PasskeyFailed)
            }
        }
    }

    // endregion

    // region Social

    fun onSocialClick(provider: SocialProvider) {
        if (_uiState.value.isLoading) return
        val method = provider.authMethod
        _uiState.update { it.copy(loadingMethod = method, message = null) }
        analytics.track(AnalyticsEvent.LoginAttempt(method))

        viewModelScope.launch {
            when (val social = socialSignInClient.signIn(provider)) {
                is SocialSignInResult.Success -> {
                    pendingSocialIdToken = social.idToken
                    handleAuthResult(
                        method,
                        authRepository.loginWithSocial(
                            provider = provider,
                            idToken = social.idToken,
                            sessionDuration = sessionConfig.durationFor(_uiState.value.rememberMe),
                            linkConfirmed = false,
                        ),
                    )
                }
                SocialSignInResult.Cancelled -> failWith(method, "cancelled", LoginMessage.SocialCancelled(provider))
                SocialSignInResult.Failure -> failWith(method, "error", LoginMessage.SocialFailed(provider))
            }
        }
    }

    fun onConfirmLink() {
        val link = _uiState.value.pendingLink ?: return
        val idToken = pendingSocialIdToken ?: return
        if (_uiState.value.isLoading) return
        val method = link.provider.authMethod
        _uiState.update { it.copy(pendingLink = null, loadingMethod = method) }

        viewModelScope.launch {
            handleAuthResult(
                method,
                authRepository.loginWithSocial(
                    provider = link.provider,
                    idToken = idToken,
                    sessionDuration = sessionConfig.durationFor(_uiState.value.rememberMe),
                    linkConfirmed = true,
                ),
            )
        }
    }

    fun onDismissLink() {
        val link = _uiState.value.pendingLink ?: return
        pendingSocialIdToken = null
        _uiState.update { it.copy(pendingLink = null) }
        analytics.track(AnalyticsEvent.LoginFailure(link.provider.authMethod, "link_declined"))
    }

    // endregion

    // region Navigation-only actions

    fun onForgotPasswordClick() {
        analytics.track(AnalyticsEvent.ForgotPasswordTapped)
    }

    fun onSignUpClick() {
        analytics.track(AnalyticsEvent.SignUpTapped)
    }

    /** Called once the UI has handled a successful login; drops the password from memory. */
    fun onLoginHandled() {
        _uiState.update { it.copy(isLoggedIn = false, password = "", isPasswordVisible = false) }
    }

    // endregion

    private fun handleAuthResult(method: AuthMethod, result: AuthResult) {
        when (result) {
            is AuthResult.Success -> {
                tokenStorage.save(result.session)
                consecutiveFailedAttempts = 0
                pendingSocialIdToken = null
                analytics.track(AnalyticsEvent.LoginSuccess(method))
                // The password is dropped in onLoginHandled(), after the UI has committed autofill.
                _uiState.update { it.copy(loadingMethod = null, isLoggedIn = true, message = null) }
            }
            is AuthResult.LinkRequired -> {
                _uiState.update {
                    it.copy(loadingMethod = null, pendingLink = PendingLink(result.provider, result.email))
                }
            }
            AuthResult.InvalidCredentials ->
                failWith(method, "invalid_credentials", LoginMessage.InvalidCredentials)
            AuthResult.NetworkError -> failWith(method, "network", LoginMessage.ConnectionError(method))
            AuthResult.ServerError -> failWith(method, "server", LoginMessage.ServerError(method))
        }
    }

    /** Ends the request with [message]; entered email/password are left untouched for retry. */
    private fun failWith(method: AuthMethod, reason: String, message: LoginMessage) {
        analytics.track(AnalyticsEvent.LoginFailure(method, reason))
        _uiState.update { it.copy(loadingMethod = null, message = message) }
    }
}
