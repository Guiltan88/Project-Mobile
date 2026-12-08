-- ============================================================
-- PILAHKITA - PHASE 06 SUPABASE INTEGRATION
-- Jalankan SETELAH PilahKita_Supabase_Setup.sql.
-- Aman dijalankan ulang; tidak menghapus data aplikasi.
--
-- Prinsip keamanan:
-- 1. Android hanya memakai publishable key + access token pengguna.
-- 2. RLS membatasi profil, permintaan, item, dan poin berdasarkan auth.uid().
-- 3. Katalog dan daftar mitra hanya dapat dibaca aplikasi.
-- 4. Status terverifikasi, berat terverifikasi, dan EcoPoints ditulis backend/admin.
-- 5. Permintaan dihapus secara soft delete: status = 'cancelled'.
-- ============================================================

begin;

-- Timestamp diatur oleh database, bukan oleh aplikasi client.
alter table public.profiles
    add column if not exists updated_at timestamptz not null default now();

alter table public.collection_requests
    add column if not exists updated_at timestamptz not null default now();

create or replace function public.pilahkita_set_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $function$
begin
    new.updated_at := pg_catalog.now();
    return new;
end;
$function$;

drop trigger if exists trg_pilahkita_profiles_updated_at on public.profiles;
create trigger trg_pilahkita_profiles_updated_at
before update on public.profiles
for each row execute function public.pilahkita_set_updated_at();

drop trigger if exists trg_pilahkita_requests_updated_at on public.collection_requests;
create trigger trg_pilahkita_requests_updated_at
before update on public.collection_requests
for each row execute function public.pilahkita_set_updated_at();

-- RLS tetap aktif pada seluruh tabel yang dapat diakses melalui Data API.
alter table public.profiles enable row level security;
alter table public.waste_catalog enable row level security;
alter table public.collection_points enable row level security;
alter table public.collection_requests enable row level security;
alter table public.request_items enable row level security;
alter table public.eco_points_transactions enable row level security;
alter table public.favorites enable row level security;
alter table public.educational_contents enable row level security;
alter table public.notifications enable row level security;

grant usage on schema public to anon, authenticated;

-- Reset only the client grants required by the Android application.
revoke all on table public.profiles from anon, authenticated;
revoke all on table public.waste_catalog from anon, authenticated;
revoke all on table public.collection_points from anon, authenticated;
revoke all on table public.collection_requests from anon, authenticated;
revoke all on table public.request_items from anon, authenticated;
revoke all on table public.eco_points_transactions from anon, authenticated;
revoke all on table public.favorites from anon, authenticated;
revoke all on table public.educational_contents from anon, authenticated;
revoke all on table public.notifications from anon, authenticated;

-- Public/reference data: read-only from Android.
grant select on table public.waste_catalog to anon, authenticated;
grant select on table public.collection_points to anon, authenticated;
grant select on table public.educational_contents to anon, authenticated;

-- Profile: the trigger creates the row; the owner may read/update their own fields.
grant select on table public.profiles to authenticated;
revoke update (updated_at) on table public.profiles from authenticated;
grant update (full_name, phone, avatar_url, address)
    on table public.profiles to authenticated;

-- Requests: owner may create/read and edit only while status is pending.
grant select on table public.collection_requests to authenticated;
grant insert (
    user_id, collection_point_id, service_type, scheduled_at,
    address, latitude, longitude, notes
) on table public.collection_requests to authenticated;
revoke update (updated_at) on table public.collection_requests from authenticated;
grant update (
    collection_point_id, service_type, scheduled_at,
    address, latitude, longitude, notes, status
) on table public.collection_requests to authenticated;

-- Request item details: user may submit/read their own request items.
-- Verified weight and awarded points are intentionally excluded from INSERT.
grant select on table public.request_items to authenticated;
grant insert (
    request_id, waste_id, material_name, quantity, unit,
    estimated_weight_kg, notes
) on table public.request_items to authenticated;

-- EcoPoints and notifications are read-only except marking a notification read.
grant select on table public.eco_points_transactions to authenticated;
grant select on table public.notifications to authenticated;
grant update (is_read) on table public.notifications to authenticated;

-- Saved guides remain local in Room for this phase; the table is retained
-- for compatibility with the earlier schema but is not written by the app.
-- Do not grant client write access to the ledger or reference directories.

