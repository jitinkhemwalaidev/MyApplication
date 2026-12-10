package com.example.myapplication.ui.login

import android.content.ActivityNotFoundException
import android.content.Context
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.R
import com.example.myapplication.auth.AuthUrls

/**
 * Stateful entry point: connects [LoginViewModel] to [LoginScreen] and performs side effects
 * (navigation, Custom Tab, autofill commit).
 */
@Composable
fun LoginRoute(
    viewModel: LoginViewModel,
    onLoggedIn: () -> Unit,
    onNavigateToForgotPassword: (prefilledEmail: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val autofillManager = LocalAutofillManager.current

    LaunchedEffect(state.isLoggedIn) {
        if (state.isLoggedIn) {
            // Lets the autofill service offer to save the credentials that just worked.
            autofillManager?.commit()
            viewModel.onLoginHandled()
            onLoggedIn()
        }
    }

    val actions = remember(viewModel) {
        LoginActions(
            onEmailChange = viewModel::onEmailChange,
            onEmailFocusLost = viewModel::onEmailFocusLost,
            onPasswordChange = viewModel::onPasswordChange,
            onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
            onRememberMeChange = viewModel::onRememberMeChange,
            onForgotPasswordClick = {
                viewModel.onForgotPasswordClick()
                onNavigateToForgotPassword(viewModel.uiState.value.email.trim())
            },
            onLoginClick = viewModel::onLoginClick,
            onPasskeyClick = viewModel::onPasskeyClick,
            onSocialClick = viewModel::onSocialClick,
            onSignUpClick = {
                viewModel.onSignUpClick()
                openInCustomTab(context, AuthUrls.SIGN_UP_URL)
            },
            onRetry = viewModel::onRetry,
            onDismissMessage = viewModel::onDismissMessage,
            onConfirmLink = viewModel::onConfirmLink,
            onDismissLink = viewModel::onDismissLink,
        )
    }

    LoginScreen(state = state, actions = actions, modifier = modifier)
}

private fun openInCustomTab(context: Context, url: String) {
    try {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
            .launchUrl(context, url.toUri())
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, R.string.login_browser_unavailable, Toast.LENGTH_SHORT).show()
    }
}
