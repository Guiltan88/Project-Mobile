# Phase 05 V5 — Content-first Waste Guide Detail Sheet

## Corrected design direction
The waste-guide detail sheet is an information/detail page, not an input form. It no longer imitates the Setor ke Mitra or Activity form layout.

## Layout
- Compact drag handle at the top.
- Hero row with waste icon, category, and waste name.
- Description displayed as plain supporting text.
- "Cara memilah" displayed as open numbered steps without an enclosing input-like card.
- "Manfaat daur ulang" displayed in one subtle green information panel.
- Note displayed as plain muted text.
- Fixed footer with equal-width Save and Find Partner buttons.

## Behavior
- Short content wraps to its natural height.
- Long content scrolls while footer actions remain fixed.
- Save and Find Partner callbacks are retained.
- Setor ke Mitra's `smallCaption` spacing adjustment from the prior version is retained.

## Verification
- ZIP archive integrity checked.
- Source-level assertions checked.
- Full Gradle build should be verified in Android Studio.
