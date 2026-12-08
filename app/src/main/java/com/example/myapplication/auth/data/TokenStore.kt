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
    /**
     * Persists [session]. Returns false if it could not be stored securely (e.g. the encryption key
     * was invalidated and could not be recreated); implementations must not throw for that case.
     */
    suspend fun save(session: StoredSession): Boolean
    suspend fun read(): StoredSession?
    suspend fun clear()
}
