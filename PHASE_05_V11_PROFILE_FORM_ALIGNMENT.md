# Phase 05 V11 — Edit Profile Form Alignment

## Scope
Updated the Edit Profile footer actions to use the same component, dimensions,
spacing, and styling as the Batal/Kirim buttons in the Setor ke Mitra form.

## Changes
- Replaced custom TextView action controls with MaterialButton.
- Button height: 50dp.
- Equal button widths: 1:1.
- Gap: 6dp.
- Outer horizontal padding: 20dp.
- Footer top/bottom base padding: 12dp / 16dp.
- Corner radius: 14dp.
- Text size: 14sp.
- Batal: white background, line border, dark text.
- Simpan: primary green background, white text.
- Added Android navigation-bar inset handling so the fixed footer remains
  above the gesture/navigation area.
- Kept existing profile fields, validation, save callback, and ViewModel flow.

## Verification
- ZIP archive integrity checked.
- Source-level assertions checked for imports, button styles, dimensions,
  equal widths, spacing, and navigation-bar inset handling.
- Full Gradle build must be run in Android Studio.
