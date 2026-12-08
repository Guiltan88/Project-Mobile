package com.example.pilahkita.data.remote.model

import com.google.gson.annotations.SerializedName

data class EcoPointsTransactionDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("points_delta") val pointsDelta: Int = 0,
    @SerializedName("description") val description: String? = null,
    @SerializedName("transaction_type") val transactionType: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class RequestItemMetricDto(
    @SerializedName("estimated_weight_kg") val estimatedWeightKg: Double? = null,
    @SerializedName("verified_weight_kg") val verifiedWeightKg: Double? = null,
    @SerializedName("material_name") val materialName: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("waste_catalog") val wasteCatalog: WasteCategorySummaryDto? = null,
    @SerializedName("collection_requests") val collectionRequest: CollectionRequestMetricContextDto? = null
) {
    val category: String?
        get() = wasteCatalog?.category?.takeIf { it.isNotBlank() }
            ?: materialName?.takeIf { it.isNotBlank() }
    val recordedAt: String?
        get() = collectionRequest?.updatedAt?.takeIf { it.isNotBlank() }
            ?: createdAt
}
