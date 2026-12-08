package com.example.myapplication.ui.login

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.myapplication.R
import com.example.myapplication.auth.domain.AuthMethod
import com.example.myapplication.auth.domain.SocialProvider
import com.example.myapplication.ui.theme.ColorTokens
import com.example.myapplication.ui.theme.DimenTokens
import com.example.myapplication.ui.theme.MyApplicationTheme

/** Stateful entry point: wires [LoginViewModel] to [LoginScreen] and forwards one-shot events. */
@Composable
fun LoginRoute(
    viewModel: LoginViewModel,
    onLoginSuccess: () -> Unit,
    onForgotPassword: (email: String) -> Unit,
    onOpenSignUp: (url: String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    LoginEvent.LoginSucceeded -> onLoginSuccess()
                    is LoginEvent.NavigateToForgotPassword -> onForgotPassword(event.email)
                    is LoginEvent.OpenSignUp -> onOpenSignUp(event.url)
                }
            }
        }
    }
    // Built once per ViewModel so recompositions don't allocate a new (unequal) actions object.
    val actions = remember(viewModel) {
        LoginActions(
            onEmailChange = viewModel::onEmailChange,
            onEmailFocusLost = viewModel::onEmailFocusLost,
            onPasswordChange = viewModel::onPasswordChange,
            onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
            onRememberMeChange = viewModel::onRememberMeChange,
            onForgotPassword = viewModel::onForgotPasswordClick,
            onLogin = viewModel::onLoginClick,
            onPasskey = viewModel::onPasskeyClick,
            onSocial = viewModel::onSocialClick,
            onSignUp = viewModel::onSignUpClick,
            onDismissBanner = viewModel::onDismissBanner,
            onRetry = viewModel::onRetry,
            onConfirmAccountLink = viewModel::onConfirmAccountLink,
            onDeclineAccountLink = viewModel::onDeclineAccountLink,
            onDismissSecondaryBanner = viewModel::onDismissSecondaryBanner,
        )
    }
    LoginScreen(state = state, actions = actions)
}

@Immutable
class LoginActions(
    val onEmailChange: (String) -> Unit = {},
    val onEmailFocusLost: () -> Unit = {},
    val onPasswordChange: (String) -> Unit = {},
    val onTogglePasswordVisibility: () -> Unit = {},
    val onRememberMeChange: (Boolean) -> Unit = {},
    val onForgotPassword: () -> Unit = {},
    val onLogin: () -> Unit = {},
    val onPasskey: () -> Unit = {},
    val onSocial: (SocialProvider) -> Unit = {},
    val onSignUp: () -> Unit = {},
    val onDismissBanner: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onConfirmAccountLink: () -> Unit = {},
    val onDeclineAccountLink: () -> Unit = {},
    val onDismissSecondaryBanner: () -> Unit = {},
)

/** Stateless "Welcome back" screen. */
@Composable
fun LoginScreen(
    state: LoginUiState,
    actions: LoginActions,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        // Insets (status/nav bars, cutouts and the IME) shrink the viewport; the content scrolls
        // inside it, so focused fields are brought into view above the keyboard.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = DimenTokens.ScreenHorizontalPadding,
                    vertical = DimenTokens.ScreenVerticalPadding,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = DimenTokens.ContentMaxWidth)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Header()
                Spacer(Modifier.height(DimenTokens.SpacingXl))
                CredentialFields(state, actions)
                Spacer(Modifier.height(DimenTokens.SpacingS))
                RememberMeAndForgotRow(state, actions)
                Spacer(Modifier.height(DimenTokens.SpacingM))
                state.banner?.let { banner ->
                    MessageBanner(banner, actions.onRetry, actions.onDismissBanner)
                    Spacer(Modifier.height(DimenTokens.SpacingM))
                }
                state.secondaryBanner?.let { banner ->
                    MessageBanner(banner, actions.onRetry, actions.onDismissSecondaryBanner)
                    Spacer(Modifier.height(DimenTokens.SpacingM))
                }
                LoginButton(state, actions.onLogin)
                Spacer(Modifier.height(DimenTokens.SpacingM))
                SecondaryButton(
                    text = stringResource(R.string.login_passkey),
                    icon = Icons.Outlined.Key,
                    loading = state.inProgress == AuthMethod.PASSKEY,
                    enabled = !state.isLoading,
                    onClick = actions.onPasskey,
                )
                OrDivider()
                SecondaryButton(
                    // TODO(SCRUM-1): use the official Google/Apple branded buttons/logos from the
                    //  Stitch design (brand assets must follow each provider's guidelines).
                    text = stringResource(R.string.login_continue_google),
                    loading = state.inProgress == AuthMethod.GOOGLE,
                    enabled = !state.isLoading,
                    onClick = { actions.onSocial(SocialProvider.GOOGLE) },
                )
                Spacer(Modifier.height(DimenTokens.SpacingM))
                SecondaryButton(
                    text = stringResource(R.string.login_continue_apple),
                    loading = state.inProgress == AuthMethod.APPLE,
                    enabled = !state.isLoading,
                    onClick = { actions.onSocial(SocialProvider.APPLE) },
                )
                Spacer(Modifier.height(DimenTokens.SpacingL))
                SignUpRow(actions.onSignUp)
            }
        }
    }

    state.pendingAccountLink?.let { link ->
        AccountLinkDialog(link, actions)
    }
}

