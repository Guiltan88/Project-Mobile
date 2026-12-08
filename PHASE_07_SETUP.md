# PilahKita — Phase 07: Collection & Map

## Ringkasan

Phase 07 mengembangkan layar Setor menjadi direktori mitra berbasis peta. Pengguna dapat mencari dan memfilter mitra, memilih marker pada peta atau kartu daftar, melihat detail mitra, membuka petunjuk arah, dan membuat permintaan pickup/drop-off. Pengguna juga dapat mengirim foto sampah secara opsional dan melihat tahapan status permintaan dari halaman Aktivitas.

## Implementasi

- MapLibre Android `13.6.1` dengan backend Vulkan pada artefak `android-sdk`.
- Basemap OpenStreetMap melalui style OpenFreeMap Liberty: `https://tiles.openfreemap.org/styles/liberty`.
- Tidak membutuhkan Google Maps API key atau MapTiler API key.
- Search mitra berdasarkan nama, alamat, kota, telepon, dan material yang diterima.
- Filter chip material berdasarkan direktori `collection_points` yang aktif.
- Marker peta dapat dipilih dan membuka detail mitra.
- Kartu mitra membuka detail yang sama; detail menyediakan petunjuk arah, telepon (jika tersedia), dan aksi pilih mitra.
- Tombol zoom dan lokasi perangkat.
- Izin lokasi diminta hanya ketika pengguna menekan tombol lokasi atau menggunakan lokasi saat ini pada form pickup.
- Form pickup menyimpan koordinat perangkat hanya setelah pengguna memilih Gunakan lokasi saat ini; reverse geocoding mengisi alamat jika layanan Geocoder tersedia.
- Form drop-off menyimpan `collection_point_id`, alamat mitra, dan koordinat mitra.
- Foto sampah opsional dipilih menggunakan Android Photo Picker, dikompresi menjadi JPEG, lalu diunggah ke bucket Storage privat.
- `request_items.photo_path` menyimpan path objek Storage, bukan URL publik.
- Room database naik ke versi 3 dengan migrasi `MIGRATION_2_3` untuk menyimpan path foto secara lokal.
- Aktivitas memiliki panel perkembangan status: Menunggu → Dikonfirmasi → Terjadwal → Diproses → Selesai. Status batal/ditolak ditampilkan sebagai status akhir.

## Perbaikan MapLibre EGL pada emulator API 30

Project sebelumnya menggunakan MapLibre `11.8.0` (OpenGL ES). Log `eglChooseConfig() returned no configs` telah dilaporkan pada MapLibre 11.8.x di Android API 30. Phase 07 memperbarui dependency ke `13.6.1`; artefak `android-sdk` pada lini 13.x menggunakan Vulkan sebagai renderer default. Perangkat/emulator harus memiliki dukungan Vulkan yang sesuai. Jika AVD tidak mendukung Vulkan, uji pada emulator dengan Graphics = Hardware atau perangkat Android fisik.

## Konfigurasi Supabase

1. Pastikan Phase 06 telah diterapkan dan tabel `collection_points`, `collection_requests`, dan `request_items` tersedia.
2. Buka Supabase Dashboard → SQL Editor.
3. Jalankan `PHASE_07_COLLECTION_MAP.sql` satu kali.
4. Pastikan bucket `request-photos` dibuat sebagai **private**.
5. Pastikan RLS Storage mengizinkan pengguna terautentikasi mengunggah/membaca/menghapus hanya objek dalam folder UUID miliknya sendiri.
6. Android hanya menggunakan publishable key dan access token pengguna. Jangan menaruh `service_role` atau secret key di APK.

## Struktur foto

Path objek yang disimpan memiliki pola:

`<auth.uid>/<collection_request.id>/<uuid>.jpg`

Bucket: `request-photos` (private)

Batas file: 5 MB setelah kompresi.

MIME type: `image/jpeg`.

Foto tidak dibuat public. Akses foto harus menggunakan sesi pemilik atau signed URL dari backend tepercaya pada fitur berikutnya.

## Data dan keamanan

