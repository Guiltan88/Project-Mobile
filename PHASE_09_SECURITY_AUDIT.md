# PilahKita — Phase 09 Security Review

## Pemeriksaan statis pada source yang menjadi basis Phase 09

| Area | Temuan source | Status |
|---|---|---|
| Transport | Manifest menetapkan `usesCleartextTraffic=false`; Supabase URL divalidasi memakai HTTPS | Lulus pemeriksaan statis |
| Backup aplikasi | Manifest menetapkan `allowBackup=false` | Lulus pemeriksaan statis |
| Activity exposure | Splash sebagai launcher `exported=true`; activity internal `exported=false` | Lulus pemeriksaan statis |
| Supabase credential | BuildConfig mengambil URL dan Publishable key dari `local.properties`; file tersebut masuk `.gitignore` | Lulus pemeriksaan statis; tetap audit Git sebelum rilis |
| Service-role key | Tidak ditemukan literal `service_role`/`sb_secret` di source aplikasi | Lulus pemeriksaan statis; audit konfigurasi build lokal tetap wajib |
| Session storage | Access/refresh token dienkripsi AES-GCM dengan Android Keystore | Perlu lulus instrumented test pada perangkat |
| Row Level Security | SQL Phase 06/08 menetapkan policy dan pembatasan operasi; redemption melalui RPC | Perlu verifikasi langsung pada project Supabase target |
| Local database | Room migration 1→2→3→4 tersedia dan tidak memakai destructive migration fallback | Perlu uji upgrade database nyata |
| Photo upload | Source memakai bucket privat dan menyimpan storage path, bukan public URL | Perlu uji policy Storage dan upload pada project target |

## Catatan keamanan penting

1. Publishable/anon key memang berada di sisi klien; keamanan data harus berasal dari RLS dan policy Storage yang benar.
2. `admin_collection_reports` hanya diberikan ke `service_role`; jangan pernah memasukkan service-role key ke Android.
3. `eco_points_transactions` tidak boleh dapat ditulis langsung oleh klien. Pemberian poin harus berasal dari proses tepercaya setelah verifikasi.
4. `redeem_reward()` adalah jalur penukaran yang diharapkan; jangan menambahkan insert ledger atau redemption langsung dari Android.
5. Sebelum distribusi, audit riwayat Git untuk memastikan `local.properties`, file signing, token, dan secret tidak pernah ikut ter-commit.

Pemeriksaan ini adalah review statis source, bukan penetration test atau bukti bahwa policy pada project Supabase aktif sudah benar.
