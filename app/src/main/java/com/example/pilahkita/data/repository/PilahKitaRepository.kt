package com.example.pilahkita.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import com.example.pilahkita.core.session.SessionManager
import com.example.pilahkita.data.remote.api.PilahKitaApi
import com.example.pilahkita.data.remote.api.RetrofitClient
import com.example.pilahkita.data.remote.api.SupabaseErrorParser
import com.example.pilahkita.data.local.database.PilahKitaDatabase
import com.example.pilahkita.data.local.mapper.*
import com.example.pilahkita.data.local.entity.SavedWasteGuideEntity
import com.example.pilahkita.data.remote.model.*
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.Executors

class PilahKitaRepository(context: Context) {
    private val appContext = context.applicationContext
    private val api: PilahKitaApi = RetrofitClient.api(appContext)
    private val storageApi = RetrofitClient.storageApi(appContext)
    private val sessionManager = SessionManager(appContext)
    private val database = PilahKitaDatabase.getInstance(appContext)
    private val cacheDao = database.cacheDao()
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun userId(): String? = sessionManager.getSession()?.userId
    fun userEmail(): String = sessionManager.getUserEmail().orEmpty()

    fun loadSavedWasteGuides(callback: (List<SavedWasteGuideEntity>) -> Unit) {
        ioExecutor.execute {
            val rows = runCatching { database.savedWasteGuideDao().all }.getOrDefault(emptyList())
            mainHandler.post { callback(rows) }
        }
    }

    fun loadSavedWasteGuideIds(callback: (Set<String>) -> Unit) {
        ioExecutor.execute {
            val ids = runCatching { database.savedWasteGuideDao().allIds.toSet() }.getOrDefault(emptySet())
            mainHandler.post { callback(ids) }
        }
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
        ioExecutor.execute {
            val dao = database.savedWasteGuideDao()
            runCatching {
                if (shouldSave) {
                    dao.save(
                        SavedWasteGuideEntity(
                            id, name, category, description, sortingInstructions,
                            recyclingInfo, imageUrl, System.currentTimeMillis()
                        )
                    )
                } else {
                    dao.deleteById(id)
                }
            }
            val ids = runCatching { dao.allIds.toSet() }.getOrDefault(emptySet())
            mainHandler.post { callback(ids) }
        }
    }

    fun loadCachedRequestDetails(
        requestId: String,
        callback: (com.example.pilahkita.data.local.relation.CollectionRequestWithItems?) -> Unit
    ) {
        ioExecutor.execute {
            val details = runCatching { cacheDao.getRequestWithItems(requestId) }.getOrNull()
            mainHandler.post { callback(details) }
        }
    }


