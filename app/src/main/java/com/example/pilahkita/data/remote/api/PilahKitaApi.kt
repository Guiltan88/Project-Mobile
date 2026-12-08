package com.example.pilahkita.data.remote.api

import okhttp3.ResponseBody
import com.example.pilahkita.data.remote.model.*
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

interface PilahKitaApi {

    @GET("profiles")
    fun getProfile(
        @Query("select") select: String = "*",
        @Query("id") idFilter: String
    ): Call<List<ProfileDto>>

    @PATCH("profiles")
    fun updateProfile(
        @Query("id") idFilter: String,
        @Body changes: Map<String, String>,
        @Header("Prefer") prefer: String = "return=representation"
    ): Call<List<ProfileDto>>

    @GET("waste_catalog")
    fun getWasteCatalog(
        @Query("select") select: String = "*",
        @Query("is_active") activeFilter: String = "eq.true",
        @Query("order") order: String = "name.asc"
    ): Call<List<WasteGuideDto>>

    @GET("collection_points")
    fun getCollectionPoints(
        @Query("select") select: String = "*",
        @Query("is_active") activeFilter: String = "eq.true",
        @Query("order") order: String = "name.asc"
    ): Call<List<CollectionPointDto>>

    @GET("collection_requests")
    fun getCollectionRequests(
        @Query("select") select: String = "*",
        @Query("user_id") userIdFilter: String,
        @Query("order") order: String = "created_at.desc"
    ): Call<List<CollectionRequestDto>>

    @POST("collection_requests")
    fun createCollectionRequest(
        @Body request: CreateCollectionRequest,
        @Header("Prefer") prefer: String = "return=representation"
    ): Call<List<CollectionRequestDto>>

    @PATCH("collection_requests")
    fun updateCollectionRequest(
        @Query("id") idFilter: String,
        @Query("user_id") userIdFilter: String,
        @Body changes: Map<String, String>,
        @Query("status") statusFilter: String = "eq.pending",
        @Header("Prefer") prefer: String = "return=representation"
    ): Call<List<CollectionRequestDto>>

    @GET("request_items")
    fun getRequestItems(
        @Query("select") select: String = "*",
        @Query("request_id") requestIdsFilter: String
    ): Call<List<RequestItemDto>>

    @POST("request_items")
    fun createRequestItem(
        @Body item: CreateRequestItem,
        @Header("Prefer") prefer: String = "return=representation"
    ): Call<List<RequestItemDto>>

    @GET("eco_points_transactions")
    fun getPointsTransactions(
        @Query("select") select: String = "id,points_delta,transaction_type,description,created_at",
        @Query("user_id") userIdFilter: String,
        @Query("order") order: String = "created_at.desc"
    ): Call<List<EcoPointsTransactionDto>>

    @GET("request_items")
    fun getMyRequestItemMetrics(
        @Query("select") select: String =
            "estimated_weight_kg,verified_weight_kg,material_name,created_at,waste_catalog(category),collection_requests!inner(user_id,status,updated_at)",
        @Query("collection_requests.user_id") userIdFilter: String,
        @Query("collection_requests.status") statusFilter: String = "eq.completed"
    ): Call<List<RequestItemMetricDto>>

    @GET("rewards")
    fun getRewards(
        @Query("select") select: String = "id,slug,title,description,category,points_cost,image_url,stock,terms,is_active",
        @Query("is_active") activeFilter: String = "eq.true",
        @Query("order") order: String = "points_cost.asc"
    ): Call<List<RewardDto>>

    @GET("reward_redemptions")
    fun getRewardRedemptions(
        @Query("select") select: String =
            "id,reward_id,points_spent,status,redemption_code,created_at,updated_at,rewards(title,category,image_url)",
        @Query("user_id") userIdFilter: String,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 30
    ): Call<List<RewardRedemptionDto>>

    @POST("rpc/redeem_reward")
    fun redeemReward(
        @Body request: RedeemRewardRequest
    ): Call<RedeemRewardResponse>

    @GET("educational_contents")
    fun getEducationalContents(
        @Query("select") select: String = "id,title,category,summary,content_body,cover_image_url,read_time_minutes",
        @Query("is_published") publishedFilter: String = "eq.true",
        @Query("order") order: String = "published_at.desc",
        @Query("limit") limit: Int = 5
    ): Call<List<EducationalContentDto>>

    @GET("notifications")
    fun getNotifications(
        @Query("select") select: String = "id,title,message,notification_type,related_request_id,is_read,created_at",
        @Query("user_id") userIdFilter: String,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 20
    ): Call<List<NotificationDto>>

    @PATCH("notifications")
    fun markNotificationRead(
        @Query("id") idFilter: String,
        @Query("user_id") userIdFilter: String,
        @Body changes: Map<String, Boolean>,
        @Header("Prefer") prefer: String = "return=minimal"
    ): Call<ResponseBody>
}
