package com.example.pilahkita.data.remote.model

import com.google.gson.annotations.SerializedName

data class ProfileDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("full_name") val fullName: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)
