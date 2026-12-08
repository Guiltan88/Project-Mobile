# Phase 07 — Compile Fix Notes

## Fixed
- Renamed the local color variable `text` to `textColor` inside
  `ActivityFragment.showRequestTracking()`.
- Updated the corresponding `setTextColor(...)` calls and completed-stage
  text color expression.

## Root cause
The local `val text` shadowed the Android `TextView.text` property inside
`TextView.apply { ... }` blocks. Kotlin therefore interpreted assignments
such as `text = "..."` as attempts to reassign the immutable local color
variable, producing the reported `val cannot be reassigned` and String/Int
type mismatch errors.

## Scope
Only the variable-name collision in `ActivityFragment.kt` was changed.
The request tracking stages, status mapping, layout, Supabase model, and
Phase 07 SQL migration were left unchanged.

## Verification
- ZIP integrity checked.
- Source assertions checked for the renamed variable and absence of the
  shadowing declaration in `showRequestTracking()`.
- Full Android Gradle build was not run in this environment.
