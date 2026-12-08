package com.example.myapplication

import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.di.AppContainer
import com.example.myapplication.ui.common.openUrlInCustomTab
import com.example.myapplication.ui.login.LoginRoute
import com.example.myapplication.ui.login.LoginViewModel
import com.example.myapplication.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val container: AppContainer
        get() = (application as LoginApplication).container

    override fun onCreate(savedInstanceState: Bundle?) {
        // The app is dark-only, so always request light system-bar icons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        container.activityHolder.attach(this)
        setContent {
            MyApplicationTheme {
                AppRoot(container)
            }
        }
    }

    override fun onDestroy() {
        container.activityHolder.detach(this)
        super.onDestroy()
    }
}

/** Minimal app navigation: the login screen is the start destination. */
@Composable
private fun AppRoot(container: AppContainer) {
    val context = LocalContext.current
    var signedIn by rememberSaveable { mutableStateOf(false) }
    if (signedIn) {
        SignedInPlaceholder()
    } else {
        LoginRoute(
            viewModel = viewModel<LoginViewModel>(factory = container.loginViewModelFactory),
            onLoginSuccess = { signedIn = true },
            onForgotPassword = { _ ->
                // TODO(SCRUM-1): navigate to the password-reset flow (out of scope), passing the email.
                Toast.makeText(context, R.string.login_forgot_password_unavailable, Toast.LENGTH_SHORT).show()
            },
            onOpenSignUp = { url ->
                if (!openUrlInCustomTab(context, url)) {
                    Toast.makeText(context, R.string.login_cannot_open_link, Toast.LENGTH_SHORT).show()
                }
            },
        )
    }
}

/** TODO(SCRUM-1): replace with the real post-login destination. */
@Composable
private fun SignedInPlaceholder() {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.home_signed_in), style = MaterialTheme.typography.headlineMedium)
        }
    }
}
