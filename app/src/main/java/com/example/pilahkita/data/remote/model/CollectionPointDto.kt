package com.example.pilahkita.data.remote.model

import com.google.gson.annotations.SerializedName

data class CollectionPointDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("external_id") val externalId: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("city") val city: String? = null,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("opening_hours") val openingHours: String? = null,
    @SerializedName("accepted_materials") val acceptedMaterials: List<String> = emptyList(),
    @SerializedName("is_active") val isActive: Boolean = true
)
