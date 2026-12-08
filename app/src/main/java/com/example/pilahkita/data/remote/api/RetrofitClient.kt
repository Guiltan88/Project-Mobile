package com.example.pilahkita.data.remote.api

import android.content.Context
import com.example.pilahkita.BuildConfig
import com.example.pilahkita.core.session.SessionManager
import okhttp3.OkHttpClient
import okhttp3.Interceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    @Volatile private var instance: Retrofit? = null
    @Volatile private var storageInstance: Retrofit? = null

    val isConfigured: Boolean
        get() = BuildConfig.SUPABASE_URL.startsWith("https://") &&
            BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank()

    fun api(context: Context): PilahKitaApi = retrofit(context).create(PilahKitaApi::class.java)

    fun storageApi(context: Context): SupabaseStorageApi = storageRetrofit(context).create(SupabaseStorageApi::class.java)

    private fun retrofit(context: Context): Retrofit {
        return instance ?: synchronized(this) {
            instance ?: buildRetrofit(context.applicationContext).also { instance = it }
        }
    }

    private fun buildRetrofit(context: Context): Retrofit {
        val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
            .takeIf { it.startsWith("https://") }
            ?.plus("/rest/v1/")
            ?: "https://invalid.supabase.co/rest/v1/"

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(buildHttpClient(context))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    private fun storageRetrofit(context: Context): Retrofit {
        return storageInstance ?: synchronized(this) {
            storageInstance ?: Retrofit.Builder()
                .baseUrl(BuildConfig.SUPABASE_URL.trimEnd('/')
                    .takeIf { it.startsWith("https://") }
                    ?.plus("/storage/v1/")
                    ?: "https://invalid.supabase.co/storage/v1/")
                .client(buildHttpClient(context.applicationContext))
                .build()
                .also { storageInstance = it }
        }
    }

    private fun buildHttpClient(context: Context): OkHttpClient {
        val sessionManager = SessionManager(context)
        val authInterceptor = Interceptor { chain ->
            val original = chain.request()
            val requestBuilder = original.newBuilder()
                .header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                .header("Accept", "application/json")
            // Retrofit/Gson and the image RequestBody provide their own Content-Type.
            sessionManager.getSession()?.accessToken?.let { token ->
                requestBuilder.header("Authorization", "Bearer $token")
            }
            chain.proceed(requestBuilder.build())
        }

        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .authenticator(
                SupabaseSessionAuthenticator(
                    context = context,
                    projectUrl = BuildConfig.SUPABASE_URL,
                    publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
                )
            )
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(35, TimeUnit.SECONDS)
            .build()
    }

}
