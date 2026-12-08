-- Optional starter catalog for PilahKita Phase 03.
-- Safe to run more than once: each starter row is inserted only when its name is absent.

insert into public.waste_catalog
    (name, category, description, sorting_instructions, recycling_info, is_active)
select v.name, v.category, v.description, v.sorting_instructions, v.recycling_info, true
from (values
    ('Botol plastik', 'Plastik', 'Botol PET kosong dapat dikumpulkan untuk didaur ulang.', 'Kosongkan isi botol, bilas, keringkan, lalu pipihkan. Pisahkan tutup dan label bila diminta mitra.', 'PET dapat diproses menjadi serat tekstil dan bahan daur ulang lainnya.'),
    ('Kemasan plastik', 'Plastik', 'Kemasan fleksibel perlu dipisahkan sesuai ketentuan mitra.', 'Bersihkan sisa isi dan keringkan. Pastikan mitra menerima jenis kemasan tersebut.', 'Sebagian kemasan fleksibel memerlukan fasilitas pengolahan khusus.'),
    ('Kardus dan kertas', 'Kertas', 'Kardus dan kertas bersih dapat diproses kembali.', 'Pastikan tidak basah atau berminyak. Lipat kardus dan ikat agar mudah ditangani.', 'Serat kertas dapat digunakan kembali menjadi kertas daur ulang.'),
    ('Kaleng minuman', 'Logam', 'Kaleng aluminium dan besi dapat didaur ulang.', 'Kosongkan, bilas, keringkan, lalu kumpulkan secara terpisah.', 'Logam dapat dilebur dan dibentuk menjadi bahan baku baru.'),
    ('Sisa makanan', 'Organik', 'Sisa buah dan sayur dapat dimanfaatkan sebagai bahan kompos.', 'Pisahkan dari plastik, logam, dan material anorganik lainnya.', 'Sampah organik dapat dikomposkan untuk membantu memperbaiki kualitas tanah.'),
    ('Botol kaca', 'Kaca', 'Botol kaca perlu dipisahkan dan ditangani dengan hati-hati.', 'Pisahkan dari material lain. Bungkus pecahan kaca dengan aman sebelum disetor.', 'Kaca dapat diproses kembali menjadi kemasan atau bahan konstruksi.')
) as v(name, category, description, sorting_instructions, recycling_info)
where not exists (
    select 1 from public.waste_catalog w where lower(w.name) = lower(v.name)
);
