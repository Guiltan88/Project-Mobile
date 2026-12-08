# Phase 07 — Change Log

1. Upgraded MapLibre Android from 11.8.0 to 13.6.1 (Vulkan renderer in `android-sdk`).
2. Replaced the demo basemap with OpenFreeMap Liberty using OpenStreetMap data; no Google Maps key is needed.
3. Added partner search and dynamic material filter chips.
4. Added clickable map markers, partner detail sheet, map zoom controls, and external map directions.
5. Added optional foreground location permission, device-location marker, and pickup reverse-geocoding helper.
6. Pickup requests can now store coordinates when the user explicitly chooses their current location; drop-off requests store the selected partner coordinates.
7. Added optional Photo Picker attachment and compressed JPEG upload to private Supabase Storage.
8. Added `request_items.photo_path`, per-user Storage RLS policies, and the `request-photos` private bucket migration.
9. Added Room migration 2→3 to cache the photo path.
10. Added a latest-status tracking timeline in Activity; it does not invent timestamps for missing backend events.
11. Updated Phase 07 setup, SQL migration, README, and reopen instructions.
