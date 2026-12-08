# PilahKita — Release Checklist

## Sebelum membuat APK
- [ ] Pastikan `local.properties` berisi `sdk.dir`, `supabase.url`, dan `supabase.publishableKey` yang benar.
- [ ] Pastikan hanya Supabase Publishable/anon key yang dipakai di Android; jangan pernah memakai service-role/secret key.
- [ ] Pastikan SQL Phase 06, Phase 07, dan Phase 08 telah dijalankan pada project Supabase target.
- [ ] Jalankan `testDebugUnitTest`, `connectedDebugAndroidTest`, dan `assembleDebug`.
- [ ] Selesaikan manual QA kritis pada `PHASE_09_TESTING_FINALIZATION.md`.
- [ ] Periksa `versionCode` dan `versionName` sebelum distribusi.

## Membuat signed APK di Android Studio
1. Buka **Build → Generate Signed Bundle / APK**.
2. Pilih **APK**, lalu Next.
3. Pilih atau buat Android Keystore milik pemilik aplikasi.
4. Simpan file keystore, password, dan alias secara aman di luar folder source project.
5. Pilih build variant **release**.
6. Selesaikan proses signing dan tunggu proses Gradle.
7. Instal APK hasil signing pada perangkat uji bersih dan uji alur login sampai logout.
8. Simpan salinan keystore secara aman. Kehilangan keystore dapat menghambat pembaruan aplikasi dengan identitas paket yang sama.

## Catatan
- `local.properties` tidak boleh dimasukkan ke ZIP distribusi atau Git.
- Jangan mengirim keystore atau password signing ke percakapan/chat.
- APK debug bukan artefak rilis.
- Lokasi output signed APK ditampilkan Android Studio setelah proses selesai.
