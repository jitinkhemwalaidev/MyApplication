package com.example.myapplication.auth.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * [TokenStore] that encrypts the session with an AES-256/GCM key held in the Android Keystore
 * (non-exportable) and stores only the ciphertext in private SharedPreferences.
 *
 * The prefs file is excluded from cloud backup / device transfer (see res/xml backup rules),
 * since the Keystore key never leaves the device anyway.
 */
class KeystoreTokenStore(context: Context) : TokenStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Encrypts and persists [session]. If the Keystore key is invalidated or corrupted
     * (e.g. [android.security.keystore.KeyPermanentlyInvalidatedException],
     * [java.security.UnrecoverableKeyException]), the key is deleted and regenerated and the save is
     * retried once. Returns false (never throws for Keystore failures) if it still can't be saved.
     */
    override suspend fun save(session: StoredSession): Boolean = withContext(Dispatchers.IO) {
        val json = JSONObject()
            .put("access", session.accessToken)
            .put("refresh", session.refreshToken)
            .put("expiresAt", session.expiresAtMillis)
            .toString()
            .toByteArray(Charsets.UTF_8)
        val payload = encryptOrNull(json) ?: run {
            // First attempt failed: the key is unusable. Regenerate it and retry once.
            deleteKey()
            encryptOrNull(json)
        }
        if (payload == null) {
            // Don't leave a session behind that can no longer be decrypted.
            prefs.edit(commit = true) { remove(KEY_SESSION) }
            return@withContext false
        }
        prefs.edit(commit = true) { putString(KEY_SESSION, Base64.encodeToString(payload, Base64.NO_WRAP)) }
        true
    }

    /** Returns IV + ciphertext, or null if the Keystore operation failed. */
    private fun encryptOrNull(plaintext: ByteArray): ByteArray? = try {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, getOrCreateKey()) }
        val ciphertext = cipher.doFinal(plaintext)
        cipher.iv + ciphertext
    } catch (e: GeneralSecurityException) {
        null
    } catch (e: ProviderException) {
        null
    } catch (e: IOException) {
        null
    }

    override suspend fun read(): StoredSession? = withContext(Dispatchers.IO) {
        val encoded = prefs.getString(KEY_SESSION, null) ?: return@withContext null
        try {
            val payload = Base64.decode(encoded, Base64.NO_WRAP)
            val iv = payload.copyOfRange(0, GCM_IV_LENGTH)
            val ciphertext = payload.copyOfRange(GCM_IV_LENGTH, payload.size)
            val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            }
            val json = JSONObject(String(cipher.doFinal(ciphertext), Charsets.UTF_8))
            StoredSession(
                accessToken = json.getString("access"),
                refreshToken = json.getString("refresh"),
                expiresAtMillis = json.getLong("expiresAt"),
            )
        } catch (e: GeneralSecurityException) {
            // Key invalidated or data corrupted: drop the session (and the unusable key, as save()
            // does) rather than crash.
            dropSessionAndKey()
            null
        } catch (e: ProviderException) {
            dropSessionAndKey()
            null
        } catch (e: IOException) {
            dropSessionAndKey()
            null
        } catch (e: IllegalArgumentException) {
            prefs.edit(commit = true) { remove(KEY_SESSION) }
            null
        } catch (e: org.json.JSONException) {
            prefs.edit(commit = true) { remove(KEY_SESSION) }
            null
        }
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        prefs.edit(commit = true) { remove(KEY_SESSION) }
    }

    private fun dropSessionAndKey() {
        prefs.edit(commit = true) { remove(KEY_SESSION) }
        deleteKey()
    }

    /** Best effort: the next [getOrCreateKey] call generates a fresh key. */
    private fun deleteKey() {
        try {
            KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }.deleteEntry(KEY_ALIAS)
        } catch (e: GeneralSecurityException) {
            // Nothing more we can do; the retry will fail and be reported to the caller.
        } catch (e: ProviderException) {
        } catch (e: IOException) {
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val PREFS_NAME = "auth_session"
        const val KEY_SESSION = "session"
        const val KEY_ALIAS = "auth_session_key"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_LENGTH = 12
        const val GCM_TAG_BITS = 128
    }
}
