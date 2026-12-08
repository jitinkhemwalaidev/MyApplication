package com.example.myapplication.auth

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * Session lengths for "Remember me".
 *
 * TODO(SCRUM-1): Product must confirm these values (placeholders: 30 days / 12 hours). The backend
 *  should ultimately be the source of truth for token lifetimes.
 */
data class SessionConfig(
    val rememberMeDuration: Duration = 30.days,
    val standardDuration: Duration = 12.hours,
) {
    fun durationFor(rememberMe: Boolean): Duration =
        if (rememberMe) rememberMeDuration else standardDuration
}

/**
 * Client-side throttling of failed password attempts.
 *
 * TODO(SCRUM-1): Product/security must confirm (placeholders: 5 attempts, 5-minute lockout). The real
 *  API must enforce rate limiting server-side as well; this client-side lockout is a UX layer only.
 */
data class LockoutConfig(
    val maxFailedAttempts: Int = 5,
    val lockoutDuration: Duration = 5.minutes,
)

object AuthUrls {
    /** TODO(SCRUM-1): Replace with the real registration URL once it exists. */
    const val SIGN_UP_URL = "https://example.com/signup"
}
