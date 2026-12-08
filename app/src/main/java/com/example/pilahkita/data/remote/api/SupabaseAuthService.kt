package com.example.pilahkita.data.remote.api

import com.example.pilahkita.BuildConfig
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class SupabaseAuthService {

    data class ApiResponse(
        val successful: Boolean,
        val statusCode: Int,
        val body: String
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    val isConfigured: Boolean
        get() = BuildConfig.SUPABASE_URL.startsWith("https://") &&
            BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank()

    fun signUp(
        email: String,
        password: String,
        fullName: String,
        phone: String,
        callback: (ApiResponse) -> Unit
    ) {
        val metadata = JSONObject()
            .put("full_name", fullName)
            .put("phone", phone)
        val body = JSONObject()
            .put("email", email)
            .put("password", password)
            .put("data", metadata)
        post("/auth/v1/signup", body, callback = callback)
    }

    fun signIn(email: String, password: String, callback: (ApiResponse) -> Unit) {
        val body = JSONObject()
            .put("email", email)
            .put("password", password)
        post("/auth/v1/token?grant_type=password", body, callback = callback)
    }

    fun refreshSession(refreshToken: String, callback: (ApiResponse) -> Unit) {
        val body = JSONObject().put("refresh_token", refreshToken)
        post("/auth/v1/token?grant_type=refresh_token", body, callback = callback)
    }

    fun requestPasswordReset(email: String, callback: (ApiResponse) -> Unit) {
        val body = JSONObject().put("email", email)
        post("/auth/v1/recover", body, callback = callback)
    }

    fun signOut(accessToken: String, callback: (ApiResponse) -> Unit) {
        post(
            path = "/auth/v1/logout",
            json = JSONObject(),
            accessToken = accessToken,
            callback = callback
        )
    }

    private fun post(
        path: String,
        json: JSONObject,
        accessToken: String? = null,
        callback: (ApiResponse) -> Unit
    ) {
        if (!isConfigured) {
            callback(
                ApiResponse(
                    successful = false,
                    statusCode = 0,
                    body = "Supabase belum dikonfigurasi. Isi supabase.url dan supabase.publishableKey di local.properties."
                )
            )
            return
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBuilder = Request.Builder()
            .url(BuildConfig.SUPABASE_URL.trimEnd('/') + path)
            .header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
            .header("Content-Type", "application/json")
            .post(json.toString().toRequestBody(mediaType))

        if (!accessToken.isNullOrBlank()) {
            requestBuilder.header("Authorization", "Bearer $accessToken")
        }

        client.newCall(requestBuilder.build()).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                callback(
                    ApiResponse(
                        successful = false,
                        statusCode = 0,
                        body = e.localizedMessage ?: "Tidak dapat terhubung ke server."
                    )
                )
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    callback(
                        ApiResponse(
                            successful = it.isSuccessful,
                            statusCode = it.code,
                            body = it.body?.string().orEmpty()
                        )
                    )
                }
            }
        })
    }
}
