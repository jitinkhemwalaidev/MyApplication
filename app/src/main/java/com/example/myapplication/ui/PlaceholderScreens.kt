package com.example.myapplication.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.myapplication.R

/** Post-login placeholder; the real home screen is outside SCRUM-1. */
@Composable
fun HomePlaceholderScreen(sessionExpiry: String?, onSignOut: () -> Unit) {
    PlaceholderScaffold(
        title = stringResource(R.string.home_title),
        body = sessionExpiry?.let { stringResource(R.string.home_session_expires, it) },
        buttonText = stringResource(R.string.home_sign_out),
        onButtonClick = onSignOut,
    )
}

/**
 * Stub of the password-reset route (out of scope for SCRUM-1). Receives the typed email so the real
 * flow can prefill it.
 *
 * TODO(SCRUM-1): Replace with the real password reset flow when it is built.
 */
@Composable
fun ForgotPasswordPlaceholderScreen(prefilledEmail: String, onBack: () -> Unit) {
    PlaceholderScaffold(
        title = stringResource(R.string.forgot_title),
        body = stringResource(R.string.forgot_placeholder, prefilledEmail),
        buttonText = stringResource(R.string.forgot_back),
        onButtonClick = onBack,
    )
}

@Composable
private fun PlaceholderScaffold(title: String, body: String?, buttonText: String, onButtonClick: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        if (body != null) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Button(onClick = onButtonClick) { Text(buttonText) }
    }
}
