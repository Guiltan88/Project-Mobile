# PilahKita Phase 02 — flat illustration assets

Phase 02 now uses a hybrid resource approach:

- Android XML drawables remain responsible for simple UI surfaces, button states, rounded backgrounds, and onboarding dots.
- Flat illustrations are bundled as WebP image resources in `app/src/main/res/drawable-nodpi/`.
- Matching PNG exports are kept in `app/src/main/assets/illustrations/` as high-quality source copies.

## Bundled illustrations

| Resource | App usage | Format | Dimensions |
|---|---|---|---|
| `illust_sorting` | Tutorial page 1 | WebP + PNG | 960 × 840 px |
| `illust_recycling` | Tutorial page 2 | WebP + PNG | 960 × 840 px |
| `illust_collection` | MainActivity and Tutorial page 3 | WebP + PNG | 960 × 840 px |

These are raster exports of the three flat vector illustrations already included in the PilahKita project. The authentication pages now use a minimal form-first layout without large illustrations; the bundled illustrations remain in use on Tutorial/Onboarding and the Phase 03 Home dashboard and tutorial screens.

## Runtime behavior

All illustrations are bundled inside the APK. The app does not download illustration files, does not require a network connection to display them, and does not use a remote-image fallback. This keeps the Phase 02 visual screens predictable and available offline.

## Updating an illustration

1. Replace the corresponding WebP in `app/src/main/res/drawable-nodpi/`.
2. Keep the same resource name so existing layouts and Kotlin references continue to work.
3. If a PNG source copy is maintained, update the matching file in `app/src/main/assets/illustrations/` as well.
4. Rebuild the app and verify the image at normal phone density.

The SplashScreen layout, activity, logo, and original splash palette are intentionally unchanged.
