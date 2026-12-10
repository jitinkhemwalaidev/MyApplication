package com.example.myapplication.ui.login

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.autofill.contentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.R
import com.example.myapplication.auth.AuthMethod
import com.example.myapplication.auth.SocialProvider
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.ui.theme.extendedColors

/** All user actions of the login screen, so [LoginScreen] stays stateless and previewable. */
data class LoginActions(
    val onEmailChange: (String) -> Unit = {},
    val onEmailFocusLost: () -> Unit = {},
    val onPasswordChange: (String) -> Unit = {},
    val onTogglePasswordVisibility: () -> Unit = {},
    val onRememberMeChange: (Boolean) -> Unit = {},
    val onForgotPasswordClick: () -> Unit = {},
    val onLoginClick: () -> Unit = {},
    val onPasskeyClick: () -> Unit = {},
    val onSocialClick: (SocialProvider) -> Unit = {},
    val onSignUpClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onDismissMessage: () -> Unit = {},
    val onConfirmLink: () -> Unit = {},
    val onDismissLink: () -> Unit = {},
)

private val ContentMaxWidth = 480.dp
private val FieldShape = RoundedCornerShape(12.dp)

@Composable
fun LoginScreen(
    state: LoginUiState,
    actions: LoginActions,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val glow = MaterialTheme.extendedColors.glow

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .drawBehind {
                // Faint indigo glow behind the logo.
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glow, Color.Transparent),
                        center = Offset(size.width / 2f, 80.dp.toPx()),
                        radius = size.width * 0.75f,
                    ),
                    radius = size.width * 0.75f,
                    center = Offset(size.width / 2f, 80.dp.toPx()),
                )
            },
    ) {
        // safeDrawing includes status/nav bars, display cutouts and the IME, so content scrolls above the keyboard.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                LoginForm(state, actions)
            }
        }
    }

    state.pendingLink?.let { link ->
        LinkAccountDialog(link, onConfirm = actions.onConfirmLink, onDismiss = actions.onDismissLink)
    }
}

