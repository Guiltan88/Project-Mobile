# PilahKita — Phase 02: Authentication & Onboarding

## Yang sudah ditambahkan

- SplashScreenActivity sebagai launcher.
- TutorialActivity dengan tiga Fragment terpisah dan ViewPager2.
- LoginActivity, RegisterActivity, dan ForgotPasswordActivity.
- Supabase Auth melalui endpoint REST email/password.
- Refresh token saat sesi kedaluwarsa.
- `isLogin` dan `hasSeenTutorial` pada SharedPreferences.
- Access token dan refresh token dienkripsi menggunakan AES/GCM dengan kunci Android Keystore.
- MainActivity sementara untuk menguji login dan logout. Halaman ini akan diganti dengan dashboard + Bottom Navigation pada Phase 03.
- ViewBinding, Material UI, dan edge-to-edge system bar handling.

## Konfigurasi Supabase

1. Buat atau buka project di Supabase.
2. Buka Project Settings → API Keys (atau bagian Data API / API Keys pada dashboard versi yang digunakan).
3. Salin Project URL dan Publishable key. Legacy `anon` key juga dapat dipakai sebagai client key.
4. Buka file `local.properties` pada root project Android Studio.
5. Pertahankan baris `sdk.dir` yang sudah ada. Tambahkan:

```properties
supabase.url=https://YOUR_PROJECT_REF.supabase.co
supabase.publishableKey=sb_publishable_YOUR_PUBLIC_KEY
```

6. Sync Gradle, lalu jalankan aplikasi.

`local.properties.example` disediakan sebagai contoh. Jangan commit `local.properties` ke Git. Jangan pernah memasukkan Supabase `service_role` atau secret key ke aplikasi Android.

## Pengaturan Supabase Auth

- Pastikan Email provider aktif.
- Hosted Supabase biasanya meminta verifikasi email secara default. Setelah daftar, pengguna akan mendapat pesan untuk memeriksa email.
- Jika email confirmation aktif, pengguna belum memperoleh sesi sampai email diverifikasi. Ini normal.
- Atur Site URL dan email template di Authentication → URL Configuration / Email Templates jika ingin mengatur tautan konfirmasi.
- Password reset menggunakan endpoint `/auth/v1/recover`. Untuk deep link kembali ke aplikasi dan layar penggantian password, perlu konfigurasi redirect URL dan Android App Links/Deep Links pada tahap lanjutan.

## Alur aplikasi

- Instalasi pertama: Splash → Tutorial (3 halaman) → Login.
- Pengguna mendaftar: Register → Supabase Auth → pesan verifikasi email (jika diwajibkan) → Login.
- Login berhasil: Login → MainActivity sementara.
- Buka ulang aplikasi: Splash memeriksa token; jika hampir kedaluwarsa, refresh token dilakukan sebelum masuk.
- Logout: konfirmasi → revoke sesi di Supabase (best effort) → hapus token lokal → Login.

## Jika Supabase belum dikonfigurasi

Aplikasi tetap dapat dibuild dan layar UI dapat dibuka, tetapi login/register akan menampilkan pesan bahwa Supabase belum dikonfigurasi. Ini disengaja; aplikasi tidak menyediakan autentikasi palsu atau akun hard-coded.

## Dependensi baru

- OkHttp 4.12.0 untuk Supabase Auth REST.
- ViewPager2 1.1.0 untuk onboarding.
- Lifecycle ViewModel / LiveData 2.9.4.

Versi Android Gradle Plugin, Gradle Wrapper, compileSdk, minSdk, dan targetSdk dari project sumber dipertahankan.
