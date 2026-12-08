# PilahKita — Phase 08: Rewards & Reporting

## Fitur
1. EcoPoints balance is calculated from `eco_points_transactions`.
2. Point transaction history (earned, redeemed, adjustment).
3. Rewards catalogue from Supabase `rewards`.
4. Reward redemption through the secure `redeem_reward(p_reward_id)` RPC.
5. Redemption history from `reward_redemptions`.
6. Personal reporting:
   - total verified waste weight
   - completed collection count
   - six-month verified contribution chart
   - verified weight by waste category
7. Published educational content from `educational_contents`.
8. Toolbar notifications read from `notifications`; selecting an unread notification marks it read.
9. Home EcoPoints card opens the Rewards & Reporting screen.

## Database changes
Run in Supabase SQL Editor, in this order:
1. Existing `PilahKita_Supabase_Setup.sql` (only if creating a new empty project).
2. Existing `PHASE_06_SUPABASE_INTEGRATION.sql`.
3. New `PHASE_08_REWARDS_REPORTING.sql`.

Do not rerun the initial setup against an existing live project unless you understand its effects. The Phase 08 migration is designed to be re-runnable and does not delete user data.

## New Supabase tables
- `rewards`
- `reward_redemptions`

Existing tables reused:
- `eco_points_transactions`
- `collection_requests`
- `request_items`
- `waste_catalog`
- `collection_points`
- `notifications`
- `educational_contents`

## Security rules
- Android can read active rewards and its own redemption history.
- Android cannot write to `eco_points_transactions`.
- Android cannot directly create or update redemption rows.
- All redemption validation, balance deduction, stock decrement, and notification creation happen in one database transaction through `redeem_reward`.
- Points are earned only by a trusted partner/admin/backend process after verified weight is recorded.
- `admin_collection_reports` is granted to `service_role` only; do not put a service-role key in the Android application.

## Reward catalogue setup
The migration intentionally does not activate fictional inventory. Insert real reward items after the operator confirms stock, terms, and fulfillment. Set `is_active = true` only when the reward is genuinely available. Use `stock = NULL` for unlimited inventory or a positive integer for limited stock.

## Android configuration
The app continues to use:
- `supabase.url`
- `supabase.publishableKey`

Keep these in `local.properties`. Never put a Supabase secret/service-role key in Android.

## Local cache
Room database schema is upgraded from version 3 to version 4. Migration `MIGRATION_3_4` adds category/material/date fields to cached verified request-item metrics. Existing local data is retained.

## Reporting definition
Personal waste reports include only request items whose parent collection request has status `completed`. The weight shown is `verified_weight_kg`, not the user-entered estimated weight. Monthly grouping uses the request completion/update timestamp where available.

## Validation
- SQL migration and Android sources are included in this ZIP.
- XML well-formedness and ZIP integrity are checked.
- Run Gradle Sync and Build in Android Studio before installing.
- Full Android Gradle build was not executed as part of archive generation.
