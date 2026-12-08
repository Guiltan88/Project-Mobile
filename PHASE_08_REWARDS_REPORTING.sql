-- ============================================================
-- PILAHKITA - PHASE 08: REWARDS & REPORTING
-- Jalankan SETELAH PHASE_06_SUPABASE_INTEGRATION.sql.
-- Idempotent: aman dijalankan ulang dan tidak menghapus data.
--
-- SECURITY:
-- - Android hanya membaca katalog reward dan riwayat milik sendiri.
-- - Android tidak boleh INSERT/UPDATE ledger poin.
-- - Penukaran poin hanya melalui RPC redeem_reward().
-- - RPC mengunci saldo pengguna dan reward dalam satu transaksi.
-- - View laporan agregat admin hanya diberikan ke service_role.
-- ============================================================

begin;

-- 1. Reward catalogue. Stock NULL means unlimited; stock 0 means unavailable.
create table if not exists public.rewards (
    id uuid primary key default gen_random_uuid(),
    slug text not null unique,
    title text not null,
    description text,
    category text not null default 'Umum',
    points_cost integer not null check (points_cost > 0),
    image_url text,
    stock integer,
    terms text,
    is_active boolean not null default false,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint rewards_stock_nonnegative check (stock is null or stock >= 0)
);

-- 2. User redemption records. Client cannot insert or modify these rows.
create table if not exists public.reward_redemptions (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    reward_id uuid not null references public.rewards(id) on delete restrict,
    points_spent integer not null check (points_spent > 0),
    status text not null default 'pending'
        check (status in ('pending', 'approved', 'fulfilled', 'rejected', 'cancelled')),
    redemption_code text not null default upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 10)),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint reward_redemptions_code_unique unique (redemption_code)
);

create index if not exists idx_rewards_active_cost
    on public.rewards (is_active, points_cost);
create index if not exists idx_reward_redemptions_user_created
    on public.reward_redemptions (user_id, created_at desc);
create index if not exists idx_reward_redemptions_reward
    on public.reward_redemptions (reward_id);

alter table public.rewards enable row level security;
alter table public.reward_redemptions enable row level security;

revoke all on table public.rewards from anon, authenticated;
revoke all on table public.reward_redemptions from anon, authenticated;

grant select on table public.rewards to anon, authenticated;
grant select on table public.reward_redemptions to authenticated;

drop policy if exists rewards_read_active on public.rewards;
create policy rewards_read_active
    on public.rewards for select to anon, authenticated
    using (is_active = true and (stock is null or stock > 0));

drop policy if exists reward_redemptions_select_own on public.reward_redemptions;
create policy reward_redemptions_select_own
    on public.reward_redemptions for select to authenticated
    using ((select auth.uid()) = user_id);

-- Keep updated_at database-controlled.
drop trigger if exists trg_pilahkita_rewards_updated_at on public.rewards;
create trigger trg_pilahkita_rewards_updated_at
before update on public.rewards
for each row execute function public.pilahkita_set_updated_at();

drop trigger if exists trg_pilahkita_redemptions_updated_at on public.reward_redemptions;
create trigger trg_pilahkita_redemptions_updated_at
before update on public.reward_redemptions
for each row execute function public.pilahkita_set_updated_at();

