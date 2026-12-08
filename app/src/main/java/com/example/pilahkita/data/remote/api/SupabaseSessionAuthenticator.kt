package com.example.pilahkita.data.remote.api

import android.content.Context
import com.example.pilahkita.core.session.SessionManager
import com.example.pilahkita.domain.model.AuthSession
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Refreshes a Supabase access token after a protected REST request returns 401.
 * A separate client is used for refresh so the refresh call cannot recursively
 * invoke this authenticator.
 */
class SupabaseSessionAuthenticator(
    context: Context,
    private val projectUrl: String,
    private val publishableKey: String
) : Authenticator {

    private val sessionManager = SessionManager(context.applicationContext)
    private val refreshLock = Any()
    private val refreshClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    override fun authenticate(route: Route?, response: Response): Request? {
        if (responseCount(response) >= 2) return null

        val failedToken = response.request.header("Authorization")
            ?.removePrefix("Bearer ")
            ?.takeIf { it.isNotBlank() }
            ?: return null

        val current = sessionManager.getSession() ?: return null

        // Another request may already have refreshed the session.
        if (current.accessToken != failedToken) {
            return response.request.newBuilder()
                .header("Authorization", "Bearer ${current.accessToken}")
                .build()
        }

        return synchronized(refreshLock) {
            val latest = sessionManager.getSession() ?: return@synchronized null

            if (latest.accessToken != failedToken) {
                return@synchronized response.request.newBuilder()
                    .header("Authorization", "Bearer ${latest.accessToken}")
                    .build()
            }

            refreshSession(latest, response.request)
        }
    }

    private fun refreshSession(session: AuthSession, originalRequest: Request): Request? {
        if (!projectUrl.startsWith("https://") || publishableKey.isBlank()) return null

        val jsonBody = JSONObject()
            .put("refresh_token", session.refreshToken)
            .toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())

        val refreshRequest = Request.Builder()
            .url(projectUrl.trimEnd('/') + "/auth/v1/token?grant_type=refresh_token")
            .header("apikey", publishableKey)
            .header("Content-Type", "application/json")
            .post(jsonBody)
            .build()

        return try {
            refreshClient.newCall(refreshRequest).execute().use { refreshResponse ->
                if (!refreshResponse.isSuccessful) {
                    // A rejected refresh token means the local session can no longer
                    // be used. Transient server errors must not erase the session.
                    if (refreshResponse.code == 400 || refreshResponse.code == 401 || refreshResponse.code == 403) {
                        sessionManager.clearSession()
                    }
                    return null
                }

                val payload = JSONObject(refreshResponse.body?.string().orEmpty())
                val accessToken = payload.optString("access_token")
                val refreshToken = payload.optString("refresh_token")
                if (accessToken.isBlank() || refreshToken.isBlank()) return null

                val now = System.currentTimeMillis() / 1000L
                val expiresIn = payload.optLong("expires_in", 3600L)
                val expiresAt = payload.optLong("expires_at", now + expiresIn)
                val user = payload.optJSONObject("user")

                val refreshedSession = AuthSession(
                    accessToken = accessToken,
                    refreshToken = refreshToken,
                    userId = user?.optString("id")?.takeIf { it.isNotBlank() && it != "null" }
                        ?: session.userId,
                    email = user?.optString("email")?.takeIf { it.isNotBlank() && it != "null" }
                        ?: session.email,
                    expiresAtEpochSeconds = expiresAt
                )
                sessionManager.saveSession(refreshedSession)

                originalRequest.newBuilder()
                    .header("Authorization", "Bearer $accessToken")
                    .build()
            }
        } catch (_: Exception) {
            // Keep the stored session on transient network/JSON errors.
            null
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
