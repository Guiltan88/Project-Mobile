# PilahKita — Phase 04: Waste Catalog

## Scope

Phase 04 expands the waste-sorting catalog while preserving the Phase 01–03 application shell, authentication, dashboard, collection request forms, activity screen, and profile.

## Features

- Catalog cards with category icon, category label, short description, and bookmark action.
- Search across waste name, category, description, sorting instructions, and recycling information.
- Horizontal category filters with item counts.
- Saved guides backed by the existing Room `saved_waste_guides` table.
- Dedicated detail bottom sheet with description, numbered sorting steps, recycling information, and a note that acceptance rules vary by partner.
- "Cari mitra" action opens the Setor tab.
- Expanded offline starter catalog for when Supabase returns no active rows or cannot be reached.
- Clear indication when the catalog is using offline starter data, with a retry action.

## Data source

The online catalog continues to use the existing Supabase table:

`public.waste_catalog`

No new Supabase table is required for this phase. Existing fields are used:

- `id`
- `name`
- `category`
- `description`
- `sorting_instructions`
- `recycling_info`
- `image_url`
- `is_active`
- `created_at`

Saved guides continue to use the local Room table `saved_waste_guides`.

## Supabase setup

1. Open Supabase Dashboard → SQL Editor.
2. Run `PHASE_04_SEED_WASTE_CATALOG.sql`.
3. Confirm that `public.waste_catalog` contains active guide rows.
4. Ensure the existing SELECT policy for `waste_catalog` remains enabled for the app's publishable key.

The seed script is idempotent by waste-guide name. It does not create or seed fictional collection partners.

## Test checklist

1. Open the Pilah tab and confirm the catalog list appears.
2. Search by a material name, e.g. `botol`, `kardus`, or `baterai`.
3. Search by words from sorting instructions, not only by guide title.
4. Select each category chip and confirm the item count and list update.
5. Open a guide and check the detail bottom sheet.
6. Save a guide, close the app, reopen the Saved list, and confirm the guide remains saved.
7. Remove a saved guide and confirm it disappears from the Saved-only list.
8. Tap "Cari mitra" and confirm navigation to Setor.
9. Disable network access or temporarily use an empty catalog and confirm offline starter data plus the retry label are shown.
10. Restore connectivity and tap "Coba lagi"; confirm the online catalog replaces the offline starter data.

## Notes

- Category icons are vector resources and do not require image downloads.
- The `image_url` column remains optional; the current catalog uses lightweight local category icons to avoid loading remote images in scrolling rows.
- The catalog does not claim that every partner accepts every material. Users are reminded to check partner acceptance rules.
