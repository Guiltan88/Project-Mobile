package com.example.pilahkita.data.remote.model

import com.google.gson.annotations.SerializedName

data class RewardDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("slug") val slug: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("points_cost") val pointsCost: Int = 0,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("stock") val stock: Int? = null,
    @SerializedName("terms") val terms: String? = null,
    @SerializedName("is_active") val isActive: Boolean = true
)

data class RewardSummaryDto(
    @SerializedName("title") val title: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null
)

data class RewardRedemptionDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("reward_id") val rewardId: String? = null,
    @SerializedName("points_spent") val pointsSpent: Int = 0,
    @SerializedName("status") val status: String? = null,
    @SerializedName("redemption_code") val redemptionCode: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
    @SerializedName("rewards") val reward: RewardSummaryDto? = null
)

data class RedeemRewardRequest(
    @SerializedName("p_reward_id") val rewardId: String
)

data class RedeemRewardResponse(
    @SerializedName("redemption_id") val redemptionId: String? = null,
    @SerializedName("points_balance") val pointsBalance: Int = 0
)

data class EducationalContentDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("summary") val summary: String? = null,
    @SerializedName("content_body") val contentBody: String? = null,
    @SerializedName("cover_image_url") val coverImageUrl: String? = null,
    @SerializedName("read_time_minutes") val readTimeMinutes: Int? = null
)

data class NotificationDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("notification_type") val notificationType: String? = null,
    @SerializedName("related_request_id") val relatedRequestId: String? = null,
    @SerializedName("is_read") val isRead: Boolean = false,
    @SerializedName("created_at") val createdAt: String? = null
)

data class WasteCategorySummaryDto(
    @SerializedName("category") val category: String? = null
)

data class CollectionRequestMetricContextDto(
    @SerializedName("status") val status: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)
