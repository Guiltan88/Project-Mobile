package com.example.pilahkita.data.remote.api

import org.json.JSONObject

/**
 * Converts common Supabase Auth, PostgREST and PostgreSQL errors into
 * short messages suitable for the Indonesian app UI.
 *
 * Raw server payloads are deliberately not shown directly to end users.
 */
object SupabaseErrorParser {

    fun friendlyMessage(
        statusCode: Int,
        rawBody: String,
        fallback: String
    ): String {
        if (statusCode == 0) {
            return fallback.ifBlank { "Tidak dapat terhubung ke Supabase. Periksa koneksi internet." }
        }

        val json = runCatching { JSONObject(rawBody) }.getOrNull()
        val code = json?.optString("code").orEmpty()
        val message = sequenceOf(
            json?.optString("message").orEmpty(),
            json?.optString("msg").orEmpty(),
            json?.optString("error_description").orEmpty(),
            json?.optString("error").orEmpty()
        ).firstOrNull { it.isNotBlank() }.orEmpty()

        return when {
            statusCode == 401 || code == "PGRST301" ||
                message.contains("jwt expired", ignoreCase = true) ->
                "Sesi login tidak valid atau sudah berakhir. Silakan masuk kembali."

            statusCode == 403 || code == "42501" ||
                message.contains("permission denied", ignoreCase = true) ->
                "Akses ditolak oleh kebijakan keamanan Supabase (RLS). Periksa SQL Phase 06 dan sesi login."

            code == "23505" ->
                "Data tersebut sudah tersimpan sebelumnya."

            code == "23503" ->
                "Data referensi tidak ditemukan. Periksa mitra atau jenis sampah yang dipilih."

            statusCode == 404 || code == "PGRST205" || code == "PGRST204" ->
                "Tabel atau kolom Supabase belum tersedia. Periksa skema database dan API schema public."

            statusCode == 409 ->
                "Data mengalami konflik. Muat ulang halaman lalu coba kembali."

            statusCode == 429 ->
                "Terlalu banyak permintaan. Tunggu sebentar lalu coba kembali."

            statusCode >= 500 ->
                "Server Supabase sedang bermasalah. Coba kembali beberapa saat lagi."

            message.isNotBlank() -> message
            else -> fallback
        }
    }
}
