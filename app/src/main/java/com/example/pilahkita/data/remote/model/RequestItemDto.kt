package com.example.pilahkita.data.remote.model

import com.google.gson.annotations.SerializedName

data class RequestItemDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("request_id") val requestId: String? = null,
    @SerializedName("waste_id") val wasteId: String? = null,
    @SerializedName("material_name") val materialName: String? = null,
    @SerializedName("quantity") val quantity: Double = 1.0,
    @SerializedName("unit") val unit: String = "item",
    @SerializedName("estimated_weight_kg") val estimatedWeightKg: Double? = null,
    @SerializedName("verified_weight_kg") val verifiedWeightKg: Double? = null,
    @SerializedName("points_awarded") val pointsAwarded: Int = 0,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("photo_path") val photoPath: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class CreateRequestItem(
    @SerializedName("request_id") val requestId: String,
    @SerializedName("waste_id") val wasteId: String? = null,
    @SerializedName("material_name") val materialName: String,
    @SerializedName("quantity") val quantity: Double,
    @SerializedName("unit") val unit: String,
    @SerializedName("estimated_weight_kg") val estimatedWeightKg: Double? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("photo_path") val photoPath: String? = null
)
