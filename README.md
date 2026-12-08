# PilahKita Android

**Pilah. Setor. Jadi Manfaat.**

PilahKita is an Android waste-sorting and collection application built with Kotlin and XML Views.

## Current implementation

### Phase 01 — Project foundation
- Kotlin + XML Views
- ViewBinding
- PilahKita colors, typography, and launcher icon
- Android package: `com.example.pilahkita`

### Phase 02 — Authentication & onboarding
- Splash screen and first-run routing
- Three-page onboarding using ViewPager2 and Fragments
- Email/password registration and login through Supabase Auth REST endpoints
- Password recovery email request
- SharedPreferences flags: `isLogin` and `hasSeenTutorial`
- Access/refresh token encryption with AES-GCM using Android Keystore
- Refresh token handling when the access token is near expiry
- Session-aware MainActivity entry and logout confirmation

### Phase 03 — Main application & dashboard
- MainActivity shell with MaterialToolbar and five bottom-navigation tabs: Beranda, Pilah, Setor, Aktivitas, Profil
- Home dashboard with `bg_header_wave`, GridLayout shortcuts, EcoPoints, verified waste weight, active requests, categories, and recent activity
- Waste sorting catalog from Supabase, with local starter fallback and Room-powered saved guides
- Setor screen with MapLibre map, collection-point list, pickup request, and drop-off request
- Activity screen with Berjalan and Riwayat tabs
- Profile screen with Supabase profile read/update and logout
- MVVM + Repository data flow and Supabase REST integration through Retrofit + Gson
- Room local database for saved waste guides and offline data cache

## Requirements
- Android Studio with a compatible Android Gradle Plugin / Gradle installation
- Android SDK 37
- Minimum Android API 27
- JDK compatible with the Gradle daemon JVM configured in `gradle/gradle-daemon-jvm.properties`

## Supabase configuration

1. Create/open a Supabase project.
2. Copy the Project URL and a client-side Publishable key (or legacy `anon` key).
3. Open the root `local.properties` file created by Android Studio.
4. Keep the existing `sdk.dir` line and append:

```properties
supabase.url=https://YOUR_PROJECT_REF.supabase.co
supabase.publishableKey=sb_publishable_YOUR_PUBLIC_KEY
```

5. Sync Gradle and run the app.

The app reads these values into generated `BuildConfig` fields. The publishable/anon key is a client key; access must be protected with Row Level Security. **Never place a Supabase `service_role` or secret key in an Android application.**

`local.properties.example` is a template only. Do not commit the real `local.properties` file.

## Supabase Auth settings

- Enable the Email provider.
- Hosted Supabase projects require email confirmation by default unless changed in Auth settings.
- When confirmation is enabled, registration sends a confirmation email and the app returns the user to Login. The user must verify the email before password login succeeds.
- Password recovery currently requests the recovery email. App deep-link handling and the in-app change-password screen are planned for a later phase.

## Run flow

- First launch: Splash → 3-page Tutorial → Login.
- Register: Register → Supabase Auth → email confirmation (if required) → Login.
- Login success: Login → MainActivity (five-tab app).
- Later launch: Splash → valid saved session / refreshed session → MainActivity; otherwise Login.
- Logout: confirmation → local session cleared immediately → best-effort remote sign-out → Login.

## Notes

- If `public.waste_catalog` is empty or unavailable, Pilah shows a clearly identified built-in starter guide list.
- If `public.collection_points` is empty, Setor shows an empty state; no fictional partner locations are inserted.
- EcoPoints and verified waste weight remain zero until trusted backend transactions and verified request items exist.
- The app does not write verified weights or EcoPoints transactions from the Android client.
- Authentication cannot succeed until the Supabase URL and client key are configured.
- The app stores refresh/access tokens encrypted using Android Keystore-backed AES/GCM. Tutorial and `isLogin` flags remain in private SharedPreferences.

## Phase 02 visual refresh — minimal authentication UI

