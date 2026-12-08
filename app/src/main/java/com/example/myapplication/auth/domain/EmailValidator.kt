package com.example.myapplication.auth.domain

/**
 * Pragmatic client-side email format check. It is intentionally lenient (the server is the source
 * of truth) and pure Kotlin so it can be unit tested without Android's `Patterns`.
 */
object EmailValidator {
    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9._%+'-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?" +
            "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*\\.[A-Za-z]{2,}$"
    )
    private const val MAX_LENGTH = 254

    fun isValid(email: String): Boolean {
        val trimmed = email.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_LENGTH) return false
        val local = trimmed.substringBefore('@')
        if (local.startsWith('.') || local.endsWith('.') || ".." in local) return false
        return EMAIL_REGEX.matches(trimmed)
    }
}
