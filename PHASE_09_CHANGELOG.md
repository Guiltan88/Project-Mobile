# Phase 09 — Changelog

1. Added `SessionRefreshPolicy` to distinguish rejected refresh credentials from transient network/server failures.
2. Updated `AuthRepository.restoreSession()` so status 0, timeout, 429, and 5xx do not erase the locally encrypted session; 400, 401, and 403 still clear it.
3. Added unit tests for session refresh invalidation policy.
4. Added Android instrumented tests for AES-GCM session persistence, safe Supabase error mapping, and manifest security flags/activity exposure.
5. Added a complete manual QA matrix covering Phase 01–08 features, network conditions, account isolation, database migrations, MapLibre, rewards, and reporting.
6. Added release signing and security review guidance.
7. No Supabase schema migration was introduced in Phase 09.
