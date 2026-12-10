package com.example.myapplication.auth

/**
 * Pragmatic email format check (pure Kotlin so it is unit-testable without Android's Patterns).
 * The server remains the authority on whether an address exists.
 */
object EmailValidator {
    private val EMAIL_REGEX =
        Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)*\\.[A-Za-z]{2,}$")

    fun isValid(email: String): Boolean = email.length <= 254 && EMAIL_REGEX.matches(email.trim())
}
