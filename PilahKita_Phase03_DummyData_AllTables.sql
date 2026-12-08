-- ============================================================
-- PILAHKITA DUMMY DATA SEED
-- Mengisi data contoh agar aplikasi tidak kosong saat demo.
-- Jalankan setelah PilahKita_Supabase_Setup.sql.
--
-- Catatan:
-- - Data user-scoped mengambil user terbaru dari auth.users.
-- - Jika belum ada user auth, buat akun dulu dari aplikasi.
-- ============================================================

-- 1) referensi katalog sampah
insert into public.waste_catalog (name, category, description, sorting_instructions, recycling_info, is_active)
values
('Botol Plastik PET','Plastik','Bilaskan dan keringkan sebelum disetor.','Kosongkan isi, bilas, lalu pipihkan.','Umum diterima bank sampah dan mitra daur ulang.', true),
('Kardus Bekas','Kertas','Lipat rapi agar tidak memakan tempat.','Jauhkan dari minyak atau makanan.','Dapat dijual per kilogram.', true),
('Kaleng Minuman','Logam','Bersihkan bagian dalam kaleng.','Penyokkan agar ringkas.','Bernilai cukup baik saat disetor.', true),
('Sisa Sayur & Buah','Organik','Pisahkan dari sampah kering.','Simpan pada wadah tertutup.','Cocok untuk kompos rumah tangga.', true),
('Botol Kaca','Kaca','Jangan campur dengan pecahan tajam terbuka.','Bungkus pecahan sebelum disetor.','Bisa dilebur dan diproses ulang.', true),
('Minyak Jelantah','Cair','Simpan di botol tertutup.','Pastikan dingin sebelum dipindahkan.','Bisa dimanfaatkan untuk biodiesel pada mitra tertentu.', true)
on conflict do nothing;

-- 2) mitra / collection points
insert into public.collection_points (external_id, name, address, city, latitude, longitude, phone, opening_hours, accepted_materials, is_active)
values
('PK-MITRA-001','Bank Sampah Hijau Mandiri','Jl. Arifin Ahmad No. 21','Pekanbaru',0.4816,101.4450,'0812-3456-7788','08.00 - 16.00',array['Plastik','Kertas','Logam','Kaca'], true),
('PK-MITRA-002','Rumah Daur Ulang Cendana','Jl. Cendana No. 7','Pekanbaru',0.5073,101.4478,'0821-9988-1100','09.00 - 17.00',array['Plastik','Minyak Jelantah','Elektronik Kecil'], true),
('PK-MITRA-003','TPS3R Bersih Sejahtera','Jl. Soekarno Hatta KM 8','Pekanbaru',0.4638,101.4094,'0852-7700-1122','07.30 - 15.30',array['Organik','Kertas','Kaca'], true)
on conflict (external_id) do nothing;

-- 3) educational contents
insert into public.educational_contents (title, category, summary, content_body, read_time_minutes, is_published, published_at)
values
('Cara memilah sampah rumah tangga','Edukasi','Panduan ringkas memilah sampah dari rumah.','Pisahkan organik, anorganik, dan residu agar pengelolaan lebih efisien.',4,true,now()),
('Tips menyimpan minyak jelantah','Edukasi','Aman menyimpan jelantah sebelum disetor.','Gunakan botol tertutup dan pastikan minyak telah dingin.',3,true,now()),
('Kenapa botol plastik perlu dibilas?','Edukasi','Alasan kualitas material daur ulang harus dijaga.','Residu makanan dapat menurunkan kualitas hasil daur ulang.',3,true,now())
on conflict do nothing;

-- 4) data user terbaru
with me as (
    select id from auth.users order by created_at desc limit 1
),
upsert_profile as (
    insert into public.profiles (id, full_name, phone, address)
    select id, 'Gams', '084184619507', 'Jl. Hijau Lestari No. 12, Pekanbaru' from me
    on conflict (id) do update set
        full_name = excluded.full_name,
        phone = excluded.phone,
        address = excluded.address
    returning id
),
point_a as (
    select id from public.collection_points where external_id = 'PK-MITRA-001'
),
point_b as (
    select id from public.collection_points where external_id = 'PK-MITRA-002'
),
point_c as (
    select id from public.collection_points where external_id = 'PK-MITRA-003'
),
req_insert as (
    insert into public.collection_requests (user_id, collection_point_id, service_type, scheduled_at, address, notes, status)
    select me.id, point_a.id, 'pickup', now() + interval '1 day', 'Jl. Hijau Lestari No. 12, Pekanbaru', '2 kantong plastik dan 1 kardus besar.', 'in_progress' from me, point_a
    union all
    select me.id, point_b.id, 'dropoff', now() - interval '3 day', 'Bank Sampah Hijau Mandiri', 'Botol kaca dan kaleng minuman.', 'completed' from me, point_b
    union all
    select me.id, point_c.id, 'pickup', now() - interval '5 day', 'Jl. Cempaka No. 5, Pekanbaru', 'Minyak jelantah 2 liter.', 'pending' from me, point_c
    returning id, user_id, collection_point_id, status
),
req_items as (
    insert into public.request_items (request_id, waste_id, material_name, quantity, unit, estimated_weight_kg, verified_weight_kg, points_awarded, notes)
    select r.id, w.id, 'Botol Plastik PET', 12, 'item', 2.5, 2.3, 35, 'Botol minuman kemasan' from req_insert r cross join lateral (select id from public.waste_catalog where name='Botol Plastik PET' limit 1) w where r.status='in_progress'
    union all
    select r.id, w.id, 'Kardus Bekas', 4, 'lembar', 4.0, 3.8, 50, 'Kardus belanja online' from req_insert r cross join lateral (select id from public.waste_catalog where name='Kardus Bekas' limit 1) w where r.status='completed'
    union all
    select r.id, w.id, 'Minyak Jelantah', 2, 'liter', 1.8, null, 0, 'Dalam botol tertutup' from req_insert r cross join lateral (select id from public.waste_catalog where name='Minyak Jelantah' limit 1) w where r.status='pending'
    returning request_id
),
points_insert as (
    insert into public.eco_points_transactions (user_id, request_id, transaction_type, points_delta, description)
    select me.id, r.id, 'earned', 120, 'Poin dari setor sampah terverifikasi' from me join req_insert r on r.status='completed'
    union all
    select me.id, r.id, 'adjustment', 40, 'Bonus partisipasi minggu hijau' from me join req_insert r on r.status='in_progress'
    returning id
),
fav_insert as (
    insert into public.favorites (user_id, waste_id)
    select me.id, w.id from me join public.waste_catalog w on w.name in ('Botol Plastik PET','Kardus Bekas')
    on conflict do nothing
    returning id
),
notif_insert as (
    insert into public.notifications (user_id, title, message, notification_type, is_read)
    select me.id, 'Jadwal penjemputan diproses', 'Mitra sedang menyiapkan penjemputan untuk permintaan terakhirmu.', 'request', false from me
    union all
    select me.id, 'EcoPoints bertambah', 'Kamu mendapatkan 120 poin dari setor sampah terverifikasi.', 'points', true from me
    returning id
)
select 'dummy seed selesai' as status;
