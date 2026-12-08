package com.example.pilahkita.data.local.mapper

import com.example.pilahkita.data.local.entity.*
import com.example.pilahkita.data.remote.model.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

private val cacheGson = Gson()
private val stringListType = object : TypeToken<List<String>>() {}.type

private fun stableId(prefix: String, value: String?): String =
    "$prefix-${value.orEmpty().trim().lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')}"

fun WasteGuideDto.toCacheEntity(now: Long = System.currentTimeMillis()): WasteGuideCacheEntity =
    WasteGuideCacheEntity().apply {
        this.id = this@toCacheEntity.id?.takeIf { it.isNotBlank() } ?: stableId("guide", this@toCacheEntity.name)
        this.name = this@toCacheEntity.name.orEmpty().ifBlank { "Panduan sampah" }
        this.category = this@toCacheEntity.category.orEmpty().ifBlank { "Lainnya" }
        this.description = this@toCacheEntity.description
        this.sortingInstructions = this@toCacheEntity.sortingInstructions
        this.recyclingInfo = this@toCacheEntity.recyclingInfo
        this.imageUrl = this@toCacheEntity.imageUrl
        this.isActive = this@toCacheEntity.isActive
        this.cachedAt = now
    }

fun WasteGuideCacheEntity.toDto(): WasteGuideDto = WasteGuideDto(
    id = id,
    name = name,
    category = category,
    description = description,
    sortingInstructions = sortingInstructions,
    recyclingInfo = recyclingInfo,
    imageUrl = imageUrl,
    isActive = isActive
)

fun CollectionPointDto.toCacheEntity(now: Long = System.currentTimeMillis()): CollectionPointCacheEntity =
    CollectionPointCacheEntity().apply {
        this.id = this@toCacheEntity.id?.takeIf { it.isNotBlank() }
            ?: this@toCacheEntity.externalId?.takeIf { it.isNotBlank() }
            ?: stableId("point", this@toCacheEntity.name)
        this.externalId = this@toCacheEntity.externalId
        this.name = this@toCacheEntity.name.orEmpty().ifBlank { "Mitra pengumpulan" }
        this.address = this@toCacheEntity.address
        this.city = this@toCacheEntity.city
        this.latitude = this@toCacheEntity.latitude
        this.longitude = this@toCacheEntity.longitude
        this.phone = this@toCacheEntity.phone
        this.openingHours = this@toCacheEntity.openingHours
        this.acceptedMaterialsJson = cacheGson.toJson(this@toCacheEntity.acceptedMaterials)
        this.isActive = this@toCacheEntity.isActive
        this.cachedAt = now
    }

fun CollectionPointCacheEntity.toDto(): CollectionPointDto {
    val materials = runCatching {
        cacheGson.fromJson<List<String>>(acceptedMaterialsJson.orEmpty(), stringListType).orEmpty()
    }.getOrDefault(emptyList())
    return CollectionPointDto(
        id = id,
        externalId = externalId,
        name = name,
        address = address,
        city = city,
        latitude = latitude,
        longitude = longitude,
        phone = phone,
        openingHours = openingHours,
        acceptedMaterials = materials,
        isActive = isActive
    )
}

fun CollectionRequestDto.toCacheEntity(
    defaultUserId: String,
    now: Long = System.currentTimeMillis()
): CollectionRequestCacheEntity? {
    val requestId = id?.takeIf { it.isNotBlank() } ?: return null
    return CollectionRequestCacheEntity().apply {
        this.id = requestId
        this.userId = this@toCacheEntity.userId?.takeIf { it.isNotBlank() } ?: defaultUserId
        this.collectionPointId = this@toCacheEntity.collectionPointId
        this.serviceType = this@toCacheEntity.serviceType
        this.scheduledAt = this@toCacheEntity.scheduledAt
        this.address = this@toCacheEntity.address
        this.latitude = this@toCacheEntity.latitude
        this.longitude = this@toCacheEntity.longitude
        this.notes = this@toCacheEntity.notes
        this.status = this@toCacheEntity.status
        this.createdAt = this@toCacheEntity.createdAt
        this.updatedAt = this@toCacheEntity.updatedAt
        this.cachedAt = now
    }
}

