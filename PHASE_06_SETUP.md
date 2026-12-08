# PilahKita — Phase 06: Supabase Integration

## Tujuan

Phase 06 menyelesaikan integrasi Supabase sebagai sumber data server untuk
akun dan transaksi pengguna. Room dari Phase 05 tetap dipakai sebagai cache
lokal agar data yang pernah berhasil dimuat tetap dapat dibaca ketika offline.

## Komponen yang diintegrasikan

- Supabase Auth: daftar, masuk, refresh token, reset password, dan logout.
- Supabase REST API melalui Retrofit.
- Access token pengguna pada setiap request terlindungi.
- Automatic refresh access token ketika REST API mengembalikan HTTP 401.
- Row Level Security (RLS) berdasarkan `auth.uid()`.
- CRUD profil dan permintaan pengumpulan.
- Read-only katalog sampah, mitra, EcoPoints, dan berat terverifikasi.
- Sinkronisasi data server ke Room cache.

## Tabel dan hak akses

| Tabel Supabase | Operasi dari aplikasi | Catatan |
|---|---|---|
| `profiles` | Read, Update | Baris dibuat otomatis oleh trigger Auth; pengguna hanya mengubah profilnya sendiri |
| `waste_catalog` | Read | Katalog dikelola admin/backend |
| `collection_points` | Read | Direktori mitra dikelola admin/backend |
| `collection_requests` | Create, Read, Update, Cancel | Update hanya ketika status `pending`; cancel adalah soft delete |
| `request_items` | Create, Read | Berat terverifikasi dan poin tidak dapat ditulis pengguna |
| `eco_points_transactions` | Read | Ledger hanya ditulis backend tepercaya |
| `favorites` | Local Room | Panduan tersimpan tetap lokal sesuai keputusan Phase 05 |
| `educational_contents` | Read | Konten terbit yang dikelola admin/backend |
| `notifications` | Read, Mark as read | Notifikasi hanya dapat dibaca/ditandai oleh pemiliknya |

### Dua tabel inti dengan atribut non-ID

- `profiles`: `full_name`, `phone`, `avatar_url`, `address`, `created_at`, `updated_at`.
- `collection_requests`: `user_id`, `collection_point_id`, `service_type`, `scheduled_at`, `address`, `latitude`, `longitude`, `notes`, `status`, `created_at`, `updated_at`.

## Konfigurasi Android

1. Buka folder project `PilahKita` di Android Studio.
2. Buka file `local.properties` pada root project.
3. Pertahankan baris `sdk.dir` milik Android Studio.
4. Salin dua properti dari `local.properties.example` ke `local.properties`.
5. Jalankan Gradle Sync.

Gunakan Project URL (tanpa `/rest/v1/`) dan Publishable key. Jangan gunakan
secret key atau `service_role` key di aplikasi Android. File `local.properties`
tidak boleh di-commit ke Git.

## Konfigurasi Supabase

Jika skema dasar belum pernah dibuat:

1. Supabase Dashboard → SQL Editor.
2. Jalankan `PilahKita_Supabase_Setup.sql` satu kali.
3. Jika membutuhkan data contoh untuk akun uji, jalankan
   `PilahKita_Phase03_DummyData_AllTables.sql` satu kali setelah akun dibuat.
   Script dummy membuat contoh permintaan dan transaksi; jangan jalankan berulang
   pada database yang sudah berisi data transaksi nyata.
4. Jalankan `PHASE_06_SUPABASE_INTEGRATION.sql`.
5. Baca hasil query verifikasi di bagian akhir SQL.

Jika skema dasar dan RLS sebelumnya sudah dibuat, cukup jalankan
`PHASE_06_SUPABASE_INTEGRATION.sql`. Script Phase 06 tidak menghapus data.

Pastikan `public` termasuk schema yang diekspos oleh Supabase Data API.

## Alur data aplikasi