The Login, Register, and Forgot Password screens use a restrained, minimal layout:
- Soft off-white background with a subtle pale-green abstract accent.
- No large hero illustration, promotional paragraph, or card container on authentication pages.
- Form fields combine a simple leading icon with a short placeholder (Email, Kata sandi, Nama lengkap, and Nomor telepon).
- Rounded Material text fields, concise page titles, and a single green primary action.
- Existing ViewBinding IDs, Kotlin click handlers, Supabase authentication, session handling, and navigation are retained.
- Tutorial/Onboarding keeps its existing illustration treatment; the old temporary MainActivity success screen is replaced by the Phase 03 dashboard.
- The SplashScreen layout, activity, logo, and original splash palette are intentionally unchanged.

See [`IMAGE_ASSETS.md`](IMAGE_ASSETS.md) for the bundled PNG/WebP resource mapping. Illustrations are stored locally in the APK, so no illustration download script or network connection is required.


See [`PHASE_03_SETUP.md`](PHASE_03_SETUP.md) for Phase 03 behavior, database prerequisites, map configuration, and the test checklist. The optional `PHASE_03_SEED_WASTE_CATALOG.sql` file inserts starter waste guides only; it does not create fictitious collection partners.


## Phase 03 V6 — Bottom Navigation & CRUD

V6 memperbaiki menu bawah dengan lima tujuan navigasi yang dibangun saat runtime (Beranda, Pilah, Setor, Aktivitas, Profil). Form setor/penjemputan menyimpan data permintaan ke `collection_requests` dan rincian material ke `request_items`. Permintaan berstatus `pending` dapat diedit (alamat, jadwal, catatan) atau dibatalkan dari halaman Aktivitas. Pembatalan menggunakan soft delete (`status = cancelled`) agar jejak aktivitas tetap tersedia.

**Langkah Supabase:** jalankan `PilahKita_V6_CRUD_Policies.sql` pada SQL Editor jika database telah dibuat dari versi sebelumnya. Untuk instalasi baru, skema utama `PilahKita_Supabase_Setup.sql` di dalam ZIP juga sudah memuat grant dan policy update V6.


## Phase 03 – V6.3 Form Redesign

- Replaced the request form AlertDialog with a scrollable Material bottom sheet.
- Added a fixed action area so Cancel and Submit remain visible while form content scrolls.
- Grouped location, schedule, and waste details into clear sections.
- Updated fields to use soft filled surfaces and consistent spacing.
- Preserved request creation and request-item submission flow.


## Phase 03 – V6.3.1 Form Alignment

- Standardized lower form fields to use captions above inputs and placeholders inside inputs.
- Aligned quantity and unit controls in equal-height columns.
- Made Cancel and Send footer buttons equal width.
- Renamed the submit action to “Kirim”.


## Phase 03 – V6.3.2 Kotlin API Fix

- Replaced direct `hintEnabled` property access with the public `setHintEnabled(false)` method on `TextInputLayout`.
- Preserved the V6.3.1 form layout, equal-width footer actions, and request CRUD flow.


## Phase 03 – V6.3.3 Parent Crash Fix

- Fixed duplicate parent assignment in the quantity field row.
- Quantity input is now added only to its labelled quantity column.
- Preserved the V6.3.2 hint setter fix, form alignment, equal-width Cancel/Send buttons, and request CRUD flow.
- MapLibre EGL warnings are separate from this form crash and may require emulator graphics configuration troubleshooting.


## Phase 03 – V6.3.4 Input Field Visual Fix

- Replaced underline-style EditText backgrounds with consistent rounded, soft-green input surfaces.
- Removed platform EditText underlines and used a subtle outline around each field.
- Standardized field height, padding, placeholder alignment, and multiline notes area.
- Preserved labels above fields and the existing request CRUD flow.


## Phase 03 – V6.3.5 Indonesian Decimal Input

- Configured decimal numeric fields with an Indonesian-locale DigitsKeyListener so comma decimal input is accepted.
- Added an `id-ID` IME locale hint for compatible keyboards.
- Kept parsing compatible with both comma and dot decimal notation.
- Preserved the form layout and request CRUD flow.


## Phase 03 – V6.4 Activity Form Refresh

- Redesigned the edit-request form in Activity to match the newer Setor bottom-sheet style.
- Replaced the old alert dialog + plain EditText fields with a modern bottom sheet, section headers, rounded fields, and equal-width action buttons.
- Kept the updateRequest flow and pending-request restriction.