@Composable
private fun LoginForm(state: LoginUiState, actions: LoginActions) {
    val colors = MaterialTheme.colorScheme
    val ext = MaterialTheme.extendedColors
    val focusManager = LocalFocusManager.current

    Spacer(Modifier.height(16.dp))
    LogoTile()
    Spacer(Modifier.height(20.dp))
    Text(
        text = stringResource(R.string.login_title),
        style = MaterialTheme.typography.headlineMedium,
        color = colors.onBackground,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.login_subtitle),
        style = MaterialTheme.typography.bodyLarge.copy(letterSpacing = 0.sp),
        color = colors.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(28.dp))

    // Email
    var emailHadFocus by remember { mutableStateOf(false) }
    val emailErrorText = state.emailError?.let { stringResource(R.string.login_email_error_invalid) }
    LoginTextField(
        value = state.email,
        onValueChange = actions.onEmailChange,
        label = stringResource(R.string.login_email_label),
        placeholder = stringResource(R.string.login_email_placeholder),
        leadingIcon = R.drawable.ic_mail,
        autofillType = ContentType.EmailAddress + ContentType.Username,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
        errorText = emailErrorText,
        enabled = !state.isLoading,
        modifier = Modifier.onFocusChanged {
            if (emailHadFocus && !it.isFocused) actions.onEmailFocusLost()
            emailHadFocus = it.isFocused
        },
    )
    Spacer(Modifier.height(16.dp))

    // Password
    LoginTextField(
        value = state.password,
        onValueChange = actions.onPasswordChange,
        label = stringResource(R.string.login_password_label),
        placeholder = stringResource(R.string.login_password_placeholder),
        leadingIcon = R.drawable.ic_lock,
        autofillType = ContentType.Password,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = {
            focusManager.clearFocus()
            if (state.isLoginEnabled) actions.onLoginClick()
        }),
        visualTransformation = if (state.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        enabled = !state.isLoading,
        trailing = {
            IconButton(onClick = actions.onTogglePasswordVisibility) {
                Icon(
                    painter = painterResource(
                        if (state.isPasswordVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility,
                    ),
                    contentDescription = stringResource(
                        if (state.isPasswordVisible) R.string.login_hide_password else R.string.login_show_password,
                    ),
                    tint = ext.fieldIcon,
                    modifier = Modifier.size(22.dp),
                )
            }
        },
    )
    Spacer(Modifier.height(12.dp))

    RememberMeRow(
        rememberMe = state.rememberMe,
        onRememberMeChange = actions.onRememberMeChange,
        onForgotPasswordClick = actions.onForgotPasswordClick,
    )

    state.message?.let { message ->
        Spacer(Modifier.height(12.dp))
        MessageBanner(message, onRetry = actions.onRetry, onDismiss = actions.onDismissMessage)
    }
    Spacer(Modifier.height(24.dp))

    LoginButton(
        enabled = state.isLoginEnabled,
        loading = state.loadingMethod == AuthMethod.Password,
        onClick = actions.onLoginClick,
    )
    Spacer(Modifier.height(4.dp))
    PasskeyPill(
        enabled = state.areAlternativeMethodsEnabled,
        loading = state.loadingMethod == AuthMethod.Passkey,
        onClick = actions.onPasskeyClick,
    )
    Spacer(Modifier.height(20.dp))
    OrDivider()
    Spacer(Modifier.height(24.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        SocialButton(
            label = stringResource(R.string.login_google),
            description = stringResource(R.string.login_continue_with_google),
            icon = R.drawable.ic_google,
            iconTint = Color.Unspecified,
            enabled = state.areAlternativeMethodsEnabled,
            loading = state.loadingMethod == AuthMethod.Google,
            onClick = { actions.onSocialClick(SocialProvider.Google) },
            modifier = Modifier.weight(1f),
        )
        SocialButton(
            label = stringResource(R.string.login_apple),
            description = stringResource(R.string.login_continue_with_apple),
            icon = R.drawable.ic_apple,
            iconTint = colors.onSurface,
            enabled = state.areAlternativeMethodsEnabled,
            loading = state.loadingMethod == AuthMethod.Apple,
            onClick = { actions.onSocialClick(SocialProvider.Apple) },
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(40.dp))
    SignUpFooter(onSignUpClick = actions.onSignUpClick)
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun LogoTile() {
    val logoGlow = MaterialTheme.extendedColors.logoGlow
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(52.dp)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(logoGlow.copy(alpha = 0.35f), Color.Transparent),
                        radius = size.width,
                    ),
                    radius = size.width,
                )
            }
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_shield_lock),
            contentDescription = stringResource(R.string.login_logo_description),
            tint = Color.Unspecified,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun LoginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    @DrawableRes leadingIcon: Int,
    autofillType: ContentType,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    modifier: Modifier = Modifier,
    errorText: String? = null,
    enabled: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val ext = MaterialTheme.extendedColors
    val textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface, letterSpacing = 0.sp)

    Column(Modifier.fillMaxWidth()) {
        // The visible label is announced as the field's description instead (avoids a duplicate TalkBack stop).
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = ext.label,
            modifier = Modifier.clearAndSetSemantics { },
        )
        Spacer(Modifier.height(8.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = textStyle,
            cursorBrush = SolidColor(ext.accent),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            modifier = modifier
                .fillMaxWidth()
                .contentType(autofillType) // autofill: email/username or password
                .semantics {
                    contentDescription = label
                    if (errorText != null) error(errorText)
                },
            decorationBox = { innerTextField ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(FieldShape)
                        .background(colors.surfaceContainerHighest)
                        .then(if (errorText != null) Modifier.border(1.dp, colors.error, FieldShape) else Modifier)
                        .padding(start = 16.dp, end = if (trailing != null) 4.dp else 16.dp),
                ) {
                    Icon(
                        painter = painterResource(leadingIcon),
                        contentDescription = null, // decorative: the field itself carries the label
                        tint = ext.fieldIcon,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 14.dp),
                    ) {
                        if (value.isEmpty()) {
                            Text(text = placeholder, style = textStyle, color = ext.placeholder, maxLines = 1)
                        }
                        innerTextField()
                    }
                    trailing?.invoke()
                }
            },
        )
        if (errorText != null) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_error),
                    contentDescription = null,
                    tint = colors.error,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                    color = colors.error,
                    // Read via the field's error semantics; avoid a second announcement.
                    modifier = Modifier.clearAndSetSemantics { },
                )
            }
        }
    }
}

@Composable
private fun RememberMeRow(
    rememberMe: Boolean,
    onRememberMeChange: (Boolean) -> Unit,
    onForgotPasswordClick: () -> Unit,
) {
    val ext = MaterialTheme.extendedColors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        // Whole row (box + label) toggles, with a ≥ 48dp touch target.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .toggleable(value = rememberMe, role = Role.Checkbox, onValueChange = onRememberMeChange),
        ) {
            BrandCheckbox(checked = rememberMe)
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.login_remember_me),
                style = MaterialTheme.typography.bodyLarge.copy(letterSpacing = 0.sp),
                color = ext.label,
            )
        }
        TextButton(onClick = onForgotPasswordClick) {
            Text(
                text = stringResource(R.string.login_forgot_password),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = ext.accent,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
private fun BrandCheckbox(checked: Boolean) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(5.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(20.dp)
            .clip(shape)
            .background(if (checked) colors.primary else colors.outlineVariant)
            // Outline added vs. design so the unchecked box meets 3:1 non-text contrast.
            .then(if (checked) Modifier else Modifier.border(1.5.dp, colors.outline, shape)),
    ) {
        if (checked) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null, // state is exposed by the toggleable row
                tint = colors.onPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun MessageBanner(message: LoginMessage, onRetry: () -> Unit, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.errorContainer,
        contentColor = colors.onErrorContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_error),
                contentDescription = null,
                tint = colors.error,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = messageText(message),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 10.dp),
            )
            if (message.retryMethod != null) {
                TextButton(onClick = onRetry) {
                    Text(
                        text = stringResource(R.string.login_try_again),
                        color = MaterialTheme.extendedColors.accent,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
            if (message !is LoginMessage.LockedOut) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.login_dismiss),
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
        }
    }
}