    /**
     * Compresses a user-selected photo and uploads it to the private request-photos
     * bucket. Only the storage path is returned; no public URL is exposed.
     */
    fun uploadRequestPhoto(requestId: String, uri: Uri, callback: (String?, String?) -> Unit) {
        val uid = userId()
        if (uid.isNullOrBlank()) {
            callback(null, "Sesi pengguna tidak ditemukan. Silakan masuk kembali.")
            return
        }
        if (!RetrofitClient.isConfigured) {
            callback(null, CONFIGURATION_ERROR)
            return
        }
        if (requestId.isBlank()) {
            callback(null, "ID permintaan tidak valid.")
            return
        }

        ioExecutor.execute {
            val bytes = runCatching { compressRequestPhoto(uri) }.getOrElse { error ->
                mainHandler.post { callback(null, error.localizedMessage ?: "Foto tidak dapat dibaca.") }
                return@execute
            }
            if (bytes.isEmpty() || bytes.size > 5 * 1024 * 1024) {
                mainHandler.post { callback(null, "Ukuran foto melebihi batas 5 MB.") }
                return@execute
            }
            val path = "$uid/$requestId/${UUID.randomUUID()}.jpg"
            val body = bytes.toRequestBody("image/jpeg".toMediaType())
            storageApi.uploadRequestPhoto(path, body).enqueue(object : Callback<ResponseBody> {
                override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                    if (response.isSuccessful) {
                        response.body()?.close()
                        mainHandler.post { callback(path, null) }
                    } else {
                        val error = response.errorBody()?.string().orEmpty()
                        mainHandler.post {
                            callback(null, SupabaseErrorParser.friendlyMessage(
                                response.code(), error, "Foto gagal diunggah ke penyimpanan.")
                            )
                        }
                    }
                }

                override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                    mainHandler.post { callback(null, t.localizedMessage ?: "Foto gagal diunggah.") }
                }
            })
        }
    }

    private fun compressRequestPhoto(uri: Uri): ByteArray {
        val resolver = appContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            ?: throw IllegalArgumentException("File foto tidak dapat dibuka.")

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalArgumentException("Format foto tidak didukung.")
        }
        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > 1600) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IllegalArgumentException("Foto tidak dapat diproses.")

        return try {
            ByteArrayOutputStream().use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, output)
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
    }

    fun loadProfile(callback: (ProfileDto?, String?) -> Unit) {
        val id = userId()
        if (id.isNullOrBlank()) {
            callback(null, "Sesi pengguna tidak ditemukan. Silakan masuk kembali.")
            return
        }
        ioExecutor.execute {
            val cached = runCatching { cacheDao.getProfile(id)?.toDto() }.getOrNull()
            mainHandler.post {
                if (cached != null) callback(cached, null)
                if (!RetrofitClient.isConfigured) {
                    if (cached == null) callback(null, CONFIGURATION_ERROR)
                    return@post
                }
                api.getProfile(idFilter = "eq.$id").enqueue(object : Callback<List<ProfileDto>> {
                    override fun onResponse(
                        call: Call<List<ProfileDto>>,
                        response: Response<List<ProfileDto>>
                    ) {
                        val remote = response.body().orEmpty().firstOrNull()
                        if (response.isSuccessful && remote != null) {
                            ioExecutor.execute {
                                runCatching { cacheDao.upsertProfile(remote.toCacheEntity(id)) }
                                mainHandler.post { callback(remote, null) }
                            }
                        } else if (cached == null) {
                            callback(
                                null,
                                remoteError(response, "Profil belum ditemukan di Supabase. Periksa trigger pembuatan profil.")
                            )
                        }
                    }

                    override fun onFailure(call: Call<List<ProfileDto>>, t: Throwable) {
                        if (cached == null) {
                            callback(null, t.localizedMessage ?: "Profil belum dapat dimuat.")
                        }
                    }
                })
            }
        }
    }

    fun updateProfile(
        fullName: String,
        phone: String,
        address: String,
        callback: (Boolean, String?) -> Unit
    ) {
        val id = userId()
        if (id.isNullOrBlank()) {
            callback(false, "Sesi pengguna tidak ditemukan.")
            return
        }
        if (!RetrofitClient.isConfigured) {
            callback(false, CONFIGURATION_ERROR)
            return
        }

        val changes = mapOf(
            "full_name" to fullName,
            "phone" to phone,
            "address" to address
        )
        api.updateProfile(idFilter = "eq.$id", changes = changes)
            .enqueue(object : Callback<List<ProfileDto>> {
                override fun onResponse(
                    call: Call<List<ProfileDto>>,
                    response: Response<List<ProfileDto>>
                ) {
                    val updated = response.body().orEmpty().firstOrNull()
                    val success = response.isSuccessful && updated != null
                    if (success && updated != null) {
                        ioExecutor.execute {
                            runCatching { cacheDao.upsertProfile(updated.toCacheEntity(id)) }
                            mainHandler.post { callback(true, null) }
                        }
                    } else {
                        callback(
                            false,
                            remoteError(response, "Profil belum tersedia atau perubahan tidak tersimpan.")
                        )
                    }
                }

                override fun onFailure(call: Call<List<ProfileDto>>, t: Throwable) {
                    callback(false, t.localizedMessage ?: "Perubahan profil gagal disimpan.")
                }
            })
    }

    fun loadWasteCatalog(callback: (List<WasteGuideDto>?, String?, Boolean, Boolean) -> Unit) {
        ioExecutor.execute {
            val cachedRows = runCatching { cacheDao.getWasteGuides() }.getOrDefault(emptyList())
            val cachedDtos = cachedRows.map { it.toDto() }
            mainHandler.post {
                if (cachedDtos.isNotEmpty()) {
                    callback(cachedDtos, "Katalog tersimpan di perangkat.", true, true)
                }
                if (!RetrofitClient.isConfigured) {
                    if (cachedDtos.isEmpty()) {
                        callback(
                            dummyWasteCatalog(),
                            "Supabase belum dikonfigurasi. Menampilkan panduan dasar offline.",
                            true,
                            false
                        )
                    }
                    return@post
                }
                api.getWasteCatalog().enqueue(object : Callback<List<WasteGuideDto>> {
                    override fun onResponse(
                        call: Call<List<WasteGuideDto>>,
                        response: Response<List<WasteGuideDto>>
                    ) {
                        val body = response.body().orEmpty()
                        if (response.isSuccessful && body.isNotEmpty()) {
                            ioExecutor.execute {
                                runCatching {
                                    database.runInTransaction {
                                        cacheDao.clearWasteGuides()
                                        cacheDao.upsertWasteGuides(body.map { it.toCacheEntity() })
                                    }
                                }
                                mainHandler.post { callback(body, null, false, false) }
                            }
                        } else if (cachedDtos.isNotEmpty()) {
                            callback(cachedDtos, "Katalog online kosong. Menampilkan data tersimpan.", true, true)
                        } else {
                            val message = if (response.isSuccessful) {
                                "Katalog Supabase masih kosong. Menampilkan panduan dasar."
                            } else {
                                remoteError(response, "Katalog online belum dapat dimuat. Menampilkan panduan dasar.")
                            }
                            callback(dummyWasteCatalog(), message, true, false)
                        }
                    }

                    override fun onFailure(call: Call<List<WasteGuideDto>>, t: Throwable) {
                        if (cachedDtos.isNotEmpty()) {
                            callback(cachedDtos, "Koneksi tidak tersedia. Menampilkan katalog tersimpan.", true, true)
                        } else {
                            callback(
                                dummyWasteCatalog(),
                                t.localizedMessage ?: "Koneksi katalog tidak tersedia. Menampilkan panduan dasar.",
                                true,
                                false
                            )
                        }
                    }
                })
            }
        }
    }

    fun loadCollectionPoints(callback: (List<CollectionPointDto>?, String?) -> Unit) {
        ioExecutor.execute {
            val cached = runCatching {
                cacheDao.getCollectionPoints().map { it.toDto() }
            }.getOrDefault(emptyList())
            mainHandler.post {
                if (cached.isNotEmpty()) callback(cached, null)
                if (!RetrofitClient.isConfigured) {
                    if (cached.isEmpty()) callback(emptyList(), CONFIGURATION_ERROR)
                    return@post
                }
                api.getCollectionPoints().enqueue(object : Callback<List<CollectionPointDto>> {
                    override fun onResponse(
                        call: Call<List<CollectionPointDto>>,
                        response: Response<List<CollectionPointDto>>
                    ) {
                        val body = response.body().orEmpty()
                        if (response.isSuccessful) {
                            ioExecutor.execute {
                                runCatching {
                                    database.runInTransaction {
                                        cacheDao.clearCollectionPoints()
                                        if (body.isNotEmpty()) {
                                            cacheDao.upsertCollectionPoints(body.map { it.toCacheEntity() })
                                        }
                                    }
                                }
                                mainHandler.post { callback(body, null) }
                            }
                        } else if (cached.isEmpty()) {
                            callback(
                                emptyList(),
                                remoteError(response, "Mitra pengumpulan belum dapat dimuat.")
                            )
                        }
                    }

                    override fun onFailure(call: Call<List<CollectionPointDto>>, t: Throwable) {
                        if (cached.isEmpty()) {
                            callback(emptyList(), t.localizedMessage ?: "Koneksi mitra tidak tersedia.")
                        }
                    }
                })
            }
        }
    }

    fun loadRequests(callback: (List<CollectionRequestDto>?, String?) -> Unit) {
        val id = userId()
        if (id.isNullOrBlank()) {
            callback(emptyList(), "Sesi pengguna tidak ditemukan. Silakan masuk kembali.")
            return
        }
        ioExecutor.execute {
            val cached = runCatching { cacheDao.getRequests(id).map { it.toDto() } }
                .getOrDefault(emptyList())
            mainHandler.post {
                if (cached.isNotEmpty()) callback(cached, null)
                if (!RetrofitClient.isConfigured) {
                    if (cached.isEmpty()) callback(emptyList(), CONFIGURATION_ERROR)
                    return@post
                }
                api.getCollectionRequests(userIdFilter = "eq.$id")
                    .enqueue(object : Callback<List<CollectionRequestDto>> {
                        override fun onResponse(
                            call: Call<List<CollectionRequestDto>>,
                            response: Response<List<CollectionRequestDto>>
                        ) {
                            val body = response.body().orEmpty()
                            if (response.isSuccessful) {
                                ioExecutor.execute {
                                    if (body.isNotEmpty()) {
                                        val entities = body.mapNotNull { it.toCacheEntity(id) }
                                        runCatching { cacheDao.upsertRequests(entities) }
                                        mainHandler.post { callback(body, null) }
                                        refreshRequestItems(id, entities.map { it.id })
                                    } else {
                                        runCatching {
                                            database.runInTransaction {
                                                cacheDao.clearRequestsForUser(id)
                                                cacheDao.clearRequestItemsForUser(id)
                                            }
                                        }
                                        mainHandler.post { callback(emptyList(), null) }
                                    }
                                }
                            } else if (cached.isEmpty()) {
                                callback(
                                    emptyList(),
                                    remoteError(response, "Riwayat permintaan belum dapat dimuat.")
                                )
                            }
                        }

                        override fun onFailure(call: Call<List<CollectionRequestDto>>, t: Throwable) {
                            if (cached.isEmpty()) {
                                callback(emptyList(), t.localizedMessage ?: "Koneksi riwayat permintaan tidak tersedia.")
                            }
                        }
                    })
            }
        }
    }

    fun createRequest(
        request: CreateCollectionRequest,
        callback: (CollectionRequestDto?, String?) -> Unit
    ) {
        val uid = userId()
        if (uid.isNullOrBlank()) {
            callback(null, "Sesi pengguna tidak ditemukan. Silakan masuk kembali.")
            return
        }
        if (request.userId != uid) {
            callback(null, "Permintaan tidak sesuai dengan akun yang sedang masuk.")
            return
        }
        if (!RetrofitClient.isConfigured) {
            callback(null, CONFIGURATION_ERROR)
            return
        }

        api.createCollectionRequest(request).enqueue(object : Callback<List<CollectionRequestDto>> {
            override fun onResponse(
                call: Call<List<CollectionRequestDto>>,
                response: Response<List<CollectionRequestDto>>
            ) {
                val created = response.body()?.firstOrNull()
                if (response.isSuccessful && created != null) {
                    ioExecutor.execute {
                        runCatching { created.toCacheEntity(uid)?.let { cacheDao.upsertRequest(it) } }
                        mainHandler.post { callback(created, null) }
                    }
                } else if (response.isSuccessful) {
                    callback(null, "Server menerima permintaan tetapi tidak mengembalikan ID. Periksa Prefer: return=representation.")
                } else {
                    callback(null, remoteError(response, "Permintaan belum dapat dikirim."))
                }
            }

            override fun onFailure(call: Call<List<CollectionRequestDto>>, t: Throwable) {
                callback(null, t.localizedMessage ?: "Permintaan belum dapat dikirim.")
            }
        })
    }

    fun createRequestItem(item: CreateRequestItem, callback: (Boolean, String?) -> Unit) {
        val uid = userId()
        if (uid.isNullOrBlank()) {
            callback(false, "Sesi pengguna tidak ditemukan. Silakan masuk kembali.")
            return
        }
        if (!RetrofitClient.isConfigured) {
            callback(false, CONFIGURATION_ERROR)
            return
        }
        api.createRequestItem(item).enqueue(object : Callback<List<RequestItemDto>> {
            override fun onResponse(
                call: Call<List<RequestItemDto>>,
                response: Response<List<RequestItemDto>>
            ) {
                if (response.isSuccessful) {
                    val returnedItem = response.body().orEmpty().firstOrNull()
                    ioExecutor.execute {
                        runCatching {
                            val local = returnedItem?.toCacheEntity(uid) ?: item.toCacheEntity(uid)
                            cacheDao.insertRequestItem(local)
                        }
                        mainHandler.post { callback(true, null) }
                    }
                } else {
                    callback(false, remoteError(response, "Detail sampah belum dapat disimpan."))
                }
            }

            override fun onFailure(call: Call<List<RequestItemDto>>, t: Throwable) {
                callback(false, t.localizedMessage ?: "Detail sampah belum dapat disimpan.")
            }
        })
    }

    fun updateRequest(requestId: String, address: String, notes: String, scheduledAt: String, callback: (Boolean, String?) -> Unit) {
        val uid = userId()
        if (uid.isNullOrBlank()) {
            callback(false, "Sesi pengguna tidak ditemukan.")
            return
        }
        if (!RetrofitClient.isConfigured) {
            callback(false, CONFIGURATION_ERROR)
            return
        }
        val changes = mapOf(
            "address" to address,
            "notes" to notes,
            "scheduled_at" to scheduledAt
        )
        api.updateCollectionRequest(
            idFilter = "eq.$requestId",
            userIdFilter = "eq.$uid",
            changes = changes
        ).enqueue(object : Callback<List<CollectionRequestDto>> {
            override fun onResponse(call: Call<List<CollectionRequestDto>>, response: Response<List<CollectionRequestDto>>) {
                val updated = response.body().orEmpty().firstOrNull()
                val success = response.isSuccessful && updated != null
                if (success && updated != null) {
                    ioExecutor.execute {
                        runCatching { updated.toCacheEntity(uid)?.let { cacheDao.upsertRequest(it) } }
                        mainHandler.post { callback(true, null) }
                    }
                } else {
                    callback(false, remoteError(response, "Permintaan tidak dapat diubah. Pastikan statusnya masih menunggu dan SQL Phase 06 sudah dijalankan."))
                }
            }

            override fun onFailure(call: Call<List<CollectionRequestDto>>, t: Throwable) {
                callback(false, t.localizedMessage ?: "Perubahan permintaan gagal disimpan.")
            }
        })
    }

    fun cancelRequest(requestId: String, callback: (Boolean, String?) -> Unit) {
        val uid = userId()
        if (uid.isNullOrBlank()) {
            callback(false, "Sesi pengguna tidak ditemukan.")
            return
        }
        if (!RetrofitClient.isConfigured) {
            callback(false, CONFIGURATION_ERROR)
            return
        }
        val changes = mapOf(
            "status" to "cancelled"
        )
        api.updateCollectionRequest(
            idFilter = "eq.$requestId",
            userIdFilter = "eq.$uid",
            changes = changes
        ).enqueue(object : Callback<List<CollectionRequestDto>> {
            override fun onResponse(call: Call<List<CollectionRequestDto>>, response: Response<List<CollectionRequestDto>>) {
                val updated = response.body().orEmpty().firstOrNull()
                val success = response.isSuccessful && updated != null
                if (success && updated != null) {
                    ioExecutor.execute {
                        runCatching { updated.toCacheEntity(uid)?.let { cacheDao.upsertRequest(it) } }
                        mainHandler.post { callback(true, null) }
                    }
                } else {
                    callback(false, remoteError(response, "Permintaan tidak dapat dibatalkan."))
                }
            }

            override fun onFailure(call: Call<List<CollectionRequestDto>>, t: Throwable) {
                callback(false, t.localizedMessage ?: "Pembatalan permintaan gagal.")
            }
        })
    }

    private fun refreshRequestItems(userId: String, requestIds: List<String>) {
        if (requestIds.isEmpty()) {
            runCatching { cacheDao.clearRequestItemsForUser(userId) }
            return
        }
        val filter = "in.(${requestIds.joinToString(",")})"
        api.getRequestItems(requestIdsFilter = filter).enqueue(object : Callback<List<RequestItemDto>> {
            override fun onResponse(call: Call<List<RequestItemDto>>, response: Response<List<RequestItemDto>>) {
                if (!response.isSuccessful) return
                val rows = response.body().orEmpty()
                ioExecutor.execute {
                    runCatching {
                        database.runInTransaction {
                            cacheDao.clearRequestItemsForUser(userId)
                            if (rows.isNotEmpty()) {
                                cacheDao.insertRequestItems(rows.map { it.toCacheEntity(userId) })
                            }
                        }
                    }
                }
            }

            override fun onFailure(call: Call<List<RequestItemDto>>, t: Throwable) {
                // Keep the last known local request-item cache when refresh is unavailable.
            }
        })
    }


    fun loadPointsTransactions(callback: (List<EcoPointsTransactionDto>, String?) -> Unit) {
        val uid = userId()
        if (uid.isNullOrBlank()) {
            callback(emptyList(), "Sesi pengguna tidak ditemukan.")
            return
        }
        ioExecutor.execute {
            val cachedRows = runCatching {
                cacheDao.getEcoPointsTransactions(uid).map { it.toDto() }
            }.getOrDefault(emptyList())
            mainHandler.post {
                if (cachedRows.isNotEmpty()) callback(cachedRows, null)
                if (!RetrofitClient.isConfigured) {
                    if (cachedRows.isEmpty()) callback(emptyList(), CONFIGURATION_ERROR)
                    return@post
                }
                api.getPointsTransactions(userIdFilter = "eq.$uid")
                    .enqueue(object : Callback<List<EcoPointsTransactionDto>> {
                        override fun onResponse(
                            call: Call<List<EcoPointsTransactionDto>>,
                            response: Response<List<EcoPointsTransactionDto>>
                        ) {
                            if (!response.isSuccessful) {
                                if (cachedRows.isEmpty()) callback(
                                    emptyList(),
                                    remoteError(response, "Riwayat EcoPoints belum dapat dimuat.")
                                )
                                return
                            }
                            val body = response.body().orEmpty()
                            ioExecutor.execute {
                                runCatching {
                                    database.runInTransaction {
                                        cacheDao.clearEcoPointsTransactions(uid)
                                        if (body.isNotEmpty()) {
                                            cacheDao.upsertEcoPointsTransactions(
                                                body.mapIndexed { index, row -> row.toCacheEntity(uid, index) }
                                            )
                                        }
                                    }
                                }
                                mainHandler.post { callback(body, null) }
                            }
                        }

                        override fun onFailure(call: Call<List<EcoPointsTransactionDto>>, t: Throwable) {
                            if (cachedRows.isEmpty()) callback(
                                emptyList(),
                                t.localizedMessage ?: "Riwayat EcoPoints belum dapat dimuat."
                            )
                        }
                    })
            }
        }
    }

    fun loadRewards(callback: (List<RewardDto>, String?) -> Unit) {
        if (!RetrofitClient.isConfigured) {
            callback(emptyList(), CONFIGURATION_ERROR)
            return
        }
        api.getRewards().enqueue(object : Callback<List<RewardDto>> {
            override fun onResponse(call: Call<List<RewardDto>>, response: Response<List<RewardDto>>) {
                if (response.isSuccessful) {
                    callback(response.body().orEmpty(), null)
                } else {
                    callback(emptyList(), remoteError(response, "Katalog reward belum dapat dimuat."))
                }
            }

            override fun onFailure(call: Call<List<RewardDto>>, t: Throwable) {
                callback(emptyList(), t.localizedMessage ?: "Katalog reward belum dapat dimuat.")
            }
        })
    }

    fun loadRewardRedemptions(callback: (List<RewardRedemptionDto>, String?) -> Unit) {
        val uid = userId()
        if (uid.isNullOrBlank()) {
            callback(emptyList(), "Sesi pengguna tidak ditemukan.")
            return
        }
        if (!RetrofitClient.isConfigured) {
            callback(emptyList(), CONFIGURATION_ERROR)
            return
        }
        api.getRewardRedemptions(userIdFilter = "eq.$uid")
            .enqueue(object : Callback<List<RewardRedemptionDto>> {
                override fun onResponse(
                    call: Call<List<RewardRedemptionDto>>,
                    response: Response<List<RewardRedemptionDto>>
                ) {
                    if (response.isSuccessful) {
                        callback(response.body().orEmpty(), null)
                    } else {
                        callback(emptyList(), remoteError(response, "Riwayat penukaran belum dapat dimuat."))
                    }
                }

                override fun onFailure(call: Call<List<RewardRedemptionDto>>, t: Throwable) {
                    callback(emptyList(), t.localizedMessage ?: "Riwayat penukaran belum dapat dimuat.")
                }
            })
    }

    fun redeemReward(rewardId: String, callback: (RedeemRewardResponse?, String?) -> Unit) {
        val uid = userId()
        if (uid.isNullOrBlank()) {
            callback(null, "Sesi pengguna tidak ditemukan. Silakan masuk kembali.")
            return
        }
        if (rewardId.isBlank()) {
            callback(null, "Reward yang dipilih tidak valid.")
            return
        }
        if (!RetrofitClient.isConfigured) {
            callback(null, CONFIGURATION_ERROR)
            return
        }
        api.redeemReward(RedeemRewardRequest(rewardId))
            .enqueue(object : Callback<RedeemRewardResponse> {
                override fun onResponse(
                    call: Call<RedeemRewardResponse>,
                    response: Response<RedeemRewardResponse>
                ) {
                    val result = response.body()
                    if (response.isSuccessful && result != null) {
                        callback(result, null)
                    } else {
                        callback(null, remoteError(response, "Penukaran reward belum berhasil."))
                    }
                }

                override fun onFailure(call: Call<RedeemRewardResponse>, t: Throwable) {
                    callback(null, t.localizedMessage ?: "Penukaran reward belum berhasil.")
                }
            })
    }

    fun loadVerifiedMetrics(callback: (List<RequestItemMetricDto>, String?) -> Unit) {
        val uid = userId()
        if (uid.isNullOrBlank()) {
            callback(emptyList(), "Sesi pengguna tidak ditemukan.")
            return
        }
        ioExecutor.execute {
            val cachedRows = runCatching {
                cacheDao.getRequestItemMetrics(uid).map { it.toDto() }
            }.getOrDefault(emptyList())
            mainHandler.post {
                if (cachedRows.isNotEmpty()) callback(cachedRows, null)
                if (!RetrofitClient.isConfigured) {
                    if (cachedRows.isEmpty()) callback(emptyList(), CONFIGURATION_ERROR)
                    return@post
                }
                api.getMyRequestItemMetrics(userIdFilter = "eq.$uid", statusFilter = "eq.completed")
                    .enqueue(object : Callback<List<RequestItemMetricDto>> {
                        override fun onResponse(
                            call: Call<List<RequestItemMetricDto>>,
                            response: Response<List<RequestItemMetricDto>>
                        ) {
                            if (!response.isSuccessful) {
                                if (cachedRows.isEmpty()) callback(
                                    emptyList(),
                                    remoteError(response, "Laporan sampah terverifikasi belum dapat dimuat.")
                                )
                                return
                            }
                            val body = response.body().orEmpty()
                            ioExecutor.execute {
                                runCatching {
                                    database.runInTransaction {
                                        cacheDao.clearRequestItemMetrics(uid)
                                        if (body.isNotEmpty()) {
                                            cacheDao.insertRequestItemMetrics(body.map { it.toCacheEntity(uid) })
                                        }
                                    }
                                }
                                mainHandler.post { callback(body, null) }
                            }
                        }

                        override fun onFailure(call: Call<List<RequestItemMetricDto>>, t: Throwable) {
                            if (cachedRows.isEmpty()) callback(
                                emptyList(),
                                t.localizedMessage ?: "Laporan sampah terverifikasi belum dapat dimuat."
                            )
                        }
                    })
            }
        }
    }

    fun loadEducationalContents(callback: (List<EducationalContentDto>, String?) -> Unit) {
        if (!RetrofitClient.isConfigured) {
            callback(emptyList(), CONFIGURATION_ERROR)
            return
        }
        api.getEducationalContents().enqueue(object : Callback<List<EducationalContentDto>> {
            override fun onResponse(
                call: Call<List<EducationalContentDto>>,
                response: Response<List<EducationalContentDto>>
            ) {
                if (response.isSuccessful) {
                    callback(response.body().orEmpty(), null)
                } else {
                    callback(emptyList(), remoteError(response, "Konten edukasi belum dapat dimuat."))
                }
            }

            override fun onFailure(call: Call<List<EducationalContentDto>>, t: Throwable) {
                callback(emptyList(), t.localizedMessage ?: "Konten edukasi belum dapat dimuat.")
            }
        })
    }

    fun loadNotifications(callback: (List<NotificationDto>, String?) -> Unit) {
        val uid = userId()
        if (uid.isNullOrBlank()) {
            callback(emptyList(), "Sesi pengguna tidak ditemukan.")
            return
        }
        if (!RetrofitClient.isConfigured) {
            callback(emptyList(), CONFIGURATION_ERROR)
            return
        }
        api.getNotifications(userIdFilter = "eq.$uid")
            .enqueue(object : Callback<List<NotificationDto>> {
                override fun onResponse(
                    call: Call<List<NotificationDto>>,
                    response: Response<List<NotificationDto>>
                ) {
                    if (response.isSuccessful) callback(response.body().orEmpty(), null)
                    else callback(emptyList(), remoteError(response, "Notifikasi belum dapat dimuat."))
                }

                override fun onFailure(call: Call<List<NotificationDto>>, t: Throwable) {
                    callback(emptyList(), t.localizedMessage ?: "Notifikasi belum dapat dimuat.")
                }
            })
    }

    fun markNotificationRead(notificationId: String, callback: (Boolean) -> Unit) {
        val uid = userId()
        if (uid.isNullOrBlank() || notificationId.isBlank() || !RetrofitClient.isConfigured) {
            callback(false)
            return
        }
        api.markNotificationRead(
            idFilter = "eq.$notificationId",
            userIdFilter = "eq.$uid",
            changes = mapOf("is_read" to true)
        ).enqueue(object : Callback<ResponseBody> {
            override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                response.body()?.close()
                callback(response.isSuccessful)
            }

            override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                callback(false)
            }
        })
    }

    fun loadPoints(callback: (Int?, String?) -> Unit) {
        val uid = userId()
        if (uid.isNullOrBlank()) {
            callback(0, "Sesi pengguna tidak ditemukan.")
            return
        }
        ioExecutor.execute {
            val cachedRows = runCatching { cacheDao.getEcoPointsTransactions(uid) }
                .getOrDefault(emptyList())
            val cachedTotal = cachedRows.sumOf { it.pointsDelta }
            mainHandler.post {
                if (cachedRows.isNotEmpty()) callback(cachedTotal, null)
                if (!RetrofitClient.isConfigured) {
                    if (cachedRows.isEmpty()) callback(0, CONFIGURATION_ERROR)
                    return@post
                }
                api.getPointsTransactions(userIdFilter = "eq.$uid")
                    .enqueue(object : Callback<List<EcoPointsTransactionDto>> {
                        override fun onResponse(
                            call: Call<List<EcoPointsTransactionDto>>,
                            response: Response<List<EcoPointsTransactionDto>>
                        ) {
                            if (!response.isSuccessful) {
                                if (cachedRows.isEmpty()) {
                                    callback(0, remoteError(response, "EcoPoints belum dapat dimuat."))
                                }
                                return
                            }
                            val body = response.body().orEmpty()
                            ioExecutor.execute {
                                runCatching {
                                    database.runInTransaction {
                                        cacheDao.clearEcoPointsTransactions(uid)
                                        if (body.isNotEmpty()) {
                                            cacheDao.upsertEcoPointsTransactions(
                                                body.mapIndexed { index, row -> row.toCacheEntity(uid, index) }
                                            )
                                        }
                                    }
                                }
                                mainHandler.post { callback(body.sumOf { it.pointsDelta }, null) }
                            }
                        }

                        override fun onFailure(call: Call<List<EcoPointsTransactionDto>>, t: Throwable) {
                            if (cachedRows.isEmpty()) {
                                callback(0, t.localizedMessage ?: "EcoPoints belum dapat dimuat.")
                            }
                        }
                    })
            }
        }
    }

    fun loadVerifiedWeight(callback: (Double?, String?) -> Unit) {
        loadVerifiedMetrics { rows, error ->
            callback(rows.sumOf { it.verifiedWeightKg ?: 0.0 }, error)
        }
    }

    private fun dummyWasteCatalog(): List<WasteGuideDto> = listOf(
        WasteGuideDto(name = "Botol plastik PET", category = "Plastik", description = "Botol minuman PET kosong dapat dikumpulkan sebagai material daur ulang.", sortingInstructions = "Kosongkan isi botol. Bilas bila kotor, keringkan, lalu pipihkan. Pisahkan tutup dan label jika diminta oleh mitra.", recyclingInfo = "PET dapat diolah menjadi serat tekstil, lembaran, dan produk plastik daur ulang. Pastikan mitra tujuan menerima PET."),
        WasteGuideDto(name = "Gelas plastik", category = "Plastik", description = "Gelas plastik sekali pakai perlu dipastikan jenis dan kondisinya sebelum dikumpulkan.", sortingInstructions = "Kosongkan sisa minuman, bilas, keringkan, dan pisahkan dari sedotan serta sisa makanan.", recyclingInfo = "Sebagian gelas plastik dapat didaur ulang sesuai jenis resin dan fasilitas pengolah yang tersedia."),
        WasteGuideDto(name = "Kantong plastik", category = "Plastik", description = "Kantong plastik tipis sering memerlukan jalur pengumpulan khusus.", sortingInstructions = "Bersihkan dari sisa isi, pastikan kering, lalu kumpulkan terpisah. Tanyakan penerimaan kepada mitra sebelum disetor.", recyclingInfo = "Kantong plastik tertentu dapat diproses menjadi bahan plastik daur ulang jika tersedia fasilitas yang sesuai."),
        WasteGuideDto(name = "Kemasan sachet", category = "Plastik", description = "Kemasan sachet umumnya merupakan kemasan multilapis sehingga tidak selalu diterima bank sampah.", sortingInstructions = "Kosongkan dan bersihkan sisa produk. Keringkan dan pisahkan dari plastik bernilai daur ulang umum.", recyclingInfo = "Pengolahan sachet memerlukan fasilitas atau program khusus. Periksa ketentuan mitra terlebih dahulu."),
        WasteGuideDto(name = "Kardus bekas", category = "Kertas", description = "Kardus bersih dan kering dapat dikumpulkan untuk didaur ulang.", sortingInstructions = "Lepaskan isi dan bahan pengikat yang tidak diperlukan. Pastikan kardus tidak basah atau berminyak, kemudian lipat agar ringkas.", recyclingInfo = "Serat kardus dapat diolah kembali menjadi kertas atau karton baru."),
        WasteGuideDto(name = "Kertas HVS", category = "Kertas", description = "Kertas tulis dan cetak dapat didaur ulang jika bersih dan tidak terkontaminasi.", sortingInstructions = "Pisahkan dari tisu, kertas berminyak, dan sampah makanan. Susun atau ikat agar mudah ditimbang.", recyclingInfo = "Serat kertas dapat digunakan kembali sebagai bahan baku kertas daur ulang."),
        WasteGuideDto(name = "Koran dan majalah", category = "Kertas", description = "Koran dan majalah bekas dapat dikumpulkan dalam keadaan kering.", sortingInstructions = "Lepaskan plastik pembungkus. Jaga agar kertas tidak basah dan ikat dalam tumpukan rapi.", recyclingInfo = "Kertas koran dapat diproses kembali menjadi produk kertas sesuai kualitas seratnya."),
        WasteGuideDto(name = "Kaleng minuman", category = "Logam", description = "Kaleng aluminium dapat didaur ulang berulang kali melalui fasilitas pengolahan logam.", sortingInstructions = "Kosongkan, bilas, dan keringkan. Pipihkan dengan aman jika memungkinkan, tanpa membuat tepi tajam terbuka.", recyclingInfo = "Aluminium dapat dilebur dan digunakan kembali sebagai bahan baku produk logam."),
        WasteGuideDto(name = "Kaleng makanan", category = "Logam", description = "Kaleng makanan berbahan baja atau aluminium perlu dipisahkan dari sisa makanan.", sortingInstructions = "Kosongkan, bilas, keringkan, dan pastikan tidak ada sisa makanan. Hati-hati terhadap bagian tepi yang tajam.", recyclingInfo = "Logam dapat dipilah dan dilebur untuk menjadi bahan baku baru."),
        WasteGuideDto(name = "Botol kaca", category = "Kaca", description = "Botol kaca dapat digunakan kembali atau didaur ulang jika dikumpulkan dengan aman.", sortingInstructions = "Kosongkan dan bilas botol. Pisahkan berdasarkan warna bila diminta mitra. Jangan masukkan pecahan kaca tanpa pembungkus yang aman.", recyclingInfo = "Kaca dapat dilebur dan dibentuk kembali menjadi produk kaca."),
        WasteGuideDto(name = "Sisa sayur dan buah", category = "Organik", description = "Sisa sayur dan buah dapat diolah melalui pengomposan.", sortingInstructions = "Pisahkan dari plastik, logam, minyak, dan bahan non-organik. Tiriskan cairan berlebih sebelum dimasukkan ke wadah organik.", recyclingInfo = "Material organik dapat diolah menjadi kompos untuk membantu memperbaiki kualitas tanah."),
        WasteGuideDto(name = "Daun kering", category = "Organik", description = "Daun kering dan potongan tanaman dapat dimanfaatkan sebagai bahan kompos.", sortingInstructions = "Pisahkan dari sampah anorganik. Cacah daun berukuran besar agar lebih mudah terurai.", recyclingInfo = "Daun kering dapat menjadi bahan kompos atau mulsa tanaman."),
        WasteGuideDto(name = "Minyak jelantah", category = "Minyak Jelantah", description = "Minyak goreng bekas tidak boleh dibuang langsung ke saluran air atau tanah.", sortingInstructions = "Dinginkan minyak sepenuhnya. Saring sisa makanan, masukkan ke botol atau jeriken tertutup, dan jangan mencampurnya dengan air.", recyclingInfo = "Minyak jelantah dapat dimanfaatkan oleh pengolah khusus, misalnya sebagai bahan baku produk turunan. Pastikan diserahkan kepada pengumpul yang sesuai."),
        WasteGuideDto(name = "Baterai bekas", category = "Elektronik", description = "Baterai bekas memerlukan penanganan terpisah dan tidak boleh dicampur dengan sampah rumah tangga biasa.", sortingInstructions = "Jangan dibongkar atau dibakar. Simpan di tempat kering, lindungi terminal baterai dari kontak dengan benda logam, dan serahkan ke fasilitas pengumpulan yang menerima baterai bekas.", recyclingInfo = "Komponen baterai dapat diproses melalui fasilitas pengelolaan limbah khusus."),
        WasteGuideDto(name = "Kabel dan charger rusak", category = "Elektronik", description = "Kabel, adaptor, dan charger yang tidak terpakai termasuk limbah elektronik kecil.", sortingInstructions = "Pisahkan dari sampah umum. Jangan dibakar atau dibongkar sendiri. Simpan kering dan cari fasilitas pengumpulan limbah elektronik.", recyclingInfo = "Sebagian komponen logam dan plastik dapat dipulihkan melalui pengolahan limbah elektronik yang sesuai."),
        WasteGuideDto(name = "Lampu LED bekas", category = "Elektronik", description = "Lampu LED bekas termasuk limbah elektronik dan sebaiknya dikumpulkan terpisah.", sortingInstructions = "Jangan dihancurkan. Simpan dalam kemasan agar tidak pecah dan serahkan ke titik pengumpulan limbah elektronik yang menerima lampu.")
    )

    private fun remoteError(response: Response<*>, fallback: String): String =
        SupabaseErrorParser.friendlyMessage(
            statusCode = response.code(),
            rawBody = response.errorBody()?.string().orEmpty(),
            fallback = fallback
        )

    private companion object {
        const val CONFIGURATION_ERROR =
            "Supabase belum dikonfigurasi. Isi supabase.url dan supabase.publishableKey pada local.properties."
    }

}
