# Phase 05 V12 — Square Edit Profile Sheet

## Issue
The Edit Profile bottom sheet still had rounded outer top corners.

## Fix
- Replaced the root form's 22dp rounded background with a plain white
  `ColorDrawable`, producing square 0dp outer corners.
- Disabled outline clipping on the root.
- Replaced the Material BottomSheet surface background with a transparent
  `ColorDrawable` and disabled outline clipping.
- Set the dialog window background to transparent so the platform window
  cannot add another rounded surface behind the form.

## Preserved
- V11 MaterialButton footer: Batal and Simpan remain equal 50dp buttons.
- 6dp button gap, 14dp button corner radius, 14sp text.
- Navigation-bar inset handling.
- Existing profile fields, validation, save callback, and ViewModel flow.
- Input field shapes remain unchanged; only the outer form/sheet corners
  are made square.

## Verification
- ZIP archive integrity checked.
- Source-level assertions checked.
- Full Gradle build must be run in Android Studio.
