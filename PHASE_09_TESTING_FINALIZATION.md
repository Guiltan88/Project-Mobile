# PilahKita — Phase 09: Testing & Finalization

## Tujuan
Phase 09 memvalidasi integrasi Phase 01–08, memperbaiki risiko yang dapat dibuktikan dari source code, menyiapkan pengujian perangkat, dan menyediakan prosedur finalisasi APK. Phase ini tidak menambahkan fitur bisnis baru.

## Perubahan implementasi

### 1. Ketahanan sesi saat refresh token gagal

Sebelumnya, `AuthRepository.restoreSession()` menghapus sesi lokal untuk semua respons refresh yang gagal. Ini berisiko menghapus refresh token ketika perangkat sedang offline, terkena rate limit, atau Supabase sedang mengalami gangguan 5xx.

Perubahan:
- HTTP 400, 401, dan 403 dianggap sebagai penolakan kredensial refresh dan menghapus sesi lokal.
- Kegagalan jaringan (status 0), timeout, rate limit (429), dan gangguan server (5xx) tidak menghapus sesi terenkripsi.
- Aplikasi tetap mengembalikan status pemulihan `false` ketika refresh tidak berhasil; pengguna diarahkan ke Login dan dapat mencoba kembali saat koneksi pulih.
- Keputusan dipisahkan ke `SessionRefreshPolicy` agar dapat diuji secara deterministik.

### 2. Automated tests

Local unit test:
- `SessionRefreshPolicyTest`: validasi status yang menghapus sesi dan status sementara yang mempertahankan sesi.

Instrumented Android tests:
- `SessionManagerInstrumentedTest`: round-trip AES-GCM/Android Keystore, logout/clear session, dan masa berlaku access token.
- `SupabaseErrorParserInstrumentedTest`: pemetaan error Auth, RLS, duplicate, foreign key, schema, conflict, rate limit, server, dan jaringan.
- `ApplicationSecurityInstrumentedTest`: backup nonaktif, cleartext traffic nonaktif, dan hanya SplashScreenActivity yang exported.

## Perintah pengujian

