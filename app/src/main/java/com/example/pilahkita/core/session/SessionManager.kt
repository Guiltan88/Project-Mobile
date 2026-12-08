package com.example.pilahkita.core.session

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.pilahkita.domain.model.AuthSession
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SessionManager(context: Context) {

    private val preferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    @Synchronized
    fun saveSession(session: AuthSession) {
        preferences.edit()
            .putBoolean(KEY_IS_LOGIN, true)
            .putString(KEY_ACCESS_TOKEN, encrypt(session.accessToken))
            .putString(KEY_REFRESH_TOKEN, encrypt(session.refreshToken))
            .putString(KEY_USER_ID, session.userId)
            .putString(KEY_EMAIL, session.email)
            .putLong(KEY_EXPIRES_AT, session.expiresAtEpochSeconds)
            .apply()
    }

    @Synchronized
    fun getSession(): AuthSession? {
        if (!preferences.getBoolean(KEY_IS_LOGIN, false)) return null

        return try {
            val accessToken = preferences.getString(KEY_ACCESS_TOKEN, null)?.let(::decrypt)
            val refreshToken = preferences.getString(KEY_REFRESH_TOKEN, null)?.let(::decrypt)
            if (accessToken.isNullOrBlank() || refreshToken.isNullOrBlank()) {
                clearSession()
                return null
            }

            AuthSession(
                accessToken = accessToken,
                refreshToken = refreshToken,
                userId = preferences.getString(KEY_USER_ID, null),
                email = preferences.getString(KEY_EMAIL, null),
                expiresAtEpochSeconds = preferences.getLong(KEY_EXPIRES_AT, 0L)
            )
        } catch (_: Exception) {
            clearSession()
            null
        }
    }

    fun hasValidAccessToken(): Boolean {
        val session = getSession() ?: return false
        val now = System.currentTimeMillis() / 1000L
        return session.expiresAtEpochSeconds > now + TOKEN_REFRESH_MARGIN_SECONDS
    }

    fun isLogin(): Boolean = preferences.getBoolean(KEY_IS_LOGIN, false)

    fun markTutorialSeen() {
        preferences.edit().putBoolean(KEY_TUTORIAL_SEEN, true).apply()
    }

    fun hasSeenTutorial(): Boolean =
        preferences.getBoolean(KEY_TUTORIAL_SEEN, false)

    @Synchronized
    fun clearSession() {
        preferences.edit()
            .putBoolean(KEY_IS_LOGIN, false)
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USER_ID)
            .remove(KEY_EMAIL)
            .remove(KEY_EXPIRES_AT)
            .apply()
    }

    fun getUserEmail(): String? = preferences.getString(KEY_EMAIL, null)

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        val combined = cipher.iv + encrypted
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(value: String): String {
        val combined = Base64.decode(value, Base64.NO_WRAP)
        require(combined.size > IV_LENGTH) { "Encrypted session data is invalid" }
        val iv = combined.copyOfRange(0, IV_LENGTH)
        val encrypted = combined.copyOfRange(IV_LENGTH, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(encrypted), StandardCharsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        val existingKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existingKey != null) return existingKey

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val PREFS_NAME = "pilahkita_session"
        private const val KEY_IS_LOGIN = "isLogin"
        private const val KEY_TUTORIAL_SEEN = "hasSeenTutorial"
        private const val KEY_ACCESS_TOKEN = "accessTokenEncrypted"
        private const val KEY_REFRESH_TOKEN = "refreshTokenEncrypted"
        private const val KEY_USER_ID = "userId"
        private const val KEY_EMAIL = "email"
        private const val KEY_EXPIRES_AT = "expiresAt"
        private const val KEY_ALIAS = "PilahKitaSessionKey"
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_LENGTH = 12
        private const val TOKEN_REFRESH_MARGIN_SECONDS = 60L
    }
}
