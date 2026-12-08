-- PILAHKITA V6 - izin mengubah dan membatalkan permintaan sendiri
-- Jalankan di Supabase SQL Editor setelah skema utama dibuat.
-- Pembatalan memakai soft delete: status menjadi 'cancelled'.

grant update (collection_point_id, service_type, scheduled_at, address, latitude, longitude, notes, status, updated_at)
    on table public.collection_requests to authenticated;

drop policy if exists collection_requests_update_pending_own on public.collection_requests;
create policy collection_requests_update_pending_own
    on public.collection_requests for update to authenticated
    using ((select auth.uid()) = user_id and status = 'pending')
    with check (
        (select auth.uid()) = user_id
        and status in ('pending', 'cancelled')
    );

-- Tidak memberikan DELETE permanen untuk collection_requests.
-- Riwayat dan jejak permintaan tetap tersimpan untuk audit.
