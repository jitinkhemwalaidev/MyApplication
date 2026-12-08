package com.example.myapplication.auth.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.security.GeneralSecurityException
import java.security.KeyStore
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

    override suspend fun save(session: StoredSession) = withContext(Dispatchers.IO) {
        val json = JSONObject()
            .put("access", session.accessToken)
            .put("refresh", session.refreshToken)
            .put("expiresAt", session.expiresAtMillis)
            .toString()
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, getOrCreateKey()) }
        val ciphertext = cipher.doFinal(json.toByteArray(Charsets.UTF_8))
        val payload = cipher.iv + ciphertext
        prefs.edit { putString(KEY_SESSION, Base64.encodeToString(payload, Base64.NO_WRAP)) }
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
            // Key invalidated or data corrupted: drop the session rather than crash.
            prefs.edit { remove(KEY_SESSION) }
            null
        } catch (e: IllegalArgumentException) {
            prefs.edit { remove(KEY_SESSION) }
            null
        } catch (e: org.json.JSONException) {
            prefs.edit { remove(KEY_SESSION) }
            null
        }
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        prefs.edit { remove(KEY_SESSION) }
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
