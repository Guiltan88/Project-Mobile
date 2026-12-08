# Phase 05 V4 — Form-style adaptive detail sheet

## Waste guide detail sheet
- Rebuilt the guide detail sheet using the same visual form language as Setor ke Mitra.
- Added a compact header with title, subtitle, and close control.
- Displayed the waste type as a read-only rounded pale-green field with icon and category.
- Displayed description, sorting instructions, and recycling benefit in adaptive rounded field surfaces.
- Kept the bottom action area fixed, with equal-width Save and Find Partner buttons matching Setor ke Mitra sizing.
- Kept content height adaptive: short content wraps; longer content scrolls within a maximum height.

## Setor ke Mitra
- Fixed the actual `smallCaption` used by the `Jenis sampah` spinner.
- Added 8dp bottom spacing and disabled font padding so the caption does not crowd the field.

## Preserved
- Save/favorite callback and find-partner callback.
- Room/Supabase data flow and other Phase 05 files.
- No changes to the splash screen or unrelated UI screens.

## Verification
- Source replacement assertions passed.
- ZIP integrity checked.
- Full Gradle build must still be verified in Android Studio.

## Source-order correction
- Moved the local `addField` helper below the `content` view declaration so the helper captures an already-declared view.
