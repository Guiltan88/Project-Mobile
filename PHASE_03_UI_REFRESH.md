# PilahKita Phase 03 — UI Refresh

## Arah visual

- Flat, minimal, dan lebih tenang.
- Latar warm-white dengan aksen hijau lembut.
- Mengurangi penggunaan MaterialCardView yang berulang.
- Menggunakan pemisah tipis pada daftar agar konten tetap terstruktur.
- Mengutamakan tipografi Inter untuk teks dan Poppins untuk judul/angka.
- Memakai ikon sederhana dan ukuran konsisten.
- Logo original PilahKita tetap dipakai pada toolbar.
- SplashScreen, Login, Register, dan Forgot Password tidak diubah.

## Perubahan layar

- Beranda: greeting lebih ringkas, EcoPoints dalam panel hijau muda, statistik tanpa kartu, quick actions berbasis ikon, kategori, CTA mitra, dan aktivitas terbaru.
- Pilah: pencarian filled, chip kategori dengan status terpilih yang jelas, dan daftar panduan tanpa kartu bertumpuk.
- Setor: peta tetap berada dalam satu bingkai, tombol aksi lebih ringkas, dan daftar mitra tanpa kartu bertumpuk.
- Aktivitas: tab dengan indikator sederhana dan daftar permintaan bergaya flat; warna status dibedakan.
- Profil: ringkasan profil sederhana, informasi akun berbasis baris, dan aksi preferensi/logout tanpa panel bertumpuk.
- Navigasi: toolbar dan bottom navigation diperhalus.

## Catatan build

Validasi XML dan referensi resource dilakukan. Build Gradle belum dapat dijalankan pada lingkungan penyusunan karena distribusi Gradle 9.6.0 tidak tersedia secara lokal dan akses jaringan ke services.gradle.org tidak tersedia. Jalankan Gradle Sync dan `:app:assembleDebug` di Android Studio untuk validasi akhir.
