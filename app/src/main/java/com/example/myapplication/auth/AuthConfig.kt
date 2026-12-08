package com.example.myapplication.auth

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * Product/security policy for authentication, in one place.
 *
 * Every value here is a PLACEHOLDER that product/security have not confirmed yet.
 */
object AuthConfig {
    // TODO(SCRUM-1): confirm "Remember me" session length with product (placeholder: 30 days).
    val REMEMBER_ME_SESSION: Duration = 30.days

    // TODO(SCRUM-1): confirm standard (unchecked) session length (placeholder: 12 hours).
    val STANDARD_SESSION: Duration = 12.hours

    // TODO(SCRUM-1): confirm client-side lockout policy (placeholder: 5 failures -> 5 minutes).
    //  The server must enforce its own lockout; this is only a UX/abuse speed bump.
    const val LOCKOUT_MAX_FAILED_ATTEMPTS: Int = 5
    val LOCKOUT_DURATION: Duration = 5.minutes

    // TODO(SCRUM-1): confirm account-linking policy (placeholder: always ask the user first when a
    //  social sign-in matches an existing account's email).
    const val ASK_BEFORE_LINKING_ACCOUNTS: Boolean = true

    // TODO(SCRUM-1): confirm sign-up presentation (placeholder: Chrome Custom Tab).
    const val SIGN_UP_OPENS_IN_CUSTOM_TAB: Boolean = true

    // TODO(SCRUM-1): replace with the real registration URL.
    const val REGISTRATION_URL: String = "https://example.com/signup"

    // TODO(SCRUM-1): replace with the real API base URL. Must stay HTTPS (enforced below and in
    //  the manifest via usesCleartextTraffic="false").
    const val API_BASE_URL: String = "https://api.example.com/"

    // TODO(SCRUM-1): replace with the WebAuthn relying-party id served by the backend.
    const val PASSKEY_RP_ID: String = "example.com"

    // TODO(SCRUM-1): replace with the real OAuth "web" client id from Google Cloud Console.
    //  While this placeholder is set, Google sign-in reports a failure instead of calling Google.
    const val GOOGLE_SERVER_CLIENT_ID: String = "REPLACE_ME.apps.googleusercontent.com"

    init {
        require(API_BASE_URL.startsWith("https://")) { "API_BASE_URL must use HTTPS" }
        require(REGISTRATION_URL.startsWith("https://")) { "REGISTRATION_URL must use HTTPS" }
    }
}
