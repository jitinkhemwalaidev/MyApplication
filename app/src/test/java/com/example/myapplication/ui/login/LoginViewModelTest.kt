package com.example.myapplication.ui.login

import com.example.myapplication.analytics.AnalyticsEvent
import com.example.myapplication.auth.AuthConfig
import com.example.myapplication.auth.credentials.PasskeyResult
import com.example.myapplication.auth.credentials.SocialSignInResult
import com.example.myapplication.auth.domain.AuthMethod
import com.example.myapplication.auth.domain.AuthResult
import com.example.myapplication.auth.domain.SocialProvider
import com.example.myapplication.testutil.InMemoryTokenStore
import com.example.myapplication.testutil.MainDispatcherRule
import com.example.myapplication.testutil.REPO_DELAY_MS
import com.example.myapplication.testutil.RecordingAnalytics
import com.example.myapplication.testutil.ScriptedAuthRepository
import com.example.myapplication.testutil.ScriptedPasskeyAuthenticator
import com.example.myapplication.testutil.ScriptedSocialProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repo = ScriptedAuthRepository()
    private val tokenStore = InMemoryTokenStore()
    private val passkey = ScriptedPasskeyAuthenticator()
    private val google = ScriptedSocialProvider(SocialProvider.GOOGLE)
    private val apple = ScriptedSocialProvider(SocialProvider.APPLE)
    private val analytics = RecordingAnalytics()

    private fun TestScope.createViewModel() = LoginViewModel(
        authRepository = repo,
        tokenStore = tokenStore,
        passkeyAuthenticator = passkey,
        socialProviders = listOf(google, apple),
        analytics = analytics,
        clock = { testScheduler.currentTime },
    )

    private fun LoginViewModel.enterValidCredentials() {
        onEmailChange("name@example.com")
        onPasswordChange("hunter2")
    }

    /** Lets the in-flight repository call (fixed delay) complete. */
    private fun TestScope.finishRequest() {
        advanceTimeBy(REPO_DELAY_MS)
        runCurrent()
    }

    private val state get() = vm.uiState.value
    private lateinit var vm: LoginViewModel

    // region Email validation

    @Test
    fun `invalid email shows error only after focus is lost`() = runTest {
        vm = createViewModel()
        vm.onEmailChange("name@exam")
        assertFalse(state.showEmailError)

        vm.onEmailFocusLost()
        assertTrue(state.showEmailError)
    }

    @Test
    fun `blank email does not show format error on blur`() = runTest {
        vm = createViewModel()
        vm.onEmailFocusLost()
        assertFalse(state.showEmailError)
    }

    @Test
    fun `email error clears once input becomes valid`() = runTest {
        vm = createViewModel()
        vm.onEmailChange("name@")
        vm.onEmailFocusLost()
        assertTrue(state.showEmailError)

        vm.onEmailChange("name@example.com")
        assertFalse(state.showEmailError)
    }

    @Test
    fun `valid email on blur shows no error`() = runTest {
        vm = createViewModel()
        vm.onEmailChange("name@example.com")
        vm.onEmailFocusLost()
        assertFalse(state.showEmailError)
    }

    // endregion

    // region Button enabled state

    @Test
    fun `log in disabled until email valid and password non-empty`() = runTest {
        vm = createViewModel()
        assertFalse(state.isLoginEnabled)

        vm.onEmailChange("name@example.com")
        assertFalse("password empty", state.isLoginEnabled)

        vm.onPasswordChange("x")
        assertTrue(state.isLoginEnabled)

        vm.onEmailChange("not-an-email")
        assertFalse("email invalid", state.isLoginEnabled)
    }

    @Test
    fun `clicking log in while disabled does not call repository`() = runTest {
        vm = createViewModel()
        vm.onEmailChange("name@example.com")
        vm.onLoginClick()
        runCurrent()
        assertEquals(0, repo.passwordCalls)
    }

    // endregion

    // region Loading / double submit

    @Test
    fun `log in shows loading and ignores repeat taps until finished`() = runTest {
        vm = createViewModel()
        vm.enterValidCredentials()

        vm.onLoginClick()
        runCurrent()
        assertEquals(AuthMethod.PASSWORD, state.inProgress)
        assertTrue(state.isLoading)
        assertFalse(state.isLoginEnabled)

        vm.onLoginClick()
        vm.onLoginClick()
        vm.onPasskeyClick()
        vm.onSocialClick(SocialProvider.GOOGLE)
        runCurrent()
        assertEquals(1, repo.passwordCalls)

        finishRequest()
        assertFalse(state.isLoading)
        assertEquals(1, repo.passwordCalls)
    }

    @Test
    fun `successful login emits event, stores session and clears password`() = runTest {
        vm = createViewModel()
        vm.enterValidCredentials()
        vm.onLoginClick()
        finishRequest()

        assertEquals(LoginEvent.LoginSucceeded, vm.events.first())
        assertNotNull(tokenStore.session)
        assertEquals("", state.password)
        assertEquals(listOf("login_attempt", "login_success"), analytics.names())
        assertEquals("password", analytics.events.last().params["method"])
    }

    // endregion

    // region Errors

    @Test
    fun `bad credentials show one generic message and keep input`() = runTest {
        repo.passwordResult = AuthResult.InvalidCredentials
        vm = createViewModel()
        vm.enterValidCredentials()
        vm.onLoginClick()
        finishRequest()

        assertEquals(LoginBanner.InvalidCredentials, state.banner)
        assertFalse("no field-specific error", state.showEmailError)
        assertEquals("name@example.com", state.email)
        assertEquals("hunter2", state.password)
        assertNull(tokenStore.session)
        val failure = analytics.events.last()
        assertEquals("login_failure", failure.name)
        assertEquals("invalid_credentials", failure.params["reason"])
    }

    @Test
    fun `network error keeps input and is retryable`() = runTest {
        repo.passwordResult = AuthResult.NetworkError
        vm = createViewModel()
        vm.enterValidCredentials()
        vm.onRememberMeChange(true)
        vm.onLoginClick()
        finishRequest()

        assertEquals(LoginBanner.NetworkError(AuthMethod.PASSWORD), state.banner)
        assertTrue(state.banner!!.retryable)
        assertEquals("name@example.com", state.email)
        assertEquals("hunter2", state.password)
        assertTrue(state.rememberMe)
        assertTrue(state.isLoginEnabled)

        repo.passwordResult = AuthResult.Success(com.example.myapplication.auth.domain.AuthTokens("a", "r"))
        vm.onRetry()
        runCurrent()
        assertTrue(state.isLoading)
        assertNull("banner cleared while retrying", state.banner)
        finishRequest()
        assertEquals(2, repo.passwordCalls)
        assertNotNull(tokenStore.session)
    }

    @Test
    fun `server error keeps input and is retryable`() = runTest {
        repo.passwordResult = AuthResult.ServerError
        vm = createViewModel()
        vm.enterValidCredentials()
        vm.onLoginClick()
        finishRequest()

        assertEquals(LoginBanner.ServerError(AuthMethod.PASSWORD), state.banner)
        assertTrue(state.banner!!.retryable)
        assertEquals("hunter2", state.password)
    }

    @Test
    fun `network errors do not count toward lockout`() = runTest {
        repo.passwordResult = AuthResult.NetworkError
        vm = createViewModel()
        vm.enterValidCredentials()
        repeat(AuthConfig.LOCKOUT_MAX_FAILED_ATTEMPTS + 1) {
            vm.onLoginClick()
            finishRequest()
        }
        assertFalse(state.isLockedOut)
    }

    @Test
    fun `banner can be dismissed`() = runTest {
        repo.passwordResult = AuthResult.InvalidCredentials
        vm = createViewModel()
        vm.enterValidCredentials()
        vm.onLoginClick()
        finishRequest()
        vm.onDismissBanner()
        assertNull(state.banner)
    }

    // endregion

    // region Remember me

    @Test
    fun `remember me checked gives long session`() = runTest {
        vm = createViewModel()
        vm.enterValidCredentials()
        vm.onRememberMeChange(true)
        vm.onLoginClick()
        finishRequest()

        val session = tokenStore.session!!
        assertEquals(true, repo.lastRememberMe)
        assertEquals(
            AuthConfig.REMEMBER_ME_SESSION.inWholeMilliseconds,
            session.expiresAtMillis - testScheduler.currentTime,
        )
    }

    @Test
    fun `remember me unchecked gives standard session`() = runTest {
        vm = createViewModel()
        vm.enterValidCredentials()
        vm.onLoginClick()
        finishRequest()

        val session = tokenStore.session!!
        assertEquals(false, repo.lastRememberMe)
        assertEquals(
            AuthConfig.STANDARD_SESSION.inWholeMilliseconds,
            session.expiresAtMillis - testScheduler.currentTime,
        )
    }


    @Test
    fun `toggling remember me mid password request keeps the value from request start`() = runTest {
        vm = createViewModel()
        vm.enterValidCredentials()
        vm.onRememberMeChange(true)
        vm.onLoginClick()
        runCurrent()
        vm.onRememberMeChange(false) // UI disables this, but the ViewModel must not depend on it.
        finishRequest()

        assertEquals(true, repo.lastRememberMe)
        assertEquals(
            AuthConfig.REMEMBER_ME_SESSION.inWholeMilliseconds,
            tokenStore.session!!.expiresAtMillis - testScheduler.currentTime,
        )
    }

    @Test
    fun `toggling remember me mid passkey request keeps the value from request start`() = runTest {
        passkey.result = PasskeyResult.Success("{}")
        vm = createViewModel()
        vm.onPasskeyClick()
        runCurrent()
        vm.onRememberMeChange(true)
        finishRequest()

        assertEquals(false, repo.lastRememberMe)
        assertEquals(
            AuthConfig.STANDARD_SESSION.inWholeMilliseconds,
            tokenStore.session!!.expiresAtMillis - testScheduler.currentTime,
        )
    }

    @Test
    fun `toggling remember me mid social request keeps the value from request start`() = runTest {
        google.result = SocialSignInResult.Success("token")
        vm = createViewModel()
        vm.onRememberMeChange(true)
        vm.onSocialClick(SocialProvider.GOOGLE)
        runCurrent()
        vm.onRememberMeChange(false)
        finishRequest()

        assertEquals(true, repo.lastRememberMe)
        assertEquals(
            AuthConfig.REMEMBER_ME_SESSION.inWholeMilliseconds,
            tokenStore.session!!.expiresAtMillis - testScheduler.currentTime,
        )
    }

    @Test
    fun `toggling remember me mid account link request keeps the value from confirm time`() = runTest {
        apple.result = SocialSignInResult.Success("token")
        repo.socialResult = AuthResult.AccountLinkRequired("name@example.com")
        vm = createViewModel()
        vm.onSocialClick(SocialProvider.APPLE)
        finishRequest()

        vm.onRememberMeChange(true)
        vm.onConfirmAccountLink()
        runCurrent()
        vm.onRememberMeChange(false)
        finishRequest()

        assertEquals(true, repo.lastRememberMe)
        assertEquals(
            AuthConfig.REMEMBER_ME_SESSION.inWholeMilliseconds,
            tokenStore.session!!.expiresAtMillis - testScheduler.currentTime,
        )
    }

    // endregion

    // region Token store failures

    @Test
    fun `token store that throws on save does not crash and sign-in still succeeds`() = runTest {
        tokenStore.saveException = java.security.GeneralSecurityException("key invalidated")
        vm = createViewModel()
        vm.enterValidCredentials()
        vm.onLoginClick()
        finishRequest()

        assertEquals(LoginEvent.LoginSucceeded, vm.events.first())
        assertNull(tokenStore.session)
        assertFalse(state.isLoading)
        assertEquals("", state.password)
        assertEquals("login_success", analytics.events.last().name)
    }

    @Test
    fun `token store that cannot persist still completes sign-in`() = runTest {
        tokenStore.saveSucceeds = false
        passkey.result = PasskeyResult.Success("{}")
        vm = createViewModel()
        vm.onPasskeyClick()
        finishRequest()

        assertEquals(LoginEvent.LoginSucceeded, vm.events.first())
        assertNull(tokenStore.session)
        assertFalse(state.isLoading)
    }

    // endregion

    // region Lockout

    @Test
    fun `locks out after max failed attempts and unlocks after duration`() = runTest {
        repo.passwordResult = AuthResult.InvalidCredentials
        vm = createViewModel()
        vm.enterValidCredentials()

        repeat(AuthConfig.LOCKOUT_MAX_FAILED_ATTEMPTS - 1) {
            vm.onLoginClick()
            finishRequest()
            assertEquals(LoginBanner.InvalidCredentials, state.banner)
            assertFalse(state.isLockedOut)
        }
        vm.onLoginClick()
        finishRequest()

        assertTrue(state.isLockedOut)
        assertFalse(state.isLoginEnabled)
        assertEquals(LoginBanner.LockedOut(AuthConfig.LOCKOUT_DURATION.inWholeMinutes), state.banner)
        assertEquals("locked_out", analytics.events.last().params["reason"])

        // Taps while locked out never reach the server; the lockout message can't be dismissed.
        vm.onLoginClick()
        vm.onDismissBanner()
        runCurrent()
        assertEquals(AuthConfig.LOCKOUT_MAX_FAILED_ATTEMPTS, repo.passwordCalls)
        assertTrue(state.banner is LoginBanner.LockedOut)

        advanceTimeBy(AuthConfig.LOCKOUT_DURATION.inWholeMilliseconds - 1)
        runCurrent()
        assertTrue("still locked just before expiry", state.isLockedOut)

        advanceTimeBy(1)
        runCurrent()
        assertFalse(state.isLockedOut)
        assertNull(state.banner)
        assertTrue(state.isLoginEnabled)
    }

    private fun TestScope.lockOut() {
        repo.passwordResult = AuthResult.InvalidCredentials
        vm.enterValidCredentials()
        repeat(AuthConfig.LOCKOUT_MAX_FAILED_ATTEMPTS) {
            vm.onLoginClick()
            finishRequest()
        }
        assertTrue(state.isLockedOut)
        lockoutStartedAt = testScheduler.currentTime
    }

    private var lockoutStartedAt = 0L

    private val lockedOutBanner get() = LoginBanner.LockedOut(AuthConfig.LOCKOUT_DURATION.inWholeMinutes)

    @Test
    fun `passkey failure during lockout keeps the lockout banner`() = runTest {
        vm = createViewModel()
        lockOut()

        passkey.result = PasskeyResult.Failure
        vm.onPasskeyClick()
        runCurrent()
        assertFalse(state.isLoading)

        assertEquals(lockedOutBanner, state.banner)
        assertEquals(LoginBanner.PasskeyFailed, state.secondaryBanner)
        assertTrue(state.isLockedOut)
        assertFalse(state.isLoginEnabled)

        // Only the passkey message can be dismissed.
        vm.onDismissBanner()
        vm.onDismissSecondaryBanner()
        assertEquals(lockedOutBanner, state.banner)
        assertNull(state.secondaryBanner)
    }

    @Test
    fun `social cancel during lockout keeps the lockout banner`() = runTest {
        vm = createViewModel()
        lockOut()

        google.result = SocialSignInResult.Cancelled
        vm.onSocialClick(SocialProvider.GOOGLE)
        runCurrent()

        assertEquals(lockedOutBanner, state.banner)
        assertEquals(LoginBanner.SocialCancelled(SocialProvider.GOOGLE), state.secondaryBanner)
        assertTrue(state.isLockedOut)
    }

    @Test
    fun `lockout banner stays visible while a social request is in flight`() = runTest {
        vm = createViewModel()
        lockOut()

        apple.result = SocialSignInResult.Success("token")
        repo.socialResult = AuthResult.ServerError
        vm.onSocialClick(SocialProvider.APPLE)
        runCurrent()
        assertTrue(state.isLoading)
        assertEquals(lockedOutBanner, state.banner)

        finishRequest()
        assertEquals(lockedOutBanner, state.banner)
        assertEquals(LoginBanner.ServerError(AuthMethod.APPLE), state.secondaryBanner)
    }

    @Test
    fun `social success during lockout fully resets the lockout`() = runTest {
        vm = createViewModel()
        lockOut()

        google.result = SocialSignInResult.Success("token")
        vm.onSocialClick(SocialProvider.GOOGLE)
        finishRequest()

        assertFalse(state.isLockedOut)
        assertNull(state.lockedUntilMillis)
        assertNull(state.banner)
        assertNull(state.secondaryBanner)
        assertNotNull(tokenStore.session)
        assertLockoutFullyReset()
    }

    @Test
    fun `passkey success during lockout fully resets the lockout`() = runTest {
        vm = createViewModel()
        lockOut()

        passkey.result = PasskeyResult.Success("{}")
        vm.onPasskeyClick()
        finishRequest()

        assertFalse(state.isLockedOut)
        assertNull(state.banner)
        assertLockoutFullyReset()
    }

    /**
     * After a reset: the failure counter starts from zero (a full set of failures is needed to lock
     * out again) and the old lockout timer was cancelled (it must not end a newer lockout early).
     */
    private fun TestScope.assertLockoutFullyReset() {
        val oldLockoutEndsAt = lockoutStartedAt + AuthConfig.LOCKOUT_DURATION.inWholeMilliseconds
        repo.passwordResult = AuthResult.InvalidCredentials
        vm.enterValidCredentials()
        repeat(AuthConfig.LOCKOUT_MAX_FAILED_ATTEMPTS - 1) {
            vm.onLoginClick()
            finishRequest()
        }
        assertFalse("counter was reset", state.isLockedOut)
        assertEquals(LoginBanner.InvalidCredentials, state.banner)

        vm.onLoginClick()
        finishRequest()
        assertTrue(state.isLockedOut)
        assertTrue(testScheduler.currentTime < oldLockoutEndsAt)

        // Pass the old timer's deadline: a stale timer would clear this newer lockout.
        advanceTimeBy(oldLockoutEndsAt - testScheduler.currentTime + 1)
        runCurrent()
        assertTrue("new lockout not cut short by the old timer", state.isLockedOut)
        assertEquals(lockedOutBanner, state.banner)
    }

    @Test
    fun `successful login resets failure counter`() = runTest {
        repo.passwordResult = AuthResult.InvalidCredentials
        vm = createViewModel()
        vm.enterValidCredentials()
        repeat(AuthConfig.LOCKOUT_MAX_FAILED_ATTEMPTS - 1) { vm.onLoginClick(); finishRequest() }

        repo.passwordResult = AuthResult.Success(com.example.myapplication.auth.domain.AuthTokens("a", "r"))
        vm.onLoginClick(); finishRequest()

        repo.passwordResult = AuthResult.InvalidCredentials
        vm.enterValidCredentials()
        vm.onLoginClick(); finishRequest()
        assertFalse(state.isLockedOut)
    }

    // endregion

    // region Passkey

    @Test
    fun `passkey cancel shows short message and password login still works`() = runTest {
        passkey.result = PasskeyResult.Cancelled
        vm = createViewModel()
        vm.onPasskeyClick()
        runCurrent()

        assertEquals(LoginBanner.PasskeyCancelled, state.banner)
        assertFalse(state.isLoading)
        assertEquals("cancelled", analytics.events.last().params["reason"])
        assertEquals("passkey", analytics.events.last().params["method"])

        vm.enterValidCredentials()
        assertTrue(state.isLoginEnabled)
        vm.onLoginClick()
        finishRequest()
        assertNotNull(tokenStore.session)
    }

    @Test
    fun `no passkey found shows message`() = runTest {
        passkey.result = PasskeyResult.NoCredential
        vm = createViewModel()
        vm.onPasskeyClick()
        runCurrent()
        assertEquals(LoginBanner.PasskeyNotFound, state.banner)
        assertFalse(state.isLoading)
    }

    @Test
    fun `passkey success signs in`() = runTest {
        passkey.result = PasskeyResult.Success("{}")
        vm = createViewModel()
        vm.onPasskeyClick()
        runCurrent()
        assertEquals(AuthMethod.PASSKEY, state.inProgress)
        finishRequest()
        assertNotNull(tokenStore.session)
        assertEquals("login_success", analytics.events.last().name)
    }

    // endregion

    // region Social

    @Test
    fun `social cancel returns to screen with dismissable message`() = runTest {
        google.result = SocialSignInResult.Cancelled
        vm = createViewModel()
        vm.onSocialClick(SocialProvider.GOOGLE)
        runCurrent()

        assertEquals(LoginBanner.SocialCancelled(SocialProvider.GOOGLE), state.banner)
        assertFalse(state.isLoading)
        vm.onDismissBanner()
        assertNull(state.banner)
    }

    @Test
    fun `social failure shows message with method`() = runTest {
        apple.result = SocialSignInResult.Failure
        vm = createViewModel()
        vm.onSocialClick(SocialProvider.APPLE)
        runCurrent()

        assertEquals(LoginBanner.SocialFailed(SocialProvider.APPLE), state.banner)
        assertEquals("apple", analytics.events.last().params["method"])
    }

    @Test
    fun `matching social email asks before linking`() = runTest {
        apple.result = SocialSignInResult.Success("token")
        repo.socialResult = AuthResult.AccountLinkRequired("name@example.com")
        vm = createViewModel()
        vm.onSocialClick(SocialProvider.APPLE)
        finishRequest()

        assertEquals(PendingAccountLink(SocialProvider.APPLE, "name@example.com"), state.pendingAccountLink)
        assertEquals(0, repo.linkCalls)
        assertNull(tokenStore.session)

        vm.onConfirmAccountLink()
        finishRequest()
        assertEquals(1, repo.linkCalls)
        assertNull(state.pendingAccountLink)
        assertNotNull(tokenStore.session)
    }

    @Test
    fun `declining link does not sign in`() = runTest {
        google.result = SocialSignInResult.Success("token")
        repo.socialResult = AuthResult.AccountLinkRequired("name@example.com")
        vm = createViewModel()
        vm.onSocialClick(SocialProvider.GOOGLE)
        finishRequest()

        vm.onDeclineAccountLink()
        runCurrent()
        assertNull(state.pendingAccountLink)
        assertEquals(0, repo.linkCalls)
        assertNull(tokenStore.session)
    }

    // endregion

    // region Navigation + analytics

    @Test
    fun `forgot password emits event with typed email`() = runTest {
        vm = createViewModel()
        vm.onEmailChange("  typed@example.com ")
        vm.onForgotPasswordClick()

        assertEquals(LoginEvent.NavigateToForgotPassword("typed@example.com"), vm.events.first())
        assertTrue(analytics.events.contains(AnalyticsEvent.ForgotPasswordTapped))
    }

    @Test
    fun `sign up emits registration url`() = runTest {
        vm = createViewModel()
        vm.onSignUpClick()

        assertEquals(LoginEvent.OpenSignUp(AuthConfig.REGISTRATION_URL), vm.events.first())
        assertEquals(listOf("sign_up_tapped"), analytics.names())
    }

    @Test
    fun `password and email never appear in analytics or state toString`() = runTest {
        repo.passwordResult = AuthResult.InvalidCredentials
        vm = createViewModel()
        vm.enterValidCredentials()
        vm.onLoginClick()
        finishRequest()

        val logged = analytics.events.joinToString { it.name + it.params }
        assertFalse(logged.contains("hunter2"))
        assertFalse(logged.contains("name@example.com"))
        assertFalse(state.toString().contains("hunter2"))
    }

    @Test
    fun `password visibility toggles`() = runTest {
        vm = createViewModel()
        assertFalse(state.isPasswordVisible)
        vm.onTogglePasswordVisibility()
        assertTrue(state.isPasswordVisible)
        vm.onTogglePasswordVisibility()
        assertFalse(state.isPasswordVisible)
    }

    // endregion
}