## Phase 03 – V6.4.2 Read-only Status Styling

- Changed the request status from an input-like information card to a distinct read-only status row.
- Added a status icon, clear status label/value hierarchy, and an INFO indicator.
- Kept editable notes in the rounded input field style.


## Phase 04 — Waste Catalog

- Expanded the catalog to 16 offline starter guides across plastic, paper, metal, glass, organic, used cooking oil, and electronic waste.
- Added category counts, horizontal category filters, and broader search across descriptions and sorting instructions.
- Added a dedicated guide detail bottom sheet with numbered sorting steps, recycling information, and a partner-acceptance note.
- Added a direct "Cari mitra" action from guide detail to the Setor tab.
- Improved saved-guide state handling through the existing Room database.
- Added explicit online/offline catalog source status and a retry action.
- Added `PHASE_04_SEED_WASTE_CATALOG.sql` and `PHASE_04_SETUP.md`.

See [`PHASE_04_SETUP.md`](PHASE_04_SETUP.md) for database setup and the Phase 04 test checklist.


## Phase 05 — Local Database (Room)

- Upgraded Room from version 1 to version 2 with a non-destructive `MIGRATION_1_2`.
- Added local cache entities and DAO operations for waste catalog, collection points, profiles, collection requests, request items, EcoPoints transactions, and request-weight metrics.
- Added a Room relation for collection requests and their request items.
- Repository now emits cached data before refreshing from Supabase, with database work performed on an IO executor.
- Saved-guide operations now flow through Repository and ViewModel rather than accessing Room directly from the Pilah screen.
- Kept Supabase as the authoritative source; Room is an offline read cache and local favorites store. Server writes still require connectivity; no background write queue is included in this phase.

See [`PHASE_05_SETUP.md`](PHASE_05_SETUP.md) for the local schema, migration, offline behavior, and test checklist.


## Phase 07 — Collection & Map

- MapLibre Android upgraded to 13.6.1 with the Vulkan renderer to address the EGL configuration issue previously seen on Android API 30 emulators.
- OpenStreetMap-based OpenFreeMap Liberty style; no Google Maps API key is required.
- Partner search and material filters, clickable partner markers, partner detail sheet, directions intent, zoom controls, and optional device location.
- Pickup requests can save the device coordinates after the user grants location permission; drop-off requests use the selected partner coordinates.
- Optional waste photo upload through Android Photo Picker to a private Supabase Storage bucket (`request-photos`).
- Request tracking sheet in Activity displays the latest server status and corresponding service stage without inventing status timestamps.
- Room database version 3 adds the cached `photoPath` field.

Run `PHASE_07_COLLECTION_MAP.sql` after Phase 06, then follow `PHASE_07_SETUP.md` for configuration and testing.


## Phase 08 — Rewards & Reporting

- EcoPoints balance and transaction history are read from the authenticated user's ledger.
- Added active reward catalogue, secure reward redemption through `redeem_reward(p_reward_id)`, and redemption history.
- Added personal reports for completed collections, verified weight, six-month contribution, and weight by category.
- Added published educational content and notification read state.
- Room database is version 4 with non-destructive migration `MIGRATION_3_4`.
- Reward inventory is intentionally not seeded with fictional active stock. Real inventory must be confirmed before activation.

Run `PHASE_08_REWARDS_REPORTING.sql` after Phase 06 and follow `PHASE_08_REWARDS_REPORTING_README.md`.

## Phase 09 — Testing & Finalization

- Added automated tests for session refresh failure policy, encrypted session persistence, Supabase error mapping, and manifest security settings.
- Fixed session restoration so transient network/rate-limit/server errors do not erase the encrypted refresh token.
- Added manual QA matrix for authentication, navigation, Room, CRUD, MapLibre/location, photo upload, profile, EcoPoints, reward redemption, reporting, and account isolation.
- Added release signing instructions and a static security review.

See `PHASE_09_TESTING_FINALIZATION.md`, `PHASE_09_SECURITY_AUDIT.md`, and `PHASE_09_RELEASE_CHECKLIST.md`.
