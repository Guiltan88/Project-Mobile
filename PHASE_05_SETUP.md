# PilahKita — Phase 05: Local Database (Room)

## Scope

Phase 05 strengthens the local persistence layer while preserving the Phase 01–04 screens, SplashScreen, authentication, dashboard, collection forms, waste catalog, profile editor, and navigation.

Room is used as an on-device cache for data retrieved from Supabase. Supabase remains the authoritative server source. Saved waste guides remain local favorites.

## Local Room tables

| Room table | Purpose | Key relationship |
|---|---|---|
| `saved_waste_guides` | User's locally saved/favorite waste guides | Independent local favorites |
| `waste_catalog_cache` | Cached active waste catalog | Independent cache |
| `collection_points_cache` | Cached collection partner records and accepted materials | Independent cache |
| `profiles_cache` | Cached profile data | `id` is the Supabase user ID |
| `collection_requests_cache` | Cached collection requests scoped by user | Indexed by `userId` |
| `request_items_cache` | Cached material details submitted with a request | Foreign key `requestId` → `collection_requests_cache.id`, cascade delete |
| `eco_points_transactions_cache` | Cached EcoPoints transactions scoped by user | Indexed by `userId` |
| `request_item_metrics_cache` | Cached estimated/verified weight metrics scoped by user | Indexed by `userId` |

`CollectionRequestWithItems` is the Room relation model used to read one request together with its locally cached request items in a single transaction.

## Data flow

1. The repository reads available Room cache on an IO executor.
2. Cached data is emitted to the ViewModel first so the screen can render without waiting for a network response.
3. The repository requests the latest data from Supabase.
4. Successful responses replace or upsert the relevant Room cache.
5. If the network request fails, cached data remains available. The waste catalog shows a distinct cached/offline source label.
6. The UI does not access Room DAOs directly; saved-guide operations also go through Repository and ViewModel.

## Migration

- Previous Room database: version 1 (`saved_waste_guides`).
- Current Room database: version 2.
- `MIGRATION_1_2` creates the cache tables and indexes without deleting the existing saved-guide table or its rows.
- No destructive migration is configured.
- No Supabase SQL migration or new Supabase table is required for Phase 05.

## Important behavior and limitations

- Saved guides are always local and remain available after the app is closed/reopened.
- Waste catalog, collection points, profile, collection requests, EcoPoints transactions, and weight metrics are cached after successful Supabase responses.
- Request items are refreshed from Supabase for the user's cached requests and linked to their cached parent request. Newly created request items are cached after a successful server response.
- Cached reads are available offline. Creating, editing, or cancelling server-owned requests and updating the server profile still require a working connection; Phase 05 does not add a background offline-write queue.
- Local cache is scoped by the authenticated user ID for profile, request, EcoPoints, and request-weight data. Signing out does not delete the cache; the next account reads only rows matching its own user ID.
- Cache entries are not proof of a verified collection, verified weight, or EcoPoints award. Those values remain controlled by the trusted backend.
- Existing built-in demo fallbacks are retained for screens that already had them; demo rows are not written into the Room server cache.

## Test checklist

1. Open the project and run Gradle Sync.
2. Build with `:app:assembleDebug` and run on API 27 or newer.
3. Confirm the app upgrades a previous version-1 Room database to version 2 without losing saved waste guides.
4. Open Pilah while online. Confirm catalog rows appear and are cached.
5. Save and unsave a guide. Close and reopen the app; confirm the saved list remains correct.
6. Open Pilah with network disabled. Confirm cached catalog rows appear and the source label indicates saved/offline data.
7. Restore network and tap retry. Confirm Supabase catalog rows refresh the cache.
8. Open Setor online, load verified collection points, then disable network and reopen the tab. Confirm cached partner data is shown.
9. Open Aktivitas online, load the user's requests, then disable network and reopen the tab. Confirm cached requests are shown.
10. Create a request and its request item while online. Confirm both are cached and the request-item relation can be read with `getRequestWithItems`.
11. Load and edit the profile online, then reopen Profile with network disabled. Confirm the cached profile is shown.
12. Load EcoPoints and weight metrics online, then confirm cached values are available offline.
13. Sign out and sign in with another account. Confirm profile, requests, points, and metrics are queried using that account's user ID.

## Files added or updated

- `data/local/entity/*CacheEntity.java`
- `data/local/dao/PilahKitaCacheDao.java`
- `data/local/relation/CollectionRequestWithItems.java`
- `data/local/mapper/RoomCacheMappers.kt`
- `data/local/database/PilahKitaDatabase.java` (version 2 + migration)
- `data/repository/PilahKitaRepository.kt`
- `ui/main/MainViewModel.kt`
- `ui/pilah/PilahFragment.kt`

