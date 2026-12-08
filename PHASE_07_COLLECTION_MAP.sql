-- ============================================================
-- PILAHKITA - PHASE 07: COLLECTION MAP + REQUEST PHOTO STORAGE
-- Jalankan setelah PHASE_06_SUPABASE_INTEGRATION.sql.
-- Tidak menghapus data yang sudah ada.
-- ============================================================

begin;

-- Optional photo proof is stored as a private Storage object path.
alter table public.request_items
    add column if not exists photo_path text;

-- Add the photo_path column to the authenticated user's insert grant.
grant insert (photo_path) on table public.request_items to authenticated;

-- Keep the photo path bound to the same user and request as the item row.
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
    and (
        photo_path is null
        or photo_path like ((select auth.uid())::text || '/' || request_id::text || '/%')
    )
);

-- Private bucket: clients may upload/read/delete only files under their own UUID folder.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
    'request-photos',
    'request-photos',
    false,
    5242880,
    array['image/jpeg']
)
on conflict (id) do update set
    public = false,
    file_size_limit = 5242880,
    allowed_mime_types = array['image/jpeg'];

drop policy if exists request_photos_insert_own on storage.objects;
create policy request_photos_insert_own
on storage.objects for insert to authenticated
with check (
    bucket_id = 'request-photos'
    and (storage.foldername(name))[1] = (select auth.uid())::text
    and exists (
        select 1 from public.collection_requests r
        where r.id::text = (storage.foldername(name))[2]
          and r.user_id = (select auth.uid())
    )
);

drop policy if exists request_photos_select_own on storage.objects;
create policy request_photos_select_own
on storage.objects for select to authenticated
using (
    bucket_id = 'request-photos'
    and (storage.foldername(name))[1] = (select auth.uid())::text
    and exists (
        select 1 from public.collection_requests r
        where r.id::text = (storage.foldername(name))[2]
          and r.user_id = (select auth.uid())
    )
);

drop policy if exists request_photos_delete_own on storage.objects;
create policy request_photos_delete_own
on storage.objects for delete to authenticated
using (
    bucket_id = 'request-photos'
    and (storage.foldername(name))[1] = (select auth.uid())::text
    and exists (
        select 1 from public.collection_requests r
        where r.id::text = (storage.foldername(name))[2]
          and r.user_id = (select auth.uid())
    )
);

commit;

-- Verification: column and bucket should both be present.
select column_name, data_type
from information_schema.columns
where table_schema = 'public'
  and table_name = 'request_items'
  and column_name = 'photo_path';

select id, name, public, file_size_limit, allowed_mime_types
from storage.buckets
where id = 'request-photos';

select policyname, cmd, roles
from pg_policies
where schemaname = 'storage'
  and tablename = 'objects'
  and policyname like 'request_photos_%'
order by policyname;


-- Check partner locations used by the map. Rows without valid coordinates
-- remain visible in the list but do not receive a map marker.
select id, name, address, city, latitude, longitude, is_active
from public.collection_points
order by name;
