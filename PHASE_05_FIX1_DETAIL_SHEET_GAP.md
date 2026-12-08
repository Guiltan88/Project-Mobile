# Phase 05 Fix 1 — Waste Guide Detail Sheet spacing

## Changes
- Removed the fixed 84% sheet height that created a large blank area for short guide content.
- Changed the guide ScrollView to WRAP_CONTENT with isFillViewport = false.
- Added a maximum measured height for the ScrollView so long guide content remains scrollable.
- Kept the bottom action buttons in a fixed footer below the divider.
- Set the bottom sheet container to WRAP_CONTENT.

## Expected result
For short guide entries, the bottom sheet ends shortly after the guide note and action buttons.
For longer entries, the content area scrolls while the action buttons remain visible.

## Verification
- Source patch assertions passed.
- ZIP integrity checked after packaging.
- Full Gradle build still needs to be run in Android Studio on the user's machine.
