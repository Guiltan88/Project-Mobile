# Phase 05 V9 — Footer Safe Area

## Issue addressed
The fixed bottom action area could be visually clipped/covered by the Android
system navigation area, and the scroll area could consume too much of the
available height.

## Changes
- Added native WindowInsets handling for Android navigation-bar height.
- Footer bottom padding now includes the actual navigation-bar inset.
- Requested insets after the BottomSheetDialog is shown.
- Reduced the scroll area's maximum height from 76% to 64% of display height
  so the header and fixed action footer retain their own visible space.
- Increased the end padding of scroll content to 34dp so the last content row
  can scroll clear of the footer divider.

## Preserved
- Both footer buttons remain equal width and 50dp high.
- Footer horizontal padding and spacing are unchanged.
- Square outer sheet, Setor-style component shapes, and V8 content spacing remain.
- Save and Find Partner actions are unchanged.
- No database or Supabase changes.

## Verification
- ZIP archive integrity checked.
- Source-level assertions checked.
- Full Gradle build still requires Android Studio with the project's Gradle
  distribution available locally or internet access.
