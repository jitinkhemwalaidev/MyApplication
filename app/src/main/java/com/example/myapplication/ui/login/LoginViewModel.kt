package com.example.myapplication.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.analytics.AnalyticsEvent
import com.example.myapplication.analytics.AnalyticsEvent.FailureReason
import com.example.myapplication.analytics.AnalyticsTracker
import com.example.myapplication.auth.AuthConfig
import com.example.myapplication.auth.credentials.PasskeyAuthenticator
import com.example.myapplication.auth.credentials.PasskeyResult
import com.example.myapplication.auth.credentials.SocialSignInProvider
import com.example.myapplication.auth.credentials.SocialSignInResult
import com.example.myapplication.auth.data.StoredSession
import com.example.myapplication.auth.data.TokenStore
import com.example.myapplication.auth.domain.AuthMethod
import com.example.myapplication.auth.domain.AuthRepository
import com.example.myapplication.auth.domain.AuthResult
import com.example.myapplication.auth.domain.SocialProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val tokenStore: TokenStore,
    private val passkeyAuthenticator: PasskeyAuthenticator,
    socialProviders: List<SocialSignInProvider>,
    private val analytics: AnalyticsTracker,
    /** Epoch millis; injectable for tests. */
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val socialProviders = socialProviders.associateBy { it.provider }

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _events = Channel<LoginEvent>(Channel.BUFFERED)
    val events: Flow<LoginEvent> = _events.receiveAsFlow()

    /** Consecutive bad-credential failures since the last success/lockout. */
    private var failedAttempts = 0
    private var lockoutJob: Job? = null

    /** Provider ID token awaiting the user's account-linking decision (kept out of UI state). */
    private var pendingLinkIdToken: String? = null

    // region Input

    fun onEmailChange(value: String) {
        _uiState.update { state ->
            val updated = state.copy(email = value)
            // Once an error is showing, clear it as soon as the input becomes valid.
            updated.copy(showEmailError = state.showEmailError && !updated.isEmailValid)
        }
    }

    fun onEmailFocusLost() {
        _uiState.update { it.copy(showEmailError = it.email.isNotBlank() && !it.isEmailValid) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value) }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun onRememberMeChange(checked: Boolean) {
        _uiState.update { it.copy(rememberMe = checked) }
    }

    fun onDismissBanner() {
        _uiState.update { state ->
            // The lockout message stays until the lockout ends.
            if (state.banner is LoginBanner.LockedOut) state else state.copy(banner = null)
        }
    }

    fun onDismissSecondaryBanner() {
        _uiState.update { it.copy(secondaryBanner = null) }
    }

    fun onRetry() {
        if (_uiState.value.banner?.retryable == true) onLoginClick()
    }

    // endregion

    // region Password login

    fun onLoginClick() {
        val state = _uiState.value
        if (state.isLoading) return // Blocks double submits.
        if (state.isLockedOut) return
        if (!state.isLoginEnabled) {
            _uiState.update { it.copy(showEmailError = it.email.isNotBlank() && !it.isEmailValid) }
            return
        }
        val email = state.email.trim()
        val password = state.password
        val rememberMe = state.rememberMe
        startRequest(AuthMethod.PASSWORD)
        viewModelScope.launch {
            val result = authRepository.signInWithPassword(email, password, rememberMe)
            handleAuthResult(AuthMethod.PASSWORD, result, rememberMe)
        }
    }

    // endregion

    // region Passkey

    fun onPasskeyClick() {
        if (_uiState.value.isLoading) return
        // Captured once so toggling Remember me mid-request can't change this sign-in.
        val rememberMe = _uiState.value.rememberMe
        startRequest(AuthMethod.PASSKEY)
        viewModelScope.launch {
            val requestJson = authRepository.createPasskeyRequest().getOrElse {
                fail(AuthMethod.PASSKEY, FailureReason.NETWORK, LoginBanner.NetworkError(AuthMethod.PASSKEY))
                return@launch
            }
            when (val result = passkeyAuthenticator.authenticate(requestJson)) {
                is PasskeyResult.Success -> handleAuthResult(
                    AuthMethod.PASSKEY,
                    authRepository.signInWithPasskey(result.assertionResponseJson, rememberMe),
                    rememberMe,
                )
                PasskeyResult.NoCredential ->
                    fail(AuthMethod.PASSKEY, FailureReason.NO_CREDENTIAL, LoginBanner.PasskeyNotFound)
                PasskeyResult.Cancelled ->
                    fail(AuthMethod.PASSKEY, FailureReason.CANCELLED, LoginBanner.PasskeyCancelled)
                PasskeyResult.Failure ->
                    fail(AuthMethod.PASSKEY, FailureReason.PROVIDER_ERROR, LoginBanner.PasskeyFailed)
            }
        }
    }

    // endregion

    // region Social

    fun onSocialClick(provider: SocialProvider) {
        if (_uiState.value.isLoading) return
        val signInProvider = socialProviders[provider] ?: return
        val rememberMe = _uiState.value.rememberMe
        startRequest(provider.method)
        viewModelScope.launch {
            when (val result = signInProvider.signIn()) {
                is SocialSignInResult.Success -> {
                    val authResult = authRepository.signInWithSocial(
                        provider, result.idToken, rememberMe,
                    )
                    if (authResult is AuthResult.AccountLinkRequired && AuthConfig.ASK_BEFORE_LINKING_ACCOUNTS) {
                        pendingLinkIdToken = result.idToken
                        _uiState.update {
                            it.copy(
                                inProgress = null,
                                pendingAccountLink = PendingAccountLink(provider, authResult.email),
                            )
                        }
                    } else {
                        handleAuthResult(provider.method, authResult, rememberMe)
                    }
                }
                SocialSignInResult.Cancelled ->
                    fail(provider.method, FailureReason.CANCELLED, LoginBanner.SocialCancelled(provider))
                SocialSignInResult.Failure ->
                    fail(provider.method, FailureReason.PROVIDER_ERROR, LoginBanner.SocialFailed(provider))
            }
        }
    }

    /**
     * TODO(SCRUM-1): placeholder linking decision. Product/security may require proving ownership
     *  of the existing account (e.g. entering its password) before linking.
     */
    fun onConfirmAccountLink() {
        val link = _uiState.value.pendingAccountLink ?: return
        val idToken = pendingLinkIdToken ?: return
        val rememberMe = _uiState.value.rememberMe
        pendingLinkIdToken = null
        _uiState.update { it.copy(pendingAccountLink = null) }
        startRequest(link.provider.method)
        viewModelScope.launch {
            handleAuthResult(
                link.provider.method,
                authRepository.linkSocialAccount(link.provider, idToken, rememberMe),
                rememberMe,
            )
        }
    }

    fun onDeclineAccountLink() {
        val link = _uiState.value.pendingAccountLink ?: return
        pendingLinkIdToken = null
        analytics.track(AnalyticsEvent.LoginFailure(link.provider.method, FailureReason.LINK_DECLINED))
        _uiState.update { it.copy(pendingAccountLink = null) }
    }

    // endregion

    // region Navigation

    fun onForgotPasswordClick() {
        analytics.track(AnalyticsEvent.ForgotPasswordTapped)
        _events.trySend(LoginEvent.NavigateToForgotPassword(_uiState.value.email.trim()))
    }

    fun onSignUpClick() {
        analytics.track(AnalyticsEvent.SignUpTapped)
        _events.trySend(LoginEvent.OpenSignUp(AuthConfig.REGISTRATION_URL))
    }

    // endregion

    private fun startRequest(method: AuthMethod) {
        analytics.track(AnalyticsEvent.LoginAttempt(method))
        _uiState.update {
            it.copy(
                inProgress = method,
                // The lockout message stays while locked out: it explains why Log in is disabled.
                banner = it.banner.takeIf { banner -> banner is LoginBanner.LockedOut && it.isLockedOut },
                secondaryBanner = null,
            )
        }
    }

    /** [rememberMe] is the value captured when the request started, not the current toggle. */
    private suspend fun handleAuthResult(method: AuthMethod, result: AuthResult, rememberMe: Boolean) {
        when (result) {
            is AuthResult.Success -> {
                resetLockout()
                val duration = if (rememberMe) {
                    AuthConfig.REMEMBER_ME_SESSION
                } else {
                    AuthConfig.STANDARD_SESSION
                }
                val session = StoredSession(
                    accessToken = result.tokens.accessToken,
                    refreshToken = result.tokens.refreshToken,
                    expiresAtMillis = clock() + duration.inWholeMilliseconds,
                )
                // Sign-in still succeeds if the session can't be persisted (e.g. the Keystore key
                // was invalidated); the user just has to sign in again next launch.
                // TODO(SCRUM-1): hand the session to an in-memory session holder / report to telemetry.
                saveSessionSafely(session)
                analytics.track(AnalyticsEvent.LoginSuccess(method))
                // Drop the password from memory as soon as it is no longer needed.
                _uiState.update { it.copy(inProgress = null, password = "", banner = null, secondaryBanner = null) }
                _events.send(LoginEvent.LoginSucceeded)
            }
            AuthResult.InvalidCredentials -> onInvalidCredentials(method)
            AuthResult.NetworkError ->
                fail(method, FailureReason.NETWORK, LoginBanner.NetworkError(method))
            AuthResult.ServerError ->
                fail(method, FailureReason.SERVER, LoginBanner.ServerError(method))
            is AuthResult.AccountLinkRequired ->
                // Only reachable if linking without asking is ever enabled; treat as failure for now.
                fail(method, FailureReason.PROVIDER_ERROR, LoginBanner.ServerError(method))
        }
    }

    private fun onInvalidCredentials(method: AuthMethod) {
        failedAttempts++
        if (failedAttempts >= AuthConfig.LOCKOUT_MAX_FAILED_ATTEMPTS) {
            failedAttempts = 0
            analytics.track(AnalyticsEvent.LoginFailure(method, FailureReason.LOCKED_OUT))
            startLockout()
        } else {
            // Input is kept so the user can fix a typo.
            fail(method, FailureReason.INVALID_CREDENTIALS, LoginBanner.InvalidCredentials)
        }
    }

    /** Returns whether [session] was persisted. Never throws (except for cancellation). */
    private suspend fun saveSessionSafely(session: StoredSession): Boolean = try {
        tokenStore.save(session)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    /** Any successful sign-in fully clears the lockout and the failure counter. */
    private fun resetLockout() {
        failedAttempts = 0
        lockoutJob?.cancel()
        lockoutJob = null
        _uiState.update { it.copy(lockedUntilMillis = null) }
    }

    /** TODO(SCRUM-1): placeholder client-side lockout; persist it / rely on server enforcement. */
    private fun startLockout() {
        val duration = AuthConfig.LOCKOUT_DURATION
        _uiState.update {
            it.copy(
                inProgress = null,
                lockedUntilMillis = clock() + duration.inWholeMilliseconds,
                banner = LoginBanner.LockedOut(duration.inWholeMinutes),
            )
        }
        lockoutJob?.cancel()
        lockoutJob = viewModelScope.launch {
            delay(duration)
            _uiState.update { state ->
                state.copy(
                    lockedUntilMillis = null,
                    banner = state.banner.takeUnless { it is LoginBanner.LockedOut },
                )
            }
        }
    }

    /**
     * Ends the request with [banner]; typed email/password are intentionally left untouched.
     * While locked out, the lockout banner is kept and [banner] is shown as the secondary message.
     */
    private fun fail(method: AuthMethod, reason: FailureReason, banner: LoginBanner) {
        analytics.track(AnalyticsEvent.LoginFailure(method, reason))
        _uiState.update {
            if (it.isLockedOut) {
                it.copy(
                    inProgress = null,
                    banner = it.banner as? LoginBanner.LockedOut
                        ?: LoginBanner.LockedOut(AuthConfig.LOCKOUT_DURATION.inWholeMinutes),
                    secondaryBanner = banner,
                )
            } else {
                it.copy(inProgress = null, banner = banner)
            }
        }
    }
}
