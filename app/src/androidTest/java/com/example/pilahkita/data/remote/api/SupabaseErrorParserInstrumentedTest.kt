package com.example.pilahkita.data.remote.api

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SupabaseErrorParserInstrumentedTest {
    @Test
    fun mapsExpiredSessionErrorsToSafeIndonesianMessage() {
        assertEquals(
            "Sesi login tidak valid atau sudah berakhir. Silakan masuk kembali.",
            SupabaseErrorParser.friendlyMessage(401, "{}", "fallback")
        )
        assertEquals(
            "Sesi login tidak valid atau sudah berakhir. Silakan masuk kembali.",
            SupabaseErrorParser.friendlyMessage(400, "{\"message\":\"JWT expired\"}", "fallback")
        )
    }

    @Test
    fun mapsRlsErrorsWithoutShowingRawDatabaseDetails() {
        assertEquals(
            "Akses ditolak oleh kebijakan keamanan Supabase (RLS). Periksa SQL Phase 06 dan sesi login.",
            SupabaseErrorParser.friendlyMessage(403, "{\"code\":\"42501\"}", "fallback")
        )
    }

    @Test
    fun mapsDuplicateAndMissingReferenceErrors() {
        assertEquals(
            "Data tersebut sudah tersimpan sebelumnya.",
            SupabaseErrorParser.friendlyMessage(409, "{\"code\":\"23505\"}", "fallback")
        )
        assertEquals(
            "Data referensi tidak ditemukan. Periksa mitra atau jenis sampah yang dipilih.",
            SupabaseErrorParser.friendlyMessage(400, "{\"code\":\"23503\"}", "fallback")
        )
    }

    @Test
    fun mapsMissingSchemaConflictRateLimitAndServerErrors() {
        assertEquals(
            "Tabel atau kolom Supabase belum tersedia. Periksa skema database dan API schema public.",
            SupabaseErrorParser.friendlyMessage(404, "{}", "fallback")
        )
        assertEquals(
            "Data mengalami konflik. Muat ulang halaman lalu coba kembali.",
            SupabaseErrorParser.friendlyMessage(409, "{}", "fallback")
        )
        assertEquals(
            "Terlalu banyak permintaan. Tunggu sebentar lalu coba kembali.",
            SupabaseErrorParser.friendlyMessage(429, "{}", "fallback")
        )
        assertEquals(
            "Server Supabase sedang bermasalah. Coba kembali beberapa saat lagi.",
            SupabaseErrorParser.friendlyMessage(503, "{}", "fallback")
        )
    }

    @Test
    fun networkFailureUsesFallbackAndNeverReturnsAnEmptyMessage() {
        assertEquals(
            "Tidak dapat terhubung ke Supabase. Periksa koneksi internet.",
            SupabaseErrorParser.friendlyMessage(0, "", "")
        )
        assertEquals(
            "Koneksi terputus",
            SupabaseErrorParser.friendlyMessage(0, "", "Koneksi terputus")
        )
    }
}
