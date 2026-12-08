# Phase 05 V7 — Setor Component Style / Square Sheet

## Design correction
The previous V6 only reduced corner radii, leaving the detail sheet visibly rounded.
V7 changes the outer sheet itself to a true square-corner surface and uses the actual
shape conventions from `SetorFragment.kt` for inner components.

## Applied SetorFragment conventions
- Bottom-sheet surface: 0dp radius (square outer corners), matching the Setor bottom-sheet setup.
- Header: title + supporting text + 40dp close control, matching the Setor form header structure.
- Close control: pale field fill, outline, 24dp circular control.
- Information/benefit panel: Setor-style soft-green panel with 14dp radius.
- Icon field: field fill + line stroke + 13dp radius, matching the waste spinner/input field family.
- Footer buttons: 14dp radius, matching Batal/Kirim in SetorFragment.
- Instruction number markers remain circular as instructional markers.

## Content behavior preserved
- The guide remains a content-first information page, not an input form.
- Description and instructions remain plain text.
- Save and Find Partner callbacks remain intact.
- Short content wraps naturally; long content scrolls with a fixed footer.

## Verification
- ZIP archive integrity checked.
- Source-level assertions checked.
- Full Gradle build still needs to be run in Android Studio.