1. Repository membaca Room cache terlebih dahulu.
2. Jika ada cache, layar dapat langsung menampilkan data tersimpan.
3. Repository mengambil data terbaru dari Supabase.
4. Jika berhasil, Room cache diperbarui.
5. Jika jaringan gagal, data cache dipertahankan.
6. Jika belum ada cache, layar menampilkan empty state atau katalog panduan offline.
7. Data profil, permintaan, poin, dan berat selalu di-scope berdasarkan user ID dari sesi Supabase.

## Aturan CRUD dan keamanan

- Profil: pengguna hanya dapat membaca dan memperbarui baris dengan `profiles.id = auth.uid()`.
- Permintaan: aplikasi mengirim `user_id` dari sesi yang sedang aktif. Server tetap memverifikasi kepemilikan dengan RLS.
- Edit permintaan: hanya dapat dilakukan ketika status masih `pending`.
- Hapus permintaan: menggunakan status `cancelled`; tidak ada DELETE permanen agar riwayat tetap tersedia.
- Item permintaan: pengguna hanya dapat membuat/membaca item untuk permintaan miliknya.
- Katalog, mitra, EcoPoints, berat terverifikasi, dan status akhir tidak dapat dimanipulasi oleh aplikasi client.
- `updated_at` diisi trigger database, bukan dari perangkat; grant UPDATE kolom timestamp milik client dicabut.
- Saved waste guides tetap disimpan di Room dan tidak memerlukan koneksi.
- Phase 06 belum menambahkan antrean tulis offline/background sync. Operasi create/update/cancel tetap memerlukan koneksi.

## Penanganan error

Aplikasi menerjemahkan error Supabase umum:
- HTTP 401: sesi login tidak valid/kedaluwarsa.
- HTTP 403 / PostgreSQL `42501`: akses ditolak oleh RLS.
- PostgreSQL `23505`: data duplikat.
- PostgreSQL `23503`: relasi data tidak ditemukan.
- PostgREST `PGRST205` / `PGRST204`: tabel atau kolom tidak ditemukan.
- HTTP 429: terlalu banyak permintaan.
- HTTP 5xx: gangguan server.

Access token akan dicoba diperbarui otomatis satu kali setelah REST API mengembalikan
401. Jika refresh token ditolak, sesi lokal dibersihkan agar pengguna dapat login lagi.

## Checklist pengujian

1. Gradle Sync dan build `:app:assembleDebug`.
2. Login menggunakan akun Supabase yang sudah terverifikasi.
3. Tutup dan buka kembali aplikasi; sesi yang masih valid harus dipulihkan.
4. Pastikan katalog berasal dari `public.waste_catalog` dan tetap dapat dibaca dari Room saat offline.
5. Pastikan daftar mitra berasal dari `public.collection_points`; jika tabel kosong, tampilkan empty state, bukan mitra palsu.
6. Pastikan profil berasal dari `public.profiles`; ubah nama/telepon/alamat dan periksa hasilnya di Supabase Table Editor.
7. Buat permintaan pickup; pastikan `collection_requests.user_id` sama dengan ID akun aktif.
8. Buat permintaan drop-off; pastikan `collection_point_id` mengacu pada ID mitra yang benar.
9. Pastikan rincian sampah tersimpan di `request_items` dengan `request_id` yang benar.
10. Edit permintaan berstatus pending; periksa `updated_at` diperbarui oleh trigger.
11. Batalkan permintaan; status berubah menjadi `cancelled`, baris tidak dihapus.
12. Coba membaca data akun lain menggunakan sesi pengguna aktif; RLS harus membatasi hasil.
13. Pastikan EcoPoints dan berat terverifikasi hanya berasal dari ledger/item yang diizinkan server.
14. Nonaktifkan internet setelah data berhasil dimuat; Room cache tetap tampil.
15. Login dengan akun kedua; profil, permintaan, poin, dan metrik harus terpisah berdasarkan user ID.

## File utama Phase 06

- `data/remote/api/SupabaseSessionAuthenticator.kt`
- `data/remote/api/SupabaseErrorParser.kt`
- `data/remote/api/RetrofitClient.kt`
- `data/remote/api/PilahKitaApi.kt`
- `data/repository/PilahKitaRepository.kt`
- `PHASE_06_SUPABASE_INTEGRATION.sql`
- `local.properties.example`
