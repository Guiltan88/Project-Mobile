# PilahKita — Phase 03: Main Application & Dashboard

## Included in this phase

- MainActivity with five bottom-navigation destinations: Beranda, Pilah, Setor, Aktivitas, Profil.
- Beranda dashboard with profile greeting, EcoPoints, verified weight, active requests, shortcuts, categories, and latest activity.
- Pilah guide catalog backed by `public.waste_catalog`, with local demo fallback and Room-powered saved guides.
- Setor screen with MapLibre map, OpenStreetMap-compatible demo style, collection point list, pickup request, and drop-off request.
- Aktivitas screen with Berjalan and Riwayat tabs backed by `public.collection_requests`.
- Profil screen backed by `public.profiles`, including basic profile editing and logout.
- MVVM screen state through a shared MainViewModel and repository layer.
- Supabase REST API access through Retrofit. The existing Supabase Auth implementation and session storage remain intact.
- Room local database for saved waste guides.

## Keep the existing Supabase configuration

Do not overwrite the developer's existing `local.properties`. Keep the existing Android SDK line and the two Supabase properties:

```properties
supabase.url=https://YOUR_PROJECT_REF.supabase.co
supabase.publishableKey=sb_publishable_YOUR_PUBLIC_KEY
```

The publishable key is intended for client apps. Never put a Supabase secret key or `service_role` key in Android.

## Database requirements

Run `PilahKita_Supabase_Setup.sql` in Supabase SQL Editor if the nine tables and RLS policies have not already been created. The app reads these tables:

- `profiles`
- `waste_catalog`
- `collection_points`
- `collection_requests`
- `request_items`
- `eco_points_transactions`

The app also keeps saved waste guides locally in Room (`saved_waste_guides`).

Optionally run `PHASE_03_SEED_WASTE_CATALOG.sql` to add six starter waste guides. Do not seed fake collection partners: populate `collection_points` only with verified partner information and valid coordinates.

## Map

The initial Setor implementation used MapLibre Android and a public demo style. Phase 07 replaces that style with OpenFreeMap Liberty and adds optional device-location permission, partner search/filter, and map interactions. Collection point markers appear only when rows in `public.collection_points` have valid latitude and longitude.

## Request behavior

- Pickup: creates a `collection_requests` row with `service_type = 'pickup'` and the address entered by the user.
- Drop-off: requires a selected collection point and creates a row with `service_type = 'dropoff'`.
- Request status and verified weights/points remain controlled by the trusted partner/admin backend. The Android app does not write verified weights or EcoPoints transactions.

## Build and test checklist

1. Open the `PilahKita` folder in Android Studio.
2. Preserve or restore `local.properties` with the existing SDK path and Supabase URL/publishable key.
3. Sync Gradle.
4. Build and run on Android 8.1 (API 27) or newer.
5. Confirm the user is logged in before MainActivity opens.
6. Confirm all five bottom-navigation tabs open.
7. Confirm waste guides load from Supabase or the local fallback.
8. Save a guide, close/reopen the app, and confirm it remains saved.
9. Add verified partner rows to `collection_points` and confirm the map/list display them.
10. Test pickup/drop-off only after the required tables and RLS policies are installed.

## Important notes

- An empty `collection_points` table is expected to show an empty state; no fictitious partner locations are inserted.
- EcoPoints and verified waste weight show zero until trusted backend transactions and verified request items exist.
- If Supabase tables/RLS have not been installed, remote sections show their empty/fallback states rather than fabricating server data.


## UI refresh (minimal)

The Phase 03 screens use a calmer, flatter visual system: fewer boxed cards, softer green accents, clearer typography, and simple icon-led quick actions. The original PilahKita logo and the existing SplashScreen/Auth flow are preserved.


## Phase 03 V6 — CRUD permintaan

- Form permintaan mencatat jenis layanan, mitra (untuk drop-off), alamat, jadwal, jenis sampah, jumlah, satuan, estimasi berat, dan catatan.
- Permintaan disimpan ke `collection_requests`; rincian material disimpan ke `request_items`.
- Permintaan berstatus `pending` dapat diubah atau dibatalkan dari tab Aktivitas.
- Pembatalan menggunakan status `cancelled` (soft delete), bukan penghapusan permanen.
- Jalankan `PilahKita_V6_CRUD_Policies.sql` di Supabase SQL Editor untuk memberi izin update yang dibatasi pada permintaan milik pengguna dan masih pending.
- Bottom navigation dibuat melalui menu Kotlin saat runtime agar lima item dan label selalu terisi.
