package com.example.pilahkita.data.remote.model

import com.google.gson.annotations.SerializedName

data class CollectionRequestDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("collection_point_id") val collectionPointId: String? = null,
    @SerializedName("service_type") val serviceType: String? = null,
    @SerializedName("scheduled_at") val scheduledAt: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)

data class CreateCollectionRequest(
    @SerializedName("user_id") val userId: String,
    @SerializedName("collection_point_id") val collectionPointId: String? = null,
    @SerializedName("service_type") val serviceType: String,
    @SerializedName("scheduled_at") val scheduledAt: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("notes") val notes: String? = null
)