-- 3. Atomic redemption RPC. This is the only client-callable path that
--    creates a redemption and debits EcoPoints.
create or replace function public.redeem_reward(p_reward_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $function$
declare
    v_user_id uuid;
    v_reward public.rewards%rowtype;
    v_balance integer;
    v_redemption_id uuid;
    v_new_balance integer;
begin
    v_user_id := auth.uid();
    if v_user_id is null then
        raise exception 'AUTH_REQUIRED';
    end if;

    -- Serialize redemptions per user to prevent double-spending the same balance.
    perform pg_advisory_xact_lock(hashtextextended(v_user_id::text, 0));

    select *
      into v_reward
      from public.rewards
     where id = p_reward_id
       and is_active = true
     for update;

    if not found then
        raise exception 'REWARD_NOT_AVAILABLE';
    end if;

    if v_reward.stock is not null and v_reward.stock < 1 then
        raise exception 'REWARD_OUT_OF_STOCK';
    end if;

    select coalesce(sum(points_delta), 0)::integer
      into v_balance
      from public.eco_points_transactions
     where user_id = v_user_id;

    if v_balance < v_reward.points_cost then
        raise exception 'INSUFFICIENT_POINTS';
    end if;

    if v_reward.stock is not null then
        update public.rewards
           set stock = stock - 1
         where id = v_reward.id;
    end if;

    insert into public.reward_redemptions (
        user_id, reward_id, points_spent, status
    )
    values (
        v_user_id, v_reward.id, v_reward.points_cost, 'pending'
    )
    returning id into v_redemption_id;

    insert into public.eco_points_transactions (
        user_id, transaction_type, points_delta, description
    )
    values (
        v_user_id,
        'redeemed',
        -v_reward.points_cost,
        'Penukaran reward: ' || v_reward.title
    );

    insert into public.notifications (
        user_id, title, message, notification_type
    )
    values (
        v_user_id,
        'Penukaran reward diterima',
        'Permintaan penukaran ' || v_reward.title || ' sedang menunggu proses.',
        'reward'
    );

    select coalesce(sum(points_delta), 0)::integer
      into v_new_balance
      from public.eco_points_transactions
     where user_id = v_user_id;

    return jsonb_build_object(
        'redemption_id', v_redemption_id,
        'points_balance', v_new_balance
    );
end;
$function$;

revoke all on function public.redeem_reward(uuid) from public, anon;
grant execute on function public.redeem_reward(uuid) to authenticated;

-- 3b. Refund a redemption if an operator rejects/cancels it.
--     The client cannot update redemption status; this trigger is intended
--     for a trusted admin/backend status update.
create or replace function public.pilahkita_refund_rejected_redemption()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $function$
begin
    if new.status in ('rejected', 'cancelled')
       and old.status not in ('rejected', 'cancelled') then
        perform pg_advisory_xact_lock(hashtextextended(new.user_id::text, 0));

        insert into public.eco_points_transactions (
            user_id, transaction_type, points_delta, description
        )
        values (
            new.user_id,
            'adjustment',
            new.points_spent,
            'Pengembalian poin untuk penukaran reward yang dibatalkan/ditolak'
        );

        update public.rewards
           set stock = stock + 1
         where id = new.reward_id
           and stock is not null;

        insert into public.notifications (
            user_id, title, message, notification_type
        )
        values (
            new.user_id,
            'Poin dikembalikan',
            'Poin penukaran reward telah dikembalikan ke saldo akunmu.',
            'reward'
        );
    end if;
    return new;
end;
$function$;

revoke all on function public.pilahkita_refund_rejected_redemption() from public, anon, authenticated;
drop trigger if exists trg_pilahkita_refund_rejected_redemption on public.reward_redemptions;
create trigger trg_pilahkita_refund_rejected_redemption
after update of status on public.reward_redemptions
for each row execute function public.pilahkita_refund_rejected_redemption();

-- 4. Aggregated administrative report by month, waste category, and city/region.
--    This view is not exposed to ordinary authenticated app users.
create or replace view public.admin_collection_reports
with (security_invoker = true)
as
select
    date_trunc('month', coalesce(cr.updated_at, cr.created_at))::date as report_month,
    coalesce(wc.category, 'Lainnya') as waste_category,
    coalesce(cp.city, 'Tidak diketahui') as region,
    count(distinct cr.id)::integer as completed_requests,
    coalesce(sum(ri.verified_weight_kg), 0)::numeric(14,3) as verified_weight_kg,
    coalesce(sum(ri.points_awarded), 0)::bigint as points_awarded
from public.collection_requests cr
left join public.request_items ri on ri.request_id = cr.id
left join public.waste_catalog wc on wc.id = ri.waste_id
left join public.collection_points cp on cp.id = cr.collection_point_id
where cr.status = 'completed'
group by
    date_trunc('month', coalesce(cr.updated_at, cr.created_at))::date,
    coalesce(wc.category, 'Lainnya'),
    coalesce(cp.city, 'Tidak diketahui');

revoke all on public.admin_collection_reports from anon, authenticated;
grant select on public.admin_collection_reports to service_role;

commit;

-- ============================================================
-- OPTIONAL ADMIN SETUP
-- Insert actual reward inventory only after availability,
-- redemption terms, and fulfillment arrangements are confirmed.
--
-- Example:
-- insert into public.rewards
--   (slug, title, description, category, points_cost, stock, terms, is_active)
-- values
--   ('reusable-bag', 'Tas belanja guna ulang',
--    'Tas belanja pakai ulang.', 'Produk ramah lingkungan',
--    500, 20, 'Pengambilan mengikuti ketentuan mitra.', true)
-- on conflict (slug) do nothing;
--
-- Verify:
-- select * from public.rewards order by points_cost;
-- select * from public.reward_redemptions order by created_at desc;
-- select * from public.admin_collection_reports
-- order by report_month desc, region, waste_category;
-- ============================================================
