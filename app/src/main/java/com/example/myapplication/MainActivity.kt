package com.example.myapplication

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.myapplication.ui.ForgotPasswordPlaceholderScreen
import com.example.myapplication.ui.HomePlaceholderScreen
import com.example.myapplication.ui.login.LoginRoute
import com.example.myapplication.ui.login.LoginViewModel
import com.example.myapplication.ui.theme.MyApplicationTheme
import java.text.DateFormat
import java.util.Date

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // The login design is dark-only: light system-bar icons on a transparent, edge-to-edge window.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val container = (application as MainApplication).container
        setContent {
            MyApplicationTheme(darkTheme = true) {
                AppNavigation(container)
            }
        }
    }
}

private object Routes {
    const val LOGIN = "login"
    const val FORGOT_PASSWORD = "forgot_password"
    const val HOME = "home"
}

/** Minimal state-based navigation; the login screen is the start destination. */
@Composable
private fun AppNavigation(container: AppContainer) {
    var route by rememberSaveable { mutableStateOf(Routes.LOGIN) }
    var forgotPasswordEmail by rememberSaveable { mutableStateOf("") }

    val loginViewModel: LoginViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                LoginViewModel(
                    authRepository = container.authRepository,
                    passkeyAuthenticator = container.passkeyAuthenticator,
                    socialSignInClient = container.socialSignInClient,
                    tokenStorage = container.tokenStorage,
                    analytics = container.analytics,
                    sessionConfig = container.sessionConfig,
                    lockoutConfig = container.lockoutConfig,
                )
            }
        },
    )

    BackHandler(enabled = route == Routes.FORGOT_PASSWORD) { route = Routes.LOGIN }

    when (route) {
        Routes.FORGOT_PASSWORD -> ForgotPasswordPlaceholderScreen(
            prefilledEmail = forgotPasswordEmail,
            onBack = { route = Routes.LOGIN },
        )
        Routes.HOME -> HomePlaceholderScreen(
            sessionExpiry = container.tokenStorage.load()?.let {
                DateFormat.getDateTimeInstance().format(Date(it.expiresAtMillis))
            },
            onSignOut = {
                container.tokenStorage.clear()
                route = Routes.LOGIN
            },
        )
        else -> LoginRoute(
            viewModel = loginViewModel,
            onLoggedIn = { route = Routes.HOME },
            onNavigateToForgotPassword = { email ->
                forgotPasswordEmail = email
                route = Routes.FORGOT_PASSWORD
            },
        )
    }
}
