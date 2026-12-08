# Phase 06 — Change Log

1. Supabase REST requests now use the stored user access token.
2. Added one-time automatic token refresh on HTTP 401 using the stored refresh token.
3. Added readable Indonesian error mapping for common Supabase/PostgREST/RLS errors.
4. EcoPoints queries now explicitly filter by the current user ID.
5. Verified-weight queries now use an embedded request relation filter for the current user ID.
6. Profile, requests, collection points, EcoPoints and verified weight no longer fall back to fabricated user/server data when Supabase is unavailable; Room cache is retained and otherwise the UI receives an empty/zero state with an error.
7. Waste guide starter data remains available as an offline catalog fallback.
8. Request creation verifies the request user ID against the active session before sending.
9. Database triggers now own `updated_at` for profile and request updates.
10. Added an idempotent RLS/grant/index migration script.
