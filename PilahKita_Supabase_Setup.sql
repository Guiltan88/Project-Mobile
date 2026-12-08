-- ============================================================
-- PILAHKITA - SUPABASE DATABASE INITIAL SETUP
-- Target: a NEW / EMPTY Supabase project
-- Tables: profiles, waste_catalog, collection_points,
--         collection_requests, request_items,
--         eco_points_transactions, favorites,
--         educational_contents, notifications
--
-- SECURITY NOTES:
-- - Android app uses only the Supabase publishable key.
-- - Do NOT place a Supabase secret/service_role key in Android.
-- - RLS is enabled on every public table below.
-- - Partner/catalog/content/points verification writes are
--   reserved for a trusted backend/admin process.
-- ============================================================

-- 1. USER PROFILE (one-to-one with Supabase Auth user)
create table if not exists public.profiles (
    id uuid primary key references auth.users (id) on delete cascade,
    full_name text,
    phone text,
    avatar_url text,
    address text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- 2. WASTE CATALOG / SORTING GUIDE
create table if not exists public.waste_catalog (
    id uuid primary key default gen_random_uuid(),
    name text not null,
    category text not null,
    description text,
    sorting_instructions text,
    recycling_info text,
    image_url text,
    is_active boolean not null default true,
    created_at timestamptz not null default now()
);

-- 3. COLLECTION POINTS / PARTNER DIRECTORY
-- Source of truth remains the separate partner backend.
-- This Supabase table is a read-only directory/sync copy for Android.
create table if not exists public.collection_points (
    id uuid primary key default gen_random_uuid(),
    external_id text unique,
    name text not null,
    address text not null,
    city text,
    latitude double precision,
    longitude double precision,
    phone text,
    opening_hours text,
    accepted_materials text[] not null default '{}',
    is_active boolean not null default true,
    updated_at timestamptz not null default now(),
    constraint collection_points_latitude_range
        check (latitude is null or latitude between -90 and 90),
    constraint collection_points_longitude_range
        check (longitude is null or longitude between -180 and 180)
);

-- 4. USER COLLECTION / PICKUP / DROP-OFF REQUESTS
create table if not exists public.collection_requests (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users (id) on delete cascade,
    collection_point_id uuid references public.collection_points (id) on delete set null,
    service_type text not null check (service_type in ('pickup', 'dropoff')),
    scheduled_at timestamptz,
    address text,
    latitude double precision,
    longitude double precision,
    notes text,
    status text not null default 'pending'
        check (status in ('pending', 'confirmed', 'scheduled', 'in_progress', 'completed', 'cancelled', 'rejected')),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint collection_requests_latitude_range
        check (latitude is null or latitude between -90 and 90),
    constraint collection_requests_longitude_range
        check (longitude is null or longitude between -180 and 180)
);

-- 5. ITEMS / MATERIALS INCLUDED IN A REQUEST
create table if not exists public.request_items (
    id uuid primary key default gen_random_uuid(),
    request_id uuid not null references public.collection_requests (id) on delete cascade,
    waste_id uuid references public.waste_catalog (id) on delete set null,
    material_name text not null,
    quantity numeric(12,2) not null default 1 check (quantity > 0),
    unit text not null default 'item',
    estimated_weight_kg numeric(12,3) check (estimated_weight_kg is null or estimated_weight_kg >= 0),
    verified_weight_kg numeric(12,3) check (verified_weight_kg is null or verified_weight_kg >= 0),
    points_awarded integer not null default 0 check (points_awarded >= 0),
    notes text,
    created_at timestamptz not null default now()
);

-- 6. ECO POINTS LEDGER
-- Positive points_delta = earned/adjustment credit; negative = redemption/debit.
-- Inserts are reserved for a trusted backend after weight verification.
create table if not exists public.eco_points_transactions (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users (id) on delete cascade,
    request_id uuid references public.collection_requests (id) on delete set null,
    transaction_type text not null
        check (transaction_type in ('earned', 'redeemed', 'adjustment')),
    points_delta integer not null check (points_delta <> 0),
    description text,
    created_at timestamptz not null default now()
);

-- 7. FAVORITE WASTE GUIDES
create table if not exists public.favorites (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users (id) on delete cascade,
    waste_id uuid not null references public.waste_catalog (id) on delete cascade,
    created_at timestamptz not null default now(),
    constraint favorites_user_waste_unique unique (user_id, waste_id)
);

-- 8. ENVIRONMENTAL EDUCATION CONTENT
create table if not exists public.educational_contents (
    id uuid primary key default gen_random_uuid(),
    title text not null,
    category text,
    summary text,
    content_body text,
    cover_image_url text,
    read_time_minutes smallint,
    is_published boolean not null default false,
    published_at timestamptz,
    created_at timestamptz not null default now(),
    constraint educational_contents_read_time_positive
        check (read_time_minutes is null or read_time_minutes > 0)
);

-- 9. USER NOTIFICATIONS
create table if not exists public.notifications (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users (id) on delete cascade,
    title text not null,
    message text not null,
    notification_type text not null default 'general',
    related_request_id uuid references public.collection_requests (id) on delete set null,
    is_read boolean not null default false,
    created_at timestamptz not null default now()
);

-- Helpful indexes for user-scoped queries and joins.
create index if not exists idx_collection_requests_user_id
    on public.collection_requests (user_id, created_at desc);
create index if not exists idx_collection_requests_point_id
    on public.collection_requests (collection_point_id);
create index if not exists idx_request_items_request_id
    on public.request_items (request_id);
create index if not exists idx_request_items_waste_id
    on public.request_items (waste_id);
create index if not exists idx_points_transactions_user_id
    on public.eco_points_transactions (user_id, created_at desc);
create index if not exists idx_favorites_user_id
    on public.favorites (user_id);
create index if not exists idx_notifications_user_id
    on public.notifications (user_id, created_at desc);

-- Create a profile automatically after Supabase Auth creates a user.
create or replace function public.handle_new_pilahkita_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    insert into public.profiles (id, full_name, phone)
    values (
        new.id,
        new.raw_user_meta_data ->> 'full_name',
        new.raw_user_meta_data ->> 'phone'
    )
    on conflict (id) do update
    set full_name = coalesce(excluded.full_name, public.profiles.full_name),
        phone = coalesce(excluded.phone, public.profiles.phone);
    return new;
end;
$$;

revoke all on function public.handle_new_pilahkita_user() from public, anon, authenticated;
drop trigger if exists on_pilahkita_auth_user_created on auth.users;
create trigger on_pilahkita_auth_user_created
    after insert on auth.users
    for each row execute procedure public.handle_new_pilahkita_user();

-- Backfill profiles for accounts that were created before this trigger was installed.
insert into public.profiles (id, full_name, phone)
select
    u.id,
    u.raw_user_meta_data ->> 'full_name',
    u.raw_user_meta_data ->> 'phone'
from auth.users u
on conflict (id) do nothing;

-- Enable RLS on every exposed table.
alter table public.profiles enable row level security;
alter table public.waste_catalog enable row level security;
alter table public.collection_points enable row level security;
alter table public.collection_requests enable row level security;
alter table public.request_items enable row level security;
alter table public.eco_points_transactions enable row level security;
alter table public.favorites enable row level security;
alter table public.educational_contents enable row level security;
alter table public.notifications enable row level security;

-- Remove client grants first; then grant only what the Android app needs.
revoke all on table public.profiles from anon, authenticated;
revoke all on table public.waste_catalog from anon, authenticated;
revoke all on table public.collection_points from anon, authenticated;
revoke all on table public.collection_requests from anon, authenticated;
revoke all on table public.request_items from anon, authenticated;
revoke all on table public.eco_points_transactions from anon, authenticated;
revoke all on table public.favorites from anon, authenticated;
revoke all on table public.educational_contents from anon, authenticated;
revoke all on table public.notifications from anon, authenticated;

grant usage on schema public to anon, authenticated;

-- Public read-only reference data.
grant select on table public.waste_catalog to anon, authenticated;
grant select on table public.collection_points to anon, authenticated;
grant select on table public.educational_contents to anon, authenticated;

-- Signed-in user's profile.
grant select on table public.profiles to authenticated;
grant update (full_name, phone, avatar_url, address, updated_at)
    on table public.profiles to authenticated;

-- Signed-in user can create a request and read their own request/items.
grant select on table public.collection_requests to authenticated;
grant insert (user_id, collection_point_id, service_type, scheduled_at, address, latitude, longitude, notes)
    on table public.collection_requests to authenticated;
grant update (collection_point_id, service_type, scheduled_at, address, latitude, longitude, notes, status, updated_at)
    on table public.collection_requests to authenticated;
grant select on table public.request_items to authenticated;
grant insert (request_id, waste_id, material_name, quantity, unit, estimated_weight_kg, notes)
    on table public.request_items to authenticated;

-- Points are readable by their owner; creation is backend-only.
grant select on table public.eco_points_transactions to authenticated;

-- User manages only their own favorites.
grant select, insert, delete on table public.favorites to authenticated;

-- User reads own notifications and can only update the read flag.
grant select on table public.notifications to authenticated;
grant update (is_read) on table public.notifications to authenticated;

-- RLS policies. Drop first so this script can be re-run safely on this schema.
drop policy if exists profiles_select_own on public.profiles;
drop policy if exists profiles_update_own on public.profiles;
drop policy if exists waste_catalog_read_active on public.waste_catalog;
drop policy if exists collection_points_read_active on public.collection_points;
drop policy if exists collection_requests_select_own on public.collection_requests;
drop policy if exists collection_requests_insert_own on public.collection_requests;
drop policy if exists request_items_select_own_request on public.request_items;
drop policy if exists request_items_insert_own_request on public.request_items;
drop policy if exists points_transactions_select_own on public.eco_points_transactions;
drop policy if exists favorites_select_own on public.favorites;
drop policy if exists favorites_insert_own on public.favorites;
drop policy if exists favorites_delete_own on public.favorites;
drop policy if exists educational_contents_read_published on public.educational_contents;
drop policy if exists notifications_select_own on public.notifications;
drop policy if exists notifications_update_own on public.notifications;

create policy profiles_select_own
    on public.profiles for select to authenticated
    using ((select auth.uid()) = id);

create policy profiles_update_own
    on public.profiles for update to authenticated
    using ((select auth.uid()) = id)
    with check ((select auth.uid()) = id);

create policy waste_catalog_read_active
    on public.waste_catalog for select to anon, authenticated
    using (is_active = true);

create policy collection_points_read_active
    on public.collection_points for select to anon, authenticated
    using (is_active = true);

create policy collection_requests_select_own
    on public.collection_requests for select to authenticated
    using ((select auth.uid()) = user_id);

create policy collection_requests_insert_own
    on public.collection_requests for insert to authenticated
    with check ((select auth.uid()) = user_id);

drop policy if exists collection_requests_update_pending_own on public.collection_requests;
create policy collection_requests_update_pending_own
    on public.collection_requests for update to authenticated
    using ((select auth.uid()) = user_id and status = 'pending')
    with check ((select auth.uid()) = user_id and status in ('pending', 'cancelled'));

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

create policy points_transactions_select_own
    on public.eco_points_transactions for select to authenticated
    using ((select auth.uid()) = user_id);

create policy favorites_select_own
    on public.favorites for select to authenticated
    using ((select auth.uid()) = user_id);

create policy favorites_insert_own
    on public.favorites for insert to authenticated
    with check ((select auth.uid()) = user_id);

create policy favorites_delete_own
    on public.favorites for delete to authenticated
    using ((select auth.uid()) = user_id);

create policy educational_contents_read_published
    on public.educational_contents for select to anon, authenticated
    using (is_published = true);

create policy notifications_select_own
    on public.notifications for select to authenticated
    using ((select auth.uid()) = user_id);

create policy notifications_update_own
    on public.notifications for update to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

-- End of setup.
-- Note: collection_points and educational_contents are populated by a
-- trusted backend/admin. Status/verified weights/points/notifications are
-- written by a trusted backend, not directly by the Android client.