@Composable
private fun Header() {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(DimenTokens.HeaderIconContainer),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = stringResource(R.string.login_shield_content_description),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(DimenTokens.HeaderIcon),
            )
        }
    }
    Spacer(Modifier.height(DimenTokens.SpacingL))
    Text(
        text = stringResource(R.string.login_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(DimenTokens.SpacingS))
    Text(
        text = stringResource(R.string.login_subtitle),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun CredentialFields(state: LoginUiState, actions: LoginActions) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var emailHadFocus by remember { mutableStateOf(false) }
    val emailError = stringResource(R.string.login_email_invalid)

    OutlinedTextField(
        value = state.email,
        onValueChange = actions.onEmailChange,
        label = { Text(stringResource(R.string.login_email_label)) },
        placeholder = { Text(stringResource(R.string.login_email_placeholder)) },
        leadingIcon = {
            Icon(Icons.Outlined.Mail, contentDescription = stringResource(R.string.login_email_icon_content_description))
        },
        isError = state.showEmailError,
        supportingText = if (state.showEmailError) {
            { Text(emailError) }
        } else {
            null
        },
        singleLine = true,
        readOnly = state.isLoading,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focus ->
                if (emailHadFocus && !focus.isFocused) actions.onEmailFocusLost()
                emailHadFocus = focus.isFocused
            }
            .semantics { contentType = ContentType.Username + ContentType.EmailAddress },
    )
    Spacer(Modifier.height(DimenTokens.SpacingM))
    OutlinedTextField(
        value = state.password,
        onValueChange = actions.onPasswordChange,
        label = { Text(stringResource(R.string.login_password_label)) },
        placeholder = { Text(stringResource(R.string.login_password_placeholder)) },
        leadingIcon = {
            Icon(Icons.Outlined.Lock, contentDescription = stringResource(R.string.login_password_icon_content_description))
        },
        trailingIcon = {
            IconButton(onClick = actions.onTogglePasswordVisibility) {
                Icon(
                    imageVector = if (state.isPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = stringResource(
                        if (state.isPasswordVisible) R.string.login_hide_password else R.string.login_show_password
                    ),
                )
            }
        },
        visualTransformation = if (state.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        readOnly = state.isLoading,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = {
            if (state.isLoginEnabled) {
                keyboard?.hide()
                actions.onLogin()
            }
        }),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentType = ContentType.Password },
    )
}

@Composable
private fun RememberMeAndForgotRow(state: LoginUiState, actions: LoginActions) {
    // FlowRow so the two controls wrap instead of clipping at large font scales.
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.Center,
    ) {
        // Whole row (checkbox + label) is one toggleable target for touch and TalkBack.
        Row(
            modifier = Modifier
                .heightIn(min = DimenTokens.MinTouchTarget)
                .toggleable(
                    value = state.rememberMe,
                    // Locked while a request runs: the session length is fixed when it starts.
                    enabled = !state.isLoading,
                    role = Role.Checkbox,
                    onValueChange = actions.onRememberMeChange,
                )
                .padding(end = DimenTokens.SpacingS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = state.rememberMe, onCheckedChange = null, enabled = !state.isLoading)
            Spacer(Modifier.width(DimenTokens.SpacingS))
            Text(
                text = stringResource(R.string.login_remember_me),
                style = MaterialTheme.typography.bodyLarge,
                color = if (state.isLoading) ColorTokens.DisabledContent else MaterialTheme.colorScheme.onSurface,
            )
        }
        TextButton(
            onClick = actions.onForgotPassword,
            modifier = Modifier.heightIn(min = DimenTokens.MinTouchTarget),
        ) {
            Text(stringResource(R.string.login_forgot_password))
        }
    }
}

