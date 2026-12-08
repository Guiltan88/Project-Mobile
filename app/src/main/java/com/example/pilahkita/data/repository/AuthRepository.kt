package com.example.pilahkita.data.repository

import android.os.Handler
import android.os.Looper
import com.example.pilahkita.core.session.SessionManager
import com.example.pilahkita.core.session.SessionRefreshPolicy
import com.example.pilahkita.data.remote.api.SupabaseAuthService
import com.example.pilahkita.domain.model.AuthSession
import org.json.JSONObject

sealed class AuthResult {
    data class Authenticated(val session: AuthSession) : AuthResult()
    data class EmailConfirmationRequired(val email: String?) : AuthResult()
    data class Message(val text: String) : AuthResult()
    data class Error(val text: String) : AuthResult()
}

class AuthRepository(
    private val sessionManager: SessionManager,
    private val service: SupabaseAuthService = SupabaseAuthService()
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    fun signIn(email: String, password: String, callback: (AuthResult) -> Unit) {
        service.signIn(email, password) callback@{ response ->
            if (!response.successful) {
                dispatch(callback, AuthResult.Error(friendlyError(response.body, response.statusCode)))
                return@callback
            }
            val session = parseSession(response.body)
            if (session == null) {
                dispatch(callback, AuthResult.Error("Respons login tidak lengkap. Silakan coba lagi."))
            } else {
                runCatching { sessionManager.saveSession(session) }
                    .onSuccess { dispatch(callback, AuthResult.Authenticated(session)) }
                    .onFailure { dispatch(callback, AuthResult.Error("Sesi tidak dapat disimpan dengan aman.")) }
            }
        }
    }

    fun signUp(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        callback: (AuthResult) -> Unit
    ) {
        service.signUp(email, password, fullName, phone) callback@{ response ->
            if (!response.successful) {
                dispatch(callback, AuthResult.Error(friendlyError(response.body, response.statusCode)))
                return@callback
            }

            val json = runCatching { JSONObject(response.body) }.getOrNull()
            val accessToken = json?.optString("access_token").orEmpty()
            val refreshToken = json?.optString("refresh_token").orEmpty()

            if (accessToken.isNotBlank() && refreshToken.isNotBlank()) {
                val session = parseSession(response.body)
                if (session == null) {
                    dispatch(callback, AuthResult.Error("Akun berhasil dibuat, tetapi sesi belum dapat dibaca."))
                } else {
                    runCatching { sessionManager.saveSession(session) }
                        .onSuccess { dispatch(callback, AuthResult.Authenticated(session)) }
                        .onFailure { dispatch(callback, AuthResult.Error("Akun dibuat, tetapi sesi tidak dapat disimpan.")) }
                }
            } else {
                dispatch(callback, AuthResult.EmailConfirmationRequired(email))
            }
        }
    }

    fun requestPasswordReset(email: String, callback: (AuthResult) -> Unit) {
        service.requestPasswordReset(email) { response ->
            if (response.successful) {
                dispatch(
                    callback,
                    AuthResult.Message("Jika email terdaftar, tautan pemulihan akan dikirim. Periksa kotak masuk dan folder spam.")
                )
            } else {
                dispatch(callback, AuthResult.Error(friendlyError(response.body, response.statusCode)))
            }
        }
    }

    fun restoreSession(callback: (Boolean) -> Unit) {
        val currentSession = sessionManager.getSession()
        if (currentSession == null) {
            dispatch(callback, false)
            return
        }

        if (sessionManager.hasValidAccessToken()) {
            dispatch(callback, true)
            return
        }

        service.refreshSession(currentSession.refreshToken) callback@{ response ->
            if (!response.successful) {
                // Only rejected/expired refresh credentials invalidate the session.
                // A timeout, offline device, rate limit, or 5xx must not erase tokens.
                if (SessionRefreshPolicy.shouldClearSession(response.statusCode)) {
                    sessionManager.clearSession()
                }
                dispatch(callback, false)
                return@callback
            }

            val refreshedSession = parseSession(response.body)
            if (refreshedSession == null) {
                sessionManager.clearSession()
                dispatch(callback, false)
            } else {
                runCatching { sessionManager.saveSession(refreshedSession) }
                    .onSuccess { dispatch(callback, true) }
                    .onFailure {
                        sessionManager.clearSession()
                        dispatch(callback, false)
                    }
            }
        }
    }

    fun signOut(callback: () -> Unit) {
        val session = sessionManager.getSession()
        // Clear local credentials immediately so logout does not depend on network availability.
        sessionManager.clearSession()

        if (session != null) {
            // Remote revocation is best-effort; local sign-out has already completed.
            service.signOut(session.accessToken) { }
        }
        dispatch(callback)
    }

    private fun parseSession(rawBody: String): AuthSession? = runCatching {
        val json = JSONObject(rawBody)
        val accessToken = json.optString("access_token")
        val refreshToken = json.optString("refresh_token")
        if (accessToken.isBlank() || refreshToken.isBlank()) {
            null
        } else {
            val user = json.optJSONObject("user")
            val expiresIn = json.optLong("expires_in", 3600L)
            val expiresAt = json.optLong(
                "expires_at",
                (System.currentTimeMillis() / 1000L) + expiresIn
            )

            AuthSession(
                accessToken = accessToken,
                refreshToken = refreshToken,
                userId = user?.optString("id")?.takeIf { !it.isNullOrBlank() },
                email = user?.optString("email")?.takeIf { !it.isNullOrBlank() },
                expiresAtEpochSeconds = expiresAt
            )
        }
    }.getOrNull()

    private fun friendlyError(rawBody: String, statusCode: Int): String {
        if (statusCode == 0) return rawBody.ifBlank { "Tidak dapat terhubung ke server." }
        if (statusCode == 429) return "Terlalu banyak percobaan. Tunggu sebentar lalu coba lagi."

        val message = runCatching {
            val json = JSONObject(rawBody)
            json.optString("msg").ifBlank {
                json.optString("message").ifBlank {
                    json.optString("error_description").ifBlank { json.optString("error") }
                }
            }
        }.getOrDefault("")

        return when {
            message.contains("invalid login credentials", ignoreCase = true) ->
                "Email atau kata sandi tidak sesuai."
            message.contains("email not confirmed", ignoreCase = true) ->
                "Email belum diverifikasi. Periksa email untuk tautan konfirmasi."
            message.contains("already registered", ignoreCase = true) ||
                message.contains("already been registered", ignoreCase = true) ->
                "Email sudah terdaftar. Silakan masuk."
            message.isNotBlank() -> message
            else -> "Permintaan gagal (HTTP $statusCode). Silakan coba lagi."
        }
    }

    private fun <T> dispatch(callback: (T) -> Unit, value: T) {
        mainHandler.post { callback(value) }
    }

    private fun dispatch(callback: () -> Unit) {
        mainHandler.post { callback() }
    }
}