@Composable
private fun messageText(message: LoginMessage): String = when (message) {
    LoginMessage.InvalidCredentials -> stringResource(R.string.login_error_invalid_credentials)
    is LoginMessage.ConnectionError -> stringResource(R.string.login_error_connection)
    is LoginMessage.ServerError -> stringResource(R.string.login_error_server)
    is LoginMessage.LockedOut ->
        pluralStringResource(R.plurals.login_error_locked_out, message.minutes.toInt(), message.minutes.toInt())
    LoginMessage.PasskeyUnavailable -> stringResource(R.string.login_passkey_unavailable)
    LoginMessage.PasskeyCancelled -> stringResource(R.string.login_passkey_cancelled)
    LoginMessage.PasskeyFailed -> stringResource(R.string.login_passkey_failed)
    is LoginMessage.SocialCancelled -> stringResource(R.string.login_social_cancelled, providerName(message.provider))
    is LoginMessage.SocialFailed -> stringResource(R.string.login_social_failed, providerName(message.provider))
}

@Composable
private fun providerName(provider: SocialProvider): String = when (provider) {
    SocialProvider.Google -> stringResource(R.string.login_google)
    SocialProvider.Apple -> stringResource(R.string.login_apple)
}

@Composable
private fun LoginButton(enabled: Boolean, loading: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val ext = MaterialTheme.extendedColors
    val loadingDescription = stringResource(R.string.login_in_progress)
    Button(
        onClick = onClick,
        // Disabled while loading, which blocks repeat taps; keep brand colors so it reads as "in progress".
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            disabledContainerColor = if (loading) colors.primary else ext.disabledContainer,
            disabledContentColor = if (loading) colors.onPrimary else ext.disabledContent,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .semantics { if (loading) stateDescription = loadingDescription },
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = colors.onPrimary,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .size(22.dp)
                    .semantics { contentDescription = loadingDescription },
            )
        } else {
            Text(text = stringResource(R.string.login_button), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(8.dp))
            Icon(
                painter = painterResource(R.drawable.ic_arrow_forward),
                contentDescription = null, // decorative; the button is labelled "Log in"
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun PasskeyPill(enabled: Boolean, loading: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    // Surface(onClick) enforces a 48dp minimum touch target around the smaller visual pill.
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = colors.surfaceContainer,
        contentColor = colors.onSurfaceVariant,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (loading) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_fingerprint),
                    contentDescription = null, // decorative; label text describes the action
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(text = stringResource(R.string.login_passkey), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun OrDivider() {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.weight(1f))
        Text(
            text = stringResource(R.string.login_or_continue_with),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
            color = MaterialTheme.extendedColors.muted,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        HorizontalDivider(color = colors.outlineVariant, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun SocialButton(
    label: String,
    description: String,
    @DrawableRes icon: Int,
    iconTint: Color,
    enabled: Boolean,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceContainer,
        contentColor = colors.onSurface,
        modifier = modifier
            .heightIn(min = 48.dp)
            .semantics { contentDescription = description },
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            if (loading) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null, // button carries "Continue with …"
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            )
        }
    }
}

@Composable
private fun SignUpFooter(onSignUpClick: () -> Unit) {
    val ext = MaterialTheme.extendedColors
    val description = stringResource(R.string.login_sign_up_description)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.login_no_account),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f, fill = false),
        )
        TextButton(
            onClick = onSignUpClick,
            modifier = Modifier.semantics { contentDescription = description },
        ) {
            Text(
                text = stringResource(R.string.login_sign_up),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = ext.accent,
            )
            Spacer(Modifier.width(4.dp))
            Icon(
                painter = painterResource(R.drawable.ic_open_in_new),
                contentDescription = null,
                tint = ext.accent,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun LinkAccountDialog(link: PendingLink, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val provider = providerName(link.provider)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.login_link_title, provider)) },
        text = { Text(stringResource(R.string.login_link_message, provider, link.email)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.login_link_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.login_link_cancel)) }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
}

@Preview(name = "Empty", showBackground = true, widthDp = 390, heightDp = 860)
@Composable
private fun LoginScreenPreview() {
    MyApplicationTheme(darkTheme = true) {
        LoginScreen(state = LoginUiState(), actions = LoginActions())
    }
}

@Preview(name = "Error + large font", showBackground = true, widthDp = 360, heightDp = 900, fontScale = 1.5f)
@Composable
private fun LoginScreenErrorPreview() {
    MyApplicationTheme(darkTheme = true) {
        LoginScreen(
            state = LoginUiState(
                email = "name@",
                password = "secret",
                emailError = EmailError.InvalidFormat,
                message = LoginMessage.ConnectionError(AuthMethod.Password),
            ),
            actions = LoginActions(),
        )
    }
}
