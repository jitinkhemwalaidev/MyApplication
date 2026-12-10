package com.example.myapplication.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Secure persistence for session tokens. Passwords must never be stored. */
interface TokenStorage {
    fun save(session: AuthSession)
    fun load(): AuthSession?
    fun clear()
}

/**
 * Stores the session encrypted with an AES-256/GCM key that lives in the Android Keystore (the key
 * material never leaves secure hardware where available). Only ciphertext is written to
 * SharedPreferences; that file is excluded from backups (see res/xml backup rules) because the
 * Keystore key cannot be restored on another device anyway.
 *
 * Implemented directly on the Keystore instead of the deprecated androidx.security EncryptedSharedPreferences.
 */
class KeystoreTokenStorage(context: Context) : TokenStorage {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun save(session: AuthSession) {
        prefs.edit {
            putString(KEY_ACCESS, encrypt(session.accessToken))
            putString(KEY_REFRESH, encrypt(session.refreshToken))
            putLong(KEY_ISSUED, session.issuedAtMillis)
            putLong(KEY_EXPIRES, session.expiresAtMillis)
        }
    }

    override fun load(): AuthSession? {
        val access = prefs.getString(KEY_ACCESS, null) ?: return null
        val refresh = prefs.getString(KEY_REFRESH, null) ?: return null
        return try {
            AuthSession(
                accessToken = decrypt(access),
                refreshToken = decrypt(refresh),
                issuedAtMillis = prefs.getLong(KEY_ISSUED, 0L),
                expiresAtMillis = prefs.getLong(KEY_EXPIRES, 0L),
            )
        } catch (e: Exception) {
            // Key invalidated or data corrupted: treat as signed out.
            clear()
            null
        }
    }

    override fun clear() {
        prefs.edit { clear() }
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val cipherText = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + cipherText, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        val iv = bytes.copyOfRange(0, IV_LENGTH)
        val cipherText = bytes.copyOfRange(IV_LENGTH, bytes.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
        return String(cipher.doFinal(cipherText), Charsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val PREFS_NAME = "secure_session"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "session_token_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH = 12
        const val TAG_LENGTH_BITS = 128
        const val KEY_ACCESS = "access_token"
        const val KEY_REFRESH = "refresh_token"
        const val KEY_ISSUED = "issued_at"
        const val KEY_EXPIRES = "expires_at"
    }
}
