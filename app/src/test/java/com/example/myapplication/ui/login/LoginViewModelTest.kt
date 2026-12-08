package com.example.myapplication.ui.login

import com.example.myapplication.auth.AuthMethod
import com.example.myapplication.auth.AuthResult
import com.example.myapplication.auth.LockoutConfig
import com.example.myapplication.auth.PasskeyResult
import com.example.myapplication.auth.SessionConfig
import com.example.myapplication.auth.SocialProvider
import com.example.myapplication.auth.SocialSignInResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeRepository()
    private val passkey = FakePasskeyAuthenticator()
    private val social = FakeSocialClient()
    private val storage = InMemoryTokenStorage()
    private val analytics = RecordingAnalytics()
    private lateinit var viewModel: LoginViewModel

    private val state get() = viewModel.uiState.value

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        viewModel = LoginViewModel(
            authRepository = repository,
            passkeyAuthenticator = passkey,
            socialSignInClient = social,
            tokenStorage = storage,
            analytics = analytics,
            sessionConfig = SessionConfig(rememberMeDuration = 30.days, standardDuration = 12.hours),
            lockoutConfig = LockoutConfig(maxFailedAttempts = 5, lockoutDuration = 5.minutes),
            clock = { dispatcher.scheduler.currentTime },
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun test(block: suspend TestScope.() -> Unit) = runTest(dispatcher) { block() }

    private fun enterValidCredentials() {
        viewModel.onEmailChange("user@example.com")
        viewModel.onPasswordChange("hunter2")
    }

    // region Validation and enablement

    @Test
    fun `log in is disabled initially`() {
        assertFalse(state.isLoginEnabled)
    }

    @Test
    fun `log in requires a valid email and a non-empty password`() {
        viewModel.onEmailChange("user@")
        viewModel.onPasswordChange("pw")
        assertFalse(state.isLoginEnabled)

        viewModel.onEmailChange("user@example.com")
        viewModel.onPasswordChange("")
        assertFalse(state.isLoginEnabled)

        viewModel.onPasswordChange("pw")
        assertTrue(state.isLoginEnabled)
    }

    @Test
    fun `invalid email error appears only when the field loses focus`() {
        viewModel.onEmailChange("not-an-email")
        assertNull(state.emailError)

        viewModel.onEmailFocusLost()
        assertEquals(EmailError.InvalidFormat, state.emailError)
    }

    @Test
    fun `blank email does not show an error on focus loss`() {
        viewModel.onEmailFocusLost()
        assertNull(state.emailError)
    }

    @Test
    fun `email error clears once the address becomes valid`() {
        viewModel.onEmailChange("bad")
        viewModel.onEmailFocusLost()
        viewModel.onEmailChange("bad@")
        assertEquals(EmailError.InvalidFormat, state.emailError)

        viewModel.onEmailChange("bad@example.com")
        assertNull(state.emailError)
    }

    @Test
    fun `password visibility toggles and is masked by default`() {
        assertFalse(state.isPasswordVisible)
        viewModel.onTogglePasswordVisibility()
        assertTrue(state.isPasswordVisible)
        viewModel.onTogglePasswordVisibility()
        assertFalse(state.isPasswordVisible)
    }

    // endregion

    // region Loading / double tap

    @Test
    fun `tapping log in shows loading and blocks repeat taps until the request finishes`() = test {
        enterValidCredentials()

        viewModel.onLoginClick()
        viewModel.onLoginClick()
        viewModel.onLoginClick()
        runCurrent()

        assertEquals(AuthMethod.Password, state.loadingMethod)
        assertFalse(state.isLoginEnabled)
        assertFalse(state.areAlternativeMethodsEnabled)
        assertEquals(1, repository.passwordCalls.size)

        advanceUntilIdle()
        assertFalse(state.isLoading)
        assertTrue(state.isLoggedIn)
        assertEquals(1, repository.passwordCalls.size)
    }

    @Test
    fun `email is trimmed before being sent`() = test {
        viewModel.onEmailChange("  user@example.com ")
        viewModel.onPasswordChange("pw")
        viewModel.onLoginClick()
        advanceUntilIdle()
        assertEquals("user@example.com", repository.passwordCalls.single().first)
    }

    // endregion

    // region Errors

    @Test
    fun `wrong credentials show a single generic message and keep input`() = test {
        repository.passwordResult = { AuthResult.InvalidCredentials }
        enterValidCredentials()

        viewModel.onLoginClick()
        advanceUntilIdle()

        assertEquals(LoginMessage.InvalidCredentials, state.message)
        assertNull(state.message?.retryMethod)
        assertFalse(state.isLoggedIn)
        assertEquals("user@example.com", state.email)
    }

    @Test
    fun `network error is retryable and preserves entered values`() = test {
        repository.passwordResult = { AuthResult.NetworkError }
        enterValidCredentials()

        viewModel.onLoginClick()
        advanceUntilIdle()

        assertEquals(LoginMessage.ConnectionError(AuthMethod.Password), state.message)
        assertEquals("user@example.com", state.email)
        assertEquals("hunter2", state.password)
        assertTrue(state.isLoginEnabled)

        repository.passwordResult = { AuthResult.Success(sessionFor(it)) }
        viewModel.onRetry()
        advanceUntilIdle()

        assertEquals(2, repository.passwordCalls.size)
        assertTrue(state.isLoggedIn)
        assertNull(state.message)
    }

    @Test
    fun `server error is retryable`() = test {
        repository.passwordResult = { AuthResult.ServerError }
        enterValidCredentials()
        viewModel.onLoginClick()
        advanceUntilIdle()
        assertEquals(AuthMethod.Password, state.message?.retryMethod)
    }

    @Test
    fun `dismissing a message clears it`() = test {
        repository.passwordResult = { AuthResult.InvalidCredentials }
        enterValidCredentials()
        viewModel.onLoginClick()
        advanceUntilIdle()

        viewModel.onDismissMessage()
        assertNull(state.message)
    }

    // endregion

    // region Lockout

    @Test
    fun `five failed attempts lock out for five minutes`() = test {
        repository.passwordResult = { AuthResult.InvalidCredentials }
        enterValidCredentials()

        repeat(4) {
            viewModel.onLoginClick()
            advanceTimeBy(NETWORK_DELAY_MS + 1)
            assertEquals(LoginMessage.InvalidCredentials, state.message)
            assertFalse(state.isLockedOut)
        }
        viewModel.onLoginClick()
        advanceTimeBy(NETWORK_DELAY_MS + 1)

        assertTrue(state.isLockedOut)
        assertFalse(state.isLoginEnabled)
        assertEquals(LoginMessage.LockedOut(5), state.message)

        // Taps while locked do not hit the backend.
        viewModel.onLoginClick()
        runCurrent()
        assertEquals(5, repository.passwordCalls.size)

        // Lockout message can't be dismissed while active.
        viewModel.onDismissMessage()
        assertTrue(state.message is LoginMessage.LockedOut)

        advanceTimeBy(5.minutes.inWholeMilliseconds + 1)
        assertFalse(state.isLockedOut)
        assertNull(state.message)
        assertTrue(state.isLoginEnabled)
    }

    @Test
    fun `lockout message reports remaining minutes rounded up`() = test {
        repository.passwordResult = { AuthResult.InvalidCredentials }
        enterValidCredentials()
        repeat(5) {
            viewModel.onLoginClick()
            advanceTimeBy(NETWORK_DELAY_MS + 1)
        }
        advanceTimeBy(3.minutes.inWholeMilliseconds + 30_000)
        viewModel.onLoginClick()
        assertEquals(LoginMessage.LockedOut(2), state.message)
    }

    @Test
    fun `successful login resets the failed attempt counter`() = test {
        enterValidCredentials()
        repository.passwordResult = { AuthResult.InvalidCredentials }
        repeat(4) {
            viewModel.onLoginClick()
            advanceUntilIdle()
        }
        repository.passwordResult = { AuthResult.Success(sessionFor(it)) }
        viewModel.onLoginClick()
        advanceUntilIdle()
        viewModel.onLoginHandled()

        repository.passwordResult = { AuthResult.InvalidCredentials }
        viewModel.onPasswordChange("again")
        viewModel.onLoginClick()
        advanceUntilIdle()
        assertFalse(state.isLockedOut)
        assertEquals(LoginMessage.InvalidCredentials, state.message)
    }

    // endregion

    // region Remember me / session

    @Test
    fun `remember me requests the extended session and stores it`() = test {
        enterValidCredentials()
        viewModel.onRememberMeChange(true)
        viewModel.onLoginClick()
        advanceUntilIdle()

        assertEquals(30.days, repository.passwordCalls.single().third)
        assertEquals(30.days, storage.session?.duration)
    }

    @Test
    fun `without remember me the standard session is used`() = test {
        enterValidCredentials()
        viewModel.onLoginClick()
        advanceUntilIdle()

        assertEquals(12.hours, repository.passwordCalls.single().third)
        assertEquals(12.hours, storage.session?.duration)
    }

    @Test
    fun `password is dropped from state after login is handled`() = test {
        enterValidCredentials()
        viewModel.onLoginClick()
        advanceUntilIdle()
        viewModel.onLoginHandled()

        assertEquals("", state.password)
        assertFalse(state.isLoggedIn)
    }

    @Test
    fun `ui state never prints the password`() {
        viewModel.onPasswordChange("super-secret")
        assertFalse(state.toString().contains("super-secret"))
    }

    // endregion

    // region Passkey

    @Test
    fun `no passkey shows a short message and password login stays available`() = test {
        passkey.result = PasskeyResult.NoPasskey
        enterValidCredentials()

        viewModel.onPasskeyClick()
        advanceUntilIdle()

        assertEquals(LoginMessage.PasskeyUnavailable, state.message)
        assertFalse(state.isLoading)
        assertTrue(state.isLoginEnabled)
    }

    @Test
    fun `cancelled passkey prompt shows a short message`() = test {
        passkey.result = PasskeyResult.Cancelled
        viewModel.onPasskeyClick()
        advanceUntilIdle()

        assertEquals(LoginMessage.PasskeyCancelled, state.message)
        assertFalse(state.isLoggedIn)
        assertTrue(repository.passkeyCalls.isEmpty())
    }

    @Test
    fun `passkey success logs in`() = test {
        passkey.result = PasskeyResult.Success("{assertion}")
        viewModel.onPasskeyClick()
        advanceUntilIdle()

        assertEquals(listOf("{assertion}"), repository.passkeyCalls)
        assertTrue(state.isLoggedIn)
        assertTrue(analytics.names.contains("login_success:passkey"))
    }

    // endregion

    // region Social

    @Test
    fun `social success logs in`() = test {
        viewModel.onSocialClick(SocialProvider.Apple)
        advanceUntilIdle()

        assertTrue(state.isLoggedIn)
        assertEquals(listOf(SocialProvider.Apple to false), repository.socialCalls)
    }

    @Test
    fun `social cancel shows a dismissible message`() = test {
        social.result = SocialSignInResult.Cancelled
        viewModel.onSocialClick(SocialProvider.Google)
        advanceUntilIdle()

        assertEquals(LoginMessage.SocialCancelled(SocialProvider.Google), state.message)
        viewModel.onDismissMessage()
        assertNull(state.message)
    }

    @Test
    fun `social failure shows a message`() = test {
        social.result = SocialSignInResult.Failure
        viewModel.onSocialClick(SocialProvider.Apple)
        advanceUntilIdle()
        assertEquals(LoginMessage.SocialFailed(SocialProvider.Apple), state.message)
    }

    @Test
    fun `matching email asks for confirmation before linking and links on confirm`() = test {
        repository.socialResults.add(AuthResult.LinkRequired(SocialProvider.Google, "user@example.com"))

        viewModel.onSocialClick(SocialProvider.Google)
        advanceUntilIdle()

        assertEquals(PendingLink(SocialProvider.Google, "user@example.com"), state.pendingLink)
        assertFalse(state.isLoggedIn)
        assertFalse(state.isLoading)

        viewModel.onConfirmLink()
        advanceUntilIdle()

        assertNull(state.pendingLink)
        assertTrue(state.isLoggedIn)
        assertEquals(
            listOf(SocialProvider.Google to false, SocialProvider.Google to true),
            repository.socialCalls,
        )
    }

    @Test
    fun `declining the link does not log in`() = test {
        repository.socialResults.add(AuthResult.LinkRequired(SocialProvider.Google, "user@example.com"))
        viewModel.onSocialClick(SocialProvider.Google)
        advanceUntilIdle()

        viewModel.onDismissLink()
        viewModel.onConfirmLink() // no-op after dismiss
        advanceUntilIdle()

        assertNull(state.pendingLink)
        assertFalse(state.isLoggedIn)
        assertEquals(1, repository.socialCalls.size)
    }

    // endregion

    // region Analytics

    @Test
    fun `analytics track attempt, failure and success with method`() = test {
        repository.passwordResult = { AuthResult.InvalidCredentials }
        enterValidCredentials()
        viewModel.onLoginClick()
        advanceUntilIdle()
        repository.passwordResult = { AuthResult.Success(sessionFor(it)) }
        viewModel.onLoginClick()
        advanceUntilIdle()

        assertEquals(
            listOf(
                "login_attempt:password",
                "login_failure:password",
                "login_attempt:password",
                "login_success:password",
            ),
            analytics.names,
        )
    }

    @Test
    fun `analytics track forgot password and sign up taps`() {
        viewModel.onForgotPasswordClick()
        viewModel.onSignUpClick()
        assertEquals(listOf("forgot_password_tapped", "sign_up_tapped"), analytics.names)
    }

    @Test
    fun `analytics never include the email or password`() = test {
        enterValidCredentials()
        viewModel.onLoginClick()
        advanceUntilIdle()
        val dump = analytics.events.joinToString { it.name + it.params }
        assertFalse(dump.contains("user@example.com"))
        assertFalse(dump.contains("hunter2"))
    }

    // endregion
}