@Composable
private fun LoginButton(state: LoginUiState, onClick: () -> Unit) {
    val loading = state.inProgress == AuthMethod.PASSWORD
    val loadingDescription = stringResource(R.string.login_in_progress)
    Button(
        onClick = onClick,
        enabled = state.isLoginEnabled,
        colors = ButtonDefaults.buttonColors(
            disabledContainerColor = ColorTokens.DisabledContainer,
            disabledContentColor = ColorTokens.DisabledContent,
        ),
        border = if (state.isLoginEnabled) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = DimenTokens.ButtonHeight),
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = LocalContentColor.current,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .size(DimenTokens.InlineIcon + 2.dp)
                    .semantics { contentDescription = loadingDescription },
            )
        } else {
            Text(stringResource(R.string.login_button), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SecondaryButton(
    text: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
) {
    val loadingDescription = stringResource(R.string.login_in_progress)
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface,
            disabledContentColor = ColorTokens.DisabledContent,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = DimenTokens.ButtonHeight),
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = LocalContentColor.current,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .size(DimenTokens.InlineIcon + 2.dp)
                    .semantics { contentDescription = loadingDescription },
            )
        } else {
            if (icon != null) {
                // Decorative: the button text already describes the action.
                Icon(icon, contentDescription = null, modifier = Modifier.size(DimenTokens.InlineIcon))
                Spacer(Modifier.width(DimenTokens.SpacingS))
            }
            Text(text, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun OrDivider() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = DimenTokens.SpacingL),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
        Text(
            text = stringResource(R.string.login_divider_or),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = DimenTokens.SpacingM),
        )
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun SignUpRow(onSignUp: () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.login_no_account),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
        TextButton(onClick = onSignUp, modifier = Modifier.heightIn(min = DimenTokens.MinTouchTarget)) {
            Text(stringResource(R.string.login_sign_up), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.width(DimenTokens.SpacingXs))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                // Merged into the button: TalkBack reads "Sign up, opens in browser".
                contentDescription = stringResource(R.string.login_opens_in_browser),
                modifier = Modifier.size(DimenTokens.InlineIcon),
            )
        }
    }
}

@Composable
private fun MessageBanner(banner: LoginBanner, onRetry: () -> Unit, onDismiss: () -> Unit) {
    val isError = when (banner) {
        LoginBanner.InvalidCredentials, is LoginBanner.NetworkError,
        is LoginBanner.ServerError, is LoginBanner.LockedOut -> true
        else -> false
    }
    val container = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val content = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
    Surface(
        color = container,
        contentColor = content,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = DimenTokens.SpacingM),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = bannerText(banner),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = DimenTokens.SpacingM)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (banner.retryable) {
                TextButton(
                    onClick = onRetry,
                    colors = ButtonDefaults.textButtonColors(contentColor = content),
                    modifier = Modifier.heightIn(min = DimenTokens.MinTouchTarget),
                ) {
                    Text(stringResource(R.string.login_retry))
                }
            }
            if (banner !is LoginBanner.LockedOut) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.login_dismiss))
                }
            } else {
                Spacer(Modifier.width(DimenTokens.SpacingM))
            }
        }
    }
}

@Composable
private fun bannerText(banner: LoginBanner): String = when (banner) {
    LoginBanner.InvalidCredentials -> stringResource(R.string.login_error_invalid_credentials)
    is LoginBanner.NetworkError -> stringResource(R.string.login_error_network)
    is LoginBanner.ServerError -> stringResource(R.string.login_error_server)
    is LoginBanner.LockedOut ->
        pluralStringResource(R.plurals.login_error_locked_out, banner.minutes.toInt(), banner.minutes)
    LoginBanner.PasskeyNotFound -> stringResource(R.string.login_passkey_not_found)
    LoginBanner.PasskeyCancelled -> stringResource(R.string.login_passkey_cancelled)
    LoginBanner.PasskeyFailed -> stringResource(R.string.login_passkey_failed)
    is LoginBanner.SocialCancelled -> stringResource(R.string.login_social_cancelled, providerName(banner.provider))
    is LoginBanner.SocialFailed -> stringResource(R.string.login_social_failed, providerName(banner.provider))
}

@Composable
private fun providerName(provider: SocialProvider): String = stringResource(
    when (provider) {
        SocialProvider.GOOGLE -> R.string.provider_google
        SocialProvider.APPLE -> R.string.provider_apple
    }
)

@Composable
private fun AccountLinkDialog(link: PendingAccountLink, actions: LoginActions) {
    val provider = providerName(link.provider)
    AlertDialog(
        onDismissRequest = actions.onDeclineAccountLink,
        title = { Text(stringResource(R.string.login_link_title, provider)) },
        text = { Text(stringResource(R.string.login_link_message, provider, link.email)) },
        confirmButton = {
            TextButton(onClick = actions.onConfirmAccountLink) { Text(stringResource(R.string.login_link_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = actions.onDeclineAccountLink) { Text(stringResource(R.string.login_link_cancel)) }
        },
    )
}

@Preview(name = "Empty", showBackground = true, backgroundColor = 0xFF0E1116)
@Composable
private fun LoginScreenPreview() {
    MyApplicationTheme { LoginScreen(LoginUiState(), LoginActions()) }
}

@Preview(name = "Error, font 1.5x", fontScale = 1.5f, showBackground = true, backgroundColor = 0xFF0E1116)
@Composable
private fun LoginScreenErrorPreview() {
    MyApplicationTheme {
        LoginScreen(
            LoginUiState(
                email = "name@example",
                password = "secret",
                showEmailError = true,
                banner = LoginBanner.NetworkError(AuthMethod.PASSWORD),
            ),
            LoginActions(),
        )
    }
}