- Daftar mitra berasal dari `public.collection_points` dan hanya ditampilkan jika `is_active = true`.
- Lokasi mitra harus memiliki latitude/longitude valid agar marker muncul. Mitra tanpa koordinat tetap muncul di daftar.
- Pickup menggunakan `service_type = 'pickup'` dan alamat yang diisi pengguna.
- Drop-off menggunakan `service_type = 'dropoff'` dan `collection_point_id` dari mitra yang dipilih.
- RLS Phase 06 tetap menjadi kontrol utama untuk kepemilikan permintaan.
- Pengguna tidak dapat menulis status terverifikasi, berat terverifikasi, atau EcoPoints.
- Foto hanya menjadi bukti tambahan dan tidak mengubah proses verifikasi.
- Room menjadi cache; Supabase tetap menjadi sumber data online.
- Jika foto gagal diunggah, permintaan dan item tetap dapat disimpan tanpa foto, dengan pesan hasil yang jelas.

## Checklist pengujian

### Peta dan mitra
1. Build dan jalankan aplikasi.
2. Buka tab Setor; peta Pekanbaru harus tampil.
3. Pastikan marker muncul untuk mitra yang memiliki koordinat.
4. Ketuk marker; detail mitra terbuka.
5. Ketuk kartu mitra; detail yang sama terbuka dan kamera peta berpindah ke lokasi mitra.
6. Uji pencarian berdasarkan nama, alamat, dan kota.
7. Uji filter Semua, Plastik, Kertas, Logam, Kaca, dan material lain yang tersedia.
8. Uji tombol zoom in/out.
9. Uji tombol Petunjuk arah; aplikasi peta perangkat harus menerima koordinat mitra.

### Lokasi perangkat dan pickup
10. Tekan Lokasi saya; Android meminta izin lokasi.
11. Berikan izin; kamera berpindah ke posisi perangkat dan marker lokasi pengguna muncul.
12. Buat pickup; tekan Gunakan lokasi saat ini, pastikan alamat terisi jika Geocoder tersedia.
13. Kirim pickup; periksa `latitude`, `longitude`, `address`, dan `service_type` di `collection_requests`.

### Drop-off
14. Pilih mitra dari peta atau daftar.
15. Tekan Pilih mitra lalu kirim permintaan drop-off.
16. Pastikan `collection_point_id`, alamat, dan koordinat sesuai mitra terpilih.

### Foto
17. Pilih foto dari Photo Picker.
18. Pastikan preview muncul pada form.
19. Kirim permintaan dengan foto.
20. Periksa objek berada di folder UUID pengguna pada bucket privat `request-photos`.
21. Periksa `request_items.photo_path` menyimpan path objek.
22. Uji kirim tanpa foto; permintaan harus tetap berjalan.
23. Uji gagal upload; item tetap disimpan tanpa `photo_path` dan aplikasi memberi informasi yang jelas.

### Tracking
24. Buka tab Aktivitas.
25. Tekan Lihat perkembangan pada salah satu permintaan.
26. Pastikan status dan tahapan sesuai nilai status server.
27. Pastikan tampilan tidak mengarang timestamp untuk tahap yang tidak disediakan backend.

### Room dan keamanan
28. Pastikan Room v2 bermigrasi ke v3 tanpa kehilangan data lama.
29. Matikan internet setelah mitra berhasil dimuat; data cache tetap tersedia.
30. Login dengan akun kedua; permintaan dan foto akun pertama tidak boleh terbaca oleh akun kedua.
31. Uji akun lain mengakses path Storage pengguna lain; RLS harus menolak.

## File utama Phase 07

- `ui/setor/SetorFragment.kt`
- `ui/setor/CollectionPointAdapter.kt`
- `ui/activity/ActivityFragment.kt`
- `ui/activity/CollectionRequestAdapter.kt`
- `data/remote/api/SupabaseStorageApi.kt`
- `data/repository/PilahKitaRepository.kt`
- `data/local/database/PilahKitaDatabase.java`
- `PHASE_07_COLLECTION_MAP.sql`
