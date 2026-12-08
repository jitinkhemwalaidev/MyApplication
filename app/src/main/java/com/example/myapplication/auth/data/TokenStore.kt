package com.example.myapplication.auth.data

/** An authenticated session. Never contains the user's password. */
class StoredSession(
    val accessToken: String,
    val refreshToken: String,
    /** Epoch millis after which the session is no longer valid. */
    val expiresAtMillis: Long,
) {
    override fun toString(): String = "StoredSession(expiresAtMillis=$expiresAtMillis, tokens=<redacted>)"
}

/** Secure storage for session tokens. Implementations must encrypt at rest. */
interface TokenStore {
    suspend fun save(session: StoredSession)
    suspend fun read(): StoredSession?
    suspend fun clear()
}