fun CollectionRequestCacheEntity.toDto(): CollectionRequestDto = CollectionRequestDto(
    id = id,
    userId = userId,
    collectionPointId = collectionPointId,
    serviceType = serviceType,
    scheduledAt = scheduledAt,
    address = address,
    latitude = latitude,
    longitude = longitude,
    notes = notes,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun CreateRequestItem.toCacheEntity(
    userId: String,
    now: Long = System.currentTimeMillis()
): RequestItemCacheEntity = RequestItemCacheEntity().apply {
    this.requestId = this@toCacheEntity.requestId
    this.userId = userId
    this.wasteId = this@toCacheEntity.wasteId
    this.materialName = this@toCacheEntity.materialName
    this.quantity = this@toCacheEntity.quantity
    this.unit = this@toCacheEntity.unit
    this.estimatedWeightKg = this@toCacheEntity.estimatedWeightKg
    this.notes = this@toCacheEntity.notes
    this.photoPath = this@toCacheEntity.photoPath
    this.createdAt = now.toString()
}

fun RequestItemDto.toCacheEntity(
    userId: String,
    now: Long = System.currentTimeMillis()
): RequestItemCacheEntity = RequestItemCacheEntity().apply {
    this.remoteId = this@toCacheEntity.id
    this.requestId = this@toCacheEntity.requestId
    this.userId = userId
    this.wasteId = this@toCacheEntity.wasteId
    this.materialName = this@toCacheEntity.materialName
    this.quantity = this@toCacheEntity.quantity
    this.unit = this@toCacheEntity.unit
    this.estimatedWeightKg = this@toCacheEntity.estimatedWeightKg
    this.verifiedWeightKg = this@toCacheEntity.verifiedWeightKg
    this.pointsAwarded = this@toCacheEntity.pointsAwarded
    this.notes = this@toCacheEntity.notes
    this.photoPath = this@toCacheEntity.photoPath
    this.createdAt = this@toCacheEntity.createdAt ?: now.toString()
}

fun ProfileDto.toCacheEntity(
    userId: String,
    now: Long = System.currentTimeMillis()
): ProfileCacheEntity = ProfileCacheEntity().apply {
    this.id = this@toCacheEntity.id?.takeIf { it.isNotBlank() } ?: userId
    this.fullName = this@toCacheEntity.fullName
    this.phone = this@toCacheEntity.phone
    this.avatarUrl = this@toCacheEntity.avatarUrl
    this.address = this@toCacheEntity.address
    this.createdAt = this@toCacheEntity.createdAt
    this.cachedAt = now
}

fun ProfileCacheEntity.toDto(): ProfileDto = ProfileDto(
    id = id,
    fullName = fullName,
    phone = phone,
    avatarUrl = avatarUrl,
    address = address,
    createdAt = createdAt
)

fun EcoPointsTransactionDto.toCacheEntity(
    userId: String,
    index: Int,
    now: Long = System.currentTimeMillis()
): EcoPointsTransactionCacheEntity = EcoPointsTransactionCacheEntity().apply {
    this.id = this@toCacheEntity.id?.takeIf { it.isNotBlank() }
        ?: "txn-${this@toCacheEntity.createdAt.orEmpty()}-${this@toCacheEntity.pointsDelta}-$index"
    this.userId = userId
    this.pointsDelta = this@toCacheEntity.pointsDelta
    this.description = this@toCacheEntity.description
    this.transactionType = this@toCacheEntity.transactionType
    this.createdAt = this@toCacheEntity.createdAt
    this.cachedAt = now
}

fun EcoPointsTransactionCacheEntity.toDto(): EcoPointsTransactionDto = EcoPointsTransactionDto(
    id = id,
    pointsDelta = pointsDelta,
    description = description,
    transactionType = transactionType,
    createdAt = createdAt
)

fun RequestItemMetricDto.toCacheEntity(
    userId: String,
    now: Long = System.currentTimeMillis()
): RequestItemMetricCacheEntity = RequestItemMetricCacheEntity().apply {
    this.userId = userId
    this.estimatedWeightKg = this@toCacheEntity.estimatedWeightKg
    this.verifiedWeightKg = this@toCacheEntity.verifiedWeightKg
    this.materialName = this@toCacheEntity.materialName
    this.category = this@toCacheEntity.category
    this.recordedAt = this@toCacheEntity.recordedAt
    this.cachedAt = now
}

fun RequestItemMetricCacheEntity.toDto(): RequestItemMetricDto = RequestItemMetricDto(
    estimatedWeightKg = estimatedWeightKg,
    verifiedWeightKg = verifiedWeightKg,
    materialName = materialName,
    createdAt = recordedAt,
    wasteCatalog = category?.let { WasteCategorySummaryDto(it) },
    collectionRequest = CollectionRequestMetricContextDto(
        status = "completed",
        updatedAt = recordedAt
    )
)
