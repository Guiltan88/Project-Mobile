# Membuka ulang project PilahKita

1. Tutup project di Android Studio.
2. Rename folder project lama menjadi `PilahKita_backup` atau pindahkan ke lokasi lain.
3. Ekstrak ZIP ini ke folder baru bernama `PilahKita`.
4. Di Android Studio pilih **Open**, lalu pilih folder `PilahKita` yang langsung berisi `settings.gradle.kts`.
5. Tunggu Gradle Sync selesai. Android Studio akan membuat ulang metadata `.idea` untuk modul `:app`.
6. Jalankan `\\gradlew.bat :app:assembleDebug` dari Terminal PowerShell pada root project.

Folder `.idea` lama sengaja tidak disertakan karena berisi metadata lokal Android Studio dan konfigurasi modul/run dari project sebelumnya. Android Studio akan membuat metadata baru berdasarkan konfigurasi project ini.

Identitas project yang digunakan adalah `PilahKita`. Package/namespace `com.example.pilahkita` tetap lowercase karena merupakan identifier Android, bukan nama tampilan aplikasi.


## Phase 07 setup

After opening the project and completing Gradle Sync, run `PHASE_07_COLLECTION_MAP.sql` in Supabase SQL Editor. Follow `PHASE_07_SETUP.md` for the map, location permission, private photo bucket, and end-to-end checks.
