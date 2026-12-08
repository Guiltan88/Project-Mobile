# Phase 05 V7.1 — Field Color Fix

Fixed the Kotlin compile error `Unresolved reference: field` in
`WasteGuideDetailSheet.kt`.

Added the missing local color declaration:
`val field = context.getColor(R.color.dash_field)`

This uses the same `dash_field` resource already used by the Setor-style form
and by the close control in the guide detail sheet. No UI layout, radius,
navigation, database, or behavior changes were made from V7.
