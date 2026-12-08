package com.example.pilahkita.data.remote.model

import com.google.gson.annotations.SerializedName

data class WasteGuideDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("sorting_instructions") val sortingInstructions: String? = null,
    @SerializedName("recycling_info") val recyclingInfo: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("is_active") val isActive: Boolean = true
)