Jalankan dari root project pada terminal Android Studio (Windows):

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat connectedDebugAndroidTest
.\gradlew.bat assembleDebug
```

`connectedDebugAndroidTest` memerlukan emulator atau perangkat Android yang tersambung dan USB debugging aktif.

## Manual QA matrix

### A. Instalasi dan autentikasi
- [ ] Instalasi bersih, splash dan onboarding tampil sesuai urutan.
- [ ] Tutorial selesai dan tidak muncul kembali pada pembukaan berikutnya.
- [ ] Registrasi valid; periksa alur konfirmasi email sesuai pengaturan Supabase.
- [ ] Registrasi email yang sudah terdaftar menampilkan pesan yang dapat dipahami.
- [ ] Login valid membuka Beranda.
- [ ] Login dengan password salah menampilkan pesan aman dan tidak membocorkan payload mentah.
- [ ] Pemulihan password menampilkan konfirmasi generik.
- [ ] Restart aplikasi dengan sesi valid memulihkan sesi.
- [ ] Refresh token ditolak (400/401/403): sesi dibersihkan dan aplikasi kembali ke Login.
- [ ] Refresh gagal karena jaringan/429/5xx: sesi terenkripsi tidak dihapus.
- [ ] Logout menghapus sesi lokal walaupun jaringan sedang terputus.

### B. Navigasi dan dashboard
- [ ] Semua tab Beranda, Pilah, Setor, Aktivitas, Profil dapat dibuka berulang kali.
- [ ] Bottom navigation tetap terlihat ketika keyboard dibuka/tutup dan setelah berpindah tab.
- [ ] Tombol akses cepat membuka tab yang benar.
- [ ] Kartu EcoPoints membuka Rewards & Reporting dan tombol Back kembali ke Beranda.
- [ ] Rotasi/perubahan ukuran layar tidak menyebabkan crash atau fragment kosong.

### C. Katalog Pilah dan Room
- [ ] Katalog online tampil dan pencarian/filter kategori bekerja.
- [ ] Detail panduan menampilkan instruksi lengkap dan tidak tertutup footer.
- [ ] Simpan/batal simpan panduan bertahan setelah aplikasi ditutup dan dibuka kembali.
- [ ] Katalog cache tetap tersedia ketika offline.
- [ ] Katalog fallback diberi status yang jelas dan tidak disamarkan sebagai data mitra.
- [ ] Upgrade database lokal dari versi 3 ke 4 mempertahankan data cache dan favorit.

### D. Setor, peta, lokasi, dan foto
- [ ] Peta MapLibre memuat style OpenFreeMap pada perangkat fisik.
- [ ] Uji emulator API 30 dengan Graphics Hardware; bila renderer tidak didukung, catat hasil terpisah dari crash aplikasi.
- [ ] Marker mitra, filter material, pencarian, detail mitra, zoom, dan intent petunjuk arah bekerja.
- [ ] Izin lokasi diberikan: lokasi perangkat dapat dipakai.
- [ ] Izin lokasi ditolak: aplikasi tetap dapat digunakan tanpa force close.
- [ ] GPS/lokasi dinonaktifkan: tampilkan kondisi gagal secara wajar.
- [ ] Buat permintaan jemput dan setor ke mitra dengan data valid.
- [ ] Uji jumlah, satuan, berat estimasi, catatan, dan input desimal koma maupun titik.
- [ ] Permintaan dan item tersimpan pada tabel yang sesuai.
- [ ] Foto dapat dipilih melalui Photo Picker, dikompresi, dan diunggah ke bucket privat.
- [ ] Foto invalid, ukuran di atas batas, atau jaringan terputus menghasilkan pesan yang jelas.
- [ ] Tidak ada mitra fiktif yang ditampilkan sebagai mitra Supabase.

### E. Aktivitas dan profil
- [ ] Daftar Berjalan dan Riwayat hanya menampilkan data akun aktif.
- [ ] Detail tracking menampilkan status server tanpa membuat timestamp yang tidak tersedia.
- [ ] Permintaan `pending` dapat diubah.
- [ ] Permintaan `pending` dapat dibatalkan dengan status `cancelled` (soft delete).
- [ ] Permintaan non-pending tidak dapat diubah/dibatalkan melalui UI.
- [ ] Profil dapat dibaca dan diperbarui; data tetap benar setelah login ulang.
- [ ] Logout kembali ke Login dan tombol Back tidak membuka halaman akun sebelumnya.

### F. EcoPoints, Rewards, dan Reporting
- [ ] Saldo sama dengan jumlah `points_delta` untuk pengguna yang sedang login.
- [ ] Riwayat transaksi menampilkan earned, redeemed, dan adjustment dengan tanda yang benar.
- [ ] Katalog hanya menampilkan reward aktif dan tersedia dari database.
- [ ] Reward tanpa stok (stock NULL) dapat diperlakukan sebagai stok tidak terbatas.
- [ ] Reward dengan stok 0 tidak dapat ditukar.
- [ ] Poin tidak cukup: penukaran ditolak dan saldo tidak berubah.
- [ ] Poin cukup: `redeem_reward()` membuat redemption, mengurangi stok, mencatat ledger, dan notifikasi dalam satu transaksi.
- [ ] Ketuk tombol penukaran berulang/bersamaan tidak menyebabkan double-spend.
- [ ] Penolakan/pembatalan oleh operator mengembalikan poin dan stok tepat satu kali.
- [ ] Laporan berat hanya menghitung `verified_weight_kg` dari permintaan completed, bukan berat estimasi.
- [ ] Grafik enam bulan dan agregasi kategori sesuai transaksi yang diverifikasi.
- [ ] Konten edukasi hanya memuat konten published.
- [ ] Notifikasi unread dapat dibuka dan ditandai read.

### G. Kondisi jaringan dan data
- [ ] Jalankan skenario online, offline, lalu online kembali.
- [ ] Operasi baca menggunakan cache yang tersedia dan menampilkan status/error yang jujur.
- [ ] Operasi tulis saat offline gagal dengan pesan yang jelas; tidak mengklaim data tersimpan.
- [ ] Tidak ada data dummy transaksi, poin, reward, profil, atau mitra yang dipakai sebagai data produksi.
- [ ] Data pengguna A tidak muncul ketika pengguna B login pada perangkat yang sama.

## Release gate

APK final baru dinyatakan siap setelah:
1. `testDebugUnitTest` lulus.
2. `connectedDebugAndroidTest` lulus pada setidaknya satu perangkat/emulator API 27+.
3. `assembleRelease` berhasil pada Android Studio/JDK/SDK yang sesuai.
4. Manual QA matrix kritis (autentikasi, CRUD, lokasi, penukaran reward, isolasi akun) lulus.
5. SQL Phase 06, Phase 07, dan Phase 08 telah diterapkan pada project Supabase target.
6. Tidak ada Supabase service-role/secret key di APK, source code, atau `local.properties` yang ikut dibagikan.

## Batas validasi pada paket ini

Paket ini menambahkan tes dan dokumentasi, tetapi build Gradle penuh dan pengujian perangkat belum dapat dieksekusi di lingkungan pembuat arsip karena Android SDK tidak tersedia dan Gradle daemon project membutuhkan JDK 25. Jangan menganggap APK sudah lolos uji sebelum menjalankan perintah dan checklist di atas pada Android Studio.
