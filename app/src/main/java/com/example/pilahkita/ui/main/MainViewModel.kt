package com.example.pilahkita.ui.main

import android.net.Uri
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import com.example.pilahkita.data.remote.model.*
import com.example.pilahkita.data.repository.PilahKitaRepository

/** Shared screen state for the five main destinations (MVVM + Repository). */
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PilahKitaRepository(application)

    val profile = MutableLiveData<ProfileDto?>()
    val wasteCatalog = MutableLiveData<List<WasteGuideDto>>()
    val wasteCatalogIsFallback = MutableLiveData(false)
    val wasteCatalogIsCached = MutableLiveData(false)
    val wasteCatalogLoading = MutableLiveData(false)
    val collectionPoints = MutableLiveData<List<CollectionPointDto>>()
    val requests = MutableLiveData<List<CollectionRequestDto>>()
    val ecoPoints = MutableLiveData<Int>()
    val verifiedWeightKg = MutableLiveData<Double>()
    val pointTransactions = MutableLiveData<List<EcoPointsTransactionDto>>()
    val rewards = MutableLiveData<List<RewardDto>>()
    val rewardRedemptions = MutableLiveData<List<RewardRedemptionDto>>()
    val verifiedMetrics = MutableLiveData<List<RequestItemMetricDto>>()
    val educationalContents = MutableLiveData<List<EducationalContentDto>>()
    val errorMessage = MutableLiveData<String?>()

    fun userId(): String? = repository.userId()
    fun userEmail(): String = repository.userEmail()

    fun loadSavedWasteGuides(callback: (List<com.example.pilahkita.data.local.entity.SavedWasteGuideEntity>) -> Unit) {
        repository.loadSavedWasteGuides(callback)
    }

    fun loadSavedWasteGuideIds(callback: (Set<String>) -> Unit) {
        repository.loadSavedWasteGuideIds(callback)
    }

    fun setSavedWasteGuide(
        id: String,
        name: String,
        category: String,
        description: String,
        sortingInstructions: String,
        recyclingInfo: String,
        imageUrl: String?,
        shouldSave: Boolean,
        callback: (Set<String>) -> Unit
    ) {
        repository.setSavedWasteGuide(
            id, name, category, description, sortingInstructions,
            recyclingInfo, imageUrl, shouldSave, callback
        )
    }

    fun loadCachedRequestDetails(
        requestId: String,
        callback: (com.example.pilahkita.data.local.relation.CollectionRequestWithItems?) -> Unit
    ) {
        repository.loadCachedRequestDetails(requestId, callback)
    }

    fun loadDashboard() {
        loadProfile()
        loadPoints()
        loadVerifiedWeight()
        loadRequests()
        loadWasteCatalog()
    }

    fun loadProfile() {
        repository.loadProfile { result, error ->
            profile.value = result
            if (error != null) errorMessage.value = error
        }
    }

    fun updateProfile(fullName: String, phone: String, address: String, callback: (Boolean, String?) -> Unit) {
        repository.updateProfile(fullName, phone, address) { success, error ->
            if (success) {
                val old = profile.value
                profile.value = ProfileDto(
                    id = old?.id,
                    fullName = fullName,
                    phone = phone,
                    avatarUrl = old?.avatarUrl,
                    address = address,
                    createdAt = old?.createdAt
                )
            }
            callback(success, error)
        }
    }

    fun loadWasteCatalog() {
        wasteCatalogLoading.value = true
        repository.loadWasteCatalog { result, error, isFallback, isCached ->
            wasteCatalog.value = result.orEmpty()
            wasteCatalogIsFallback.value = isFallback
            wasteCatalogIsCached.value = isCached
            wasteCatalogLoading.value = false
            if (error != null) errorMessage.value = error
        }
    }

    fun loadCollectionPoints() {
        repository.loadCollectionPoints { result, error ->
            collectionPoints.value = result.orEmpty()
            if (error != null) errorMessage.value = error
        }
    }

    fun loadRequests() {
        repository.loadRequests { result, error ->
            requests.value = result.orEmpty()
            if (error != null) errorMessage.value = error
        }
    }

    fun createRequest(request: CreateCollectionRequest, callback: (CollectionRequestDto?, String?) -> Unit) {
        repository.createRequest(request) { created, error ->
            if (created != null) loadRequests()
            callback(created, error)
        }
    }

    fun createRequestItem(item: CreateRequestItem, callback: (Boolean, String?) -> Unit) {
        repository.createRequestItem(item, callback)
    }

    fun uploadRequestPhoto(requestId: String, uri: Uri, callback: (String?, String?) -> Unit) {
        repository.uploadRequestPhoto(requestId, uri, callback)
    }

    fun updateRequest(requestId: String, address: String, notes: String, scheduledAt: String, callback: (Boolean, String?) -> Unit) {
        if (requestId.startsWith("req-demo-")) {
            requests.value = requests.value.orEmpty().map { row ->
                if (row.id == requestId) row.copy(address = address, notes = notes, scheduledAt = scheduledAt) else row
            }
            callback(true, "Data contoh diperbarui di sesi aplikasi ini.")
            return
        }
        repository.updateRequest(requestId, address, notes, scheduledAt) { success, error ->
            if (success) loadRequests()
            callback(success, error)
        }
    }

    fun cancelRequest(requestId: String, callback: (Boolean, String?) -> Unit) {
        if (requestId.startsWith("req-demo-")) {
            requests.value = requests.value.orEmpty().map { row ->
                if (row.id == requestId) row.copy(status = "cancelled") else row
            }
            callback(true, "Data contoh dibatalkan di sesi aplikasi ini.")
            return
        }
        repository.cancelRequest(requestId) { success, error ->
            if (success) loadRequests()
            callback(success, error)
        }
    }


    fun loadRewardsAndReports() {
        repository.loadPointsTransactions { rows, error ->
            pointTransactions.value = rows
            ecoPoints.value = rows.sumOf { it.pointsDelta }
            if (error != null) errorMessage.value = error
        }
        repository.loadRewards { rows, error ->
            rewards.value = rows
            if (error != null) errorMessage.value = error
        }
        repository.loadRewardRedemptions { rows, error ->
            rewardRedemptions.value = rows
            if (error != null) errorMessage.value = error
        }
        repository.loadVerifiedMetrics { rows, error ->
            verifiedMetrics.value = rows
            verifiedWeightKg.value = rows.sumOf { it.verifiedWeightKg ?: 0.0 }
            if (error != null) errorMessage.value = error
        }
        repository.loadEducationalContents { rows, error ->
            educationalContents.value = rows
            if (error != null) errorMessage.value = error
        }
        loadRequests()
    }

    fun redeemReward(rewardId: String, callback: (RedeemRewardResponse?, String?) -> Unit) {
        repository.redeemReward(rewardId) { result, error ->
            if (result != null) loadRewardsAndReports()
            callback(result, error)
        }
    }

    private fun loadPoints() {
        repository.loadPoints { result, error ->
            ecoPoints.value = result ?: 0
            if (error != null) errorMessage.value = error
        }
    }

    private fun loadVerifiedWeight() {
        repository.loadVerifiedWeight { result, error ->
            verifiedWeightKg.value = result ?: 0.0
            if (error != null) errorMessage.value = error
        }
    }
}
