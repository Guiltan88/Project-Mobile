package com.example.pilahkita.data.remote.api

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

/** Uploads a private request photo to the authenticated user's Storage folder. */
interface SupabaseStorageApi {
    @POST("object/request-photos/{path}")
    fun uploadRequestPhoto(
        @Path(value = "path", encoded = true) path: String,
        @Body body: RequestBody,
        @Header("x-upsert") upsert: String = "false"
    ): Call<ResponseBody>
}
