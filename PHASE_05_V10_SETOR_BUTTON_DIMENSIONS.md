# Phase 05 V10 — Match Setor Button Dimensions

## Reference
The footer actions in `WasteGuideDetailSheet.kt` now follow the same dimensions
and MaterialButton configuration as the Batal/Kirim actions in `SetorFragment.kt`.

## Matched properties
- Button height: 50dp for both buttons.
- Width: equal weight (1:1).
- Gap: 6dp between buttons.
- Outer horizontal padding: 20dp.
- Footer top padding: 12dp.
- Base footer bottom padding: 16dp, same as SetorFragment.
- Corner radius: 14dp.
- Text size: 14sp.
- Save button: white fill, line stroke, primary text.
- Find partner button: primary green fill, white text.
- Removed detail-only minHeight and inset overrides so both use the same
  MaterialButton default configuration as the Setor form.

## Preserved from V9
- Android navigation-bar WindowInsets are still applied dynamically.
- Footer bottom padding is 16dp + the real navigation-bar inset.
- Scroll content and fixed footer remain separate.
- Square outer sheet and V8 content spacing remain.
- Save and Find Partner callbacks are unchanged.
- No database or Supabase changes.

## Verification
- ZIP archive integrity checked.
- Source-level geometry and style assertions checked.
- Full Gradle build must be run in Android Studio.