-- Remove and recreate only the policies managed by this phase.
drop policy if exists profiles_select_own on public.profiles;
create policy profiles_select_own
on public.profiles for select to authenticated
using ((select auth.uid()) = id);

drop policy if exists profiles_update_own on public.profiles;
create policy profiles_update_own
on public.profiles for update to authenticated
using ((select auth.uid()) = id)
with check ((select auth.uid()) = id);

drop policy if exists waste_catalog_read_active on public.waste_catalog;
create policy waste_catalog_read_active
on public.waste_catalog for select to anon, authenticated
using (is_active = true);

drop policy if exists collection_points_read_active on public.collection_points;
create policy collection_points_read_active
on public.collection_points for select to anon, authenticated
using (is_active = true);

drop policy if exists collection_requests_select_own on public.collection_requests;
create policy collection_requests_select_own
on public.collection_requests for select to authenticated
using ((select auth.uid()) = user_id);

drop policy if exists collection_requests_insert_own on public.collection_requests;
create policy collection_requests_insert_own
on public.collection_requests for insert to authenticated
with check ((select auth.uid()) = user_id);

drop policy if exists collection_requests_update_pending_own on public.collection_requests;
create policy collection_requests_update_pending_own
on public.collection_requests for update to authenticated
using (
    (select auth.uid()) = user_id
    and status = 'pending'
)
with check (
    (select auth.uid()) = user_id
    and status in ('pending', 'cancelled')
);

drop policy if exists request_items_select_own_request on public.request_items;
create policy request_items_select_own_request
on public.request_items for select to authenticated
using (
    exists (
        select 1
        from public.collection_requests r
        where r.id = request_items.request_id
          and r.user_id = (select auth.uid())
    )
);

drop policy if exists request_items_insert_own_request on public.request_items;
create policy request_items_insert_own_request
on public.request_items for insert to authenticated
with check (
    exists (
        select 1
        from public.collection_requests r
        where r.id = request_items.request_id
          and r.user_id = (select auth.uid())
    )
);

drop policy if exists points_transactions_select_own on public.eco_points_transactions;
create policy points_transactions_select_own
on public.eco_points_transactions for select to authenticated
using ((select auth.uid()) = user_id);

drop policy if exists educational_contents_read_published on public.educational_contents;
create policy educational_contents_read_published
on public.educational_contents for select to anon, authenticated
using (is_published = true);

drop policy if exists notifications_select_own on public.notifications;
create policy notifications_select_own
on public.notifications for select to authenticated
using ((select auth.uid()) = user_id);

drop policy if exists notifications_update_own on public.notifications;
create policy notifications_update_own
on public.notifications for update to authenticated
using ((select auth.uid()) = user_id)
with check ((select auth.uid()) = user_id);

-- Indexes used by the user's activity, request-item, and points queries.
create index if not exists idx_collection_requests_user_created
    on public.collection_requests (user_id, created_at desc);

create index if not exists idx_collection_requests_user_status
    on public.collection_requests (user_id, status);

create index if not exists idx_request_items_request_id
    on public.request_items (request_id);

create index if not exists idx_points_transactions_user_created
    on public.eco_points_transactions (user_id, created_at desc);

commit;

-- ============================================================
-- VERIFICATION QUERIES
-- Run separately if you want to inspect the results in SQL Editor.
-- ============================================================

-- Count non-ID attributes for the two main user-data tables.
select table_name,
       count(*) filter (where column_name <> 'id') as non_id_attributes
from information_schema.columns
where table_schema = 'public'
  and table_name in ('profiles', 'collection_requests')
group by table_name
order by table_name;

-- Confirm RLS is enabled on all app-facing tables.
select schemaname, tablename, rowsecurity
from pg_tables
where schemaname = 'public'
  and tablename in (
      'profiles', 'waste_catalog', 'collection_points',
      'collection_requests', 'request_items',
      'eco_points_transactions', 'favorites',
      'educational_contents', 'notifications'
  )
order by tablename;

-- Inspect policies installed on the core user-data tables.
select schemaname, tablename, policyname, roles, cmd
from pg_policies
where schemaname = 'public'
  and tablename in (
      'profiles', 'collection_requests', 'request_items',
      'eco_points_transactions', 'waste_catalog', 'collection_points'
  )
order by tablename, policyname;
