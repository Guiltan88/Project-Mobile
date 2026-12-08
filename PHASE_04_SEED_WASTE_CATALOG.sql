-- PILAHKITA PHASE 04 — WASTE CATALOG STARTER DATA
-- Run this in Supabase SQL Editor after PilahKita_Supabase_Setup.sql.
-- Safe to run repeatedly: existing rows with the same name are not duplicated.
-- This script only inserts waste guide content; it does not create partners.

insert into public.waste_catalog
    (name, category, description, sorting_instructions, recycling_info, is_active)
select v.name, v.category, v.description, v.sorting_instructions, v.recycling_info, true
from (values
    ('Botol plastik PET', 'Plastik', 'Botol minuman PET kosong dapat dikumpulkan sebagai material daur ulang.', 'Kosongkan isi botol. Bilas bila kotor, keringkan, lalu pipihkan. Pisahkan tutup dan label jika diminta oleh mitra.', 'PET dapat diolah menjadi serat tekstil, lembaran, dan produk plastik daur ulang. Pastikan mitra tujuan menerima PET.'),
    ('Gelas plastik', 'Plastik', 'Gelas plastik sekali pakai perlu dipastikan jenis dan kondisinya sebelum dikumpulkan.', 'Kosongkan sisa minuman, bilas, keringkan, dan pisahkan dari sedotan serta sisa makanan.', 'Sebagian gelas plastik dapat didaur ulang sesuai jenis resin dan fasilitas pengolah yang tersedia.'),
    ('Kantong plastik', 'Plastik', 'Kantong plastik tipis sering memerlukan jalur pengumpulan khusus.', 'Bersihkan dari sisa isi, pastikan kering, lalu kumpulkan terpisah. Tanyakan penerimaan kepada mitra sebelum disetor.', 'Kantong plastik tertentu dapat diproses menjadi bahan plastik daur ulang jika tersedia fasilitas yang sesuai.'),
    ('Kemasan sachet', 'Plastik', 'Kemasan sachet umumnya merupakan kemasan multilapis sehingga tidak selalu diterima bank sampah.', 'Kosongkan dan bersihkan sisa produk. Keringkan dan pisahkan dari plastik bernilai daur ulang umum.', 'Pengolahan sachet memerlukan fasilitas atau program khusus. Periksa ketentuan mitra terlebih dahulu.'),
    ('Kardus bekas', 'Kertas', 'Kardus bersih dan kering dapat dikumpulkan untuk didaur ulang.', 'Lepaskan isi dan bahan pengikat yang tidak diperlukan. Pastikan kardus tidak basah atau berminyak, kemudian lipat agar ringkas.', 'Serat kardus dapat diolah kembali menjadi kertas atau karton baru.'),
    ('Kertas HVS', 'Kertas', 'Kertas tulis dan cetak dapat didaur ulang jika bersih dan tidak terkontaminasi.', 'Pisahkan dari tisu, kertas berminyak, dan sampah makanan. Susun atau ikat agar mudah ditimbang.', 'Serat kertas dapat digunakan kembali sebagai bahan baku kertas daur ulang.'),
    ('Koran dan majalah', 'Kertas', 'Koran dan majalah bekas dapat dikumpulkan dalam keadaan kering.', 'Lepaskan plastik pembungkus. Jaga agar kertas tidak basah dan ikat dalam tumpukan rapi.', 'Kertas koran dapat diproses kembali menjadi produk kertas sesuai kualitas seratnya.'),
    ('Kaleng minuman', 'Logam', 'Kaleng aluminium dapat didaur ulang berulang kali melalui fasilitas pengolahan logam.', 'Kosongkan, bilas, dan keringkan. Pipihkan dengan aman jika memungkinkan, tanpa membuat tepi tajam terbuka.', 'Aluminium dapat dilebur dan digunakan kembali sebagai bahan baku produk logam.'),
    ('Kaleng makanan', 'Logam', 'Kaleng makanan berbahan baja atau aluminium perlu dipisahkan dari sisa makanan.', 'Kosongkan, bilas, keringkan, dan pastikan tidak ada sisa makanan. Hati-hati terhadap bagian tepi yang tajam.', 'Logam dapat dipilah dan dilebur untuk menjadi bahan baku baru.'),
    ('Botol kaca', 'Kaca', 'Botol kaca dapat digunakan kembali atau didaur ulang jika dikumpulkan dengan aman.', 'Kosongkan dan bilas botol. Pisahkan berdasarkan warna bila diminta mitra. Jangan masukkan pecahan kaca tanpa pembungkus yang aman.', 'Kaca dapat dilebur dan dibentuk kembali menjadi produk kaca.'),
    ('Sisa sayur dan buah', 'Organik', 'Sisa sayur dan buah dapat diolah melalui pengomposan.', 'Pisahkan dari plastik, logam, minyak, dan bahan non-organik. Tiriskan cairan berlebih sebelum dimasukkan ke wadah organik.', 'Material organik dapat diolah menjadi kompos untuk membantu memperbaiki kualitas tanah.'),
    ('Daun kering', 'Organik', 'Daun kering dan potongan tanaman dapat dimanfaatkan sebagai bahan kompos.', 'Pisahkan dari sampah anorganik. Cacah daun berukuran besar agar lebih mudah terurai.', 'Daun kering dapat menjadi bahan kompos atau mulsa tanaman.'),
    ('Minyak jelantah', 'Minyak Jelantah', 'Minyak goreng bekas tidak boleh dibuang langsung ke saluran air atau tanah.', 'Dinginkan minyak sepenuhnya. Saring sisa makanan, masukkan ke botol atau jeriken tertutup, dan jangan mencampurnya dengan air.', 'Minyak jelantah dapat dimanfaatkan oleh pengolah khusus. Pastikan diserahkan kepada pengumpul yang sesuai.'),
    ('Baterai bekas', 'Elektronik', 'Baterai bekas memerlukan penanganan terpisah dan tidak boleh dicampur dengan sampah rumah tangga biasa.', 'Jangan dibongkar atau dibakar. Simpan di tempat kering, lindungi terminal baterai dari kontak dengan benda logam, dan serahkan ke fasilitas pengumpulan yang menerima baterai bekas.', 'Komponen baterai dapat diproses melalui fasilitas pengelolaan limbah khusus.'),
    ('Kabel dan charger rusak', 'Elektronik', 'Kabel, adaptor, dan charger yang tidak terpakai termasuk limbah elektronik kecil.', 'Pisahkan dari sampah umum. Jangan dibakar atau dibongkar sendiri. Simpan kering dan cari fasilitas pengumpulan limbah elektronik.', 'Sebagian komponen logam dan plastik dapat dipulihkan melalui pengolahan limbah elektronik yang sesuai.'),
    ('Lampu LED bekas', 'Elektronik', 'Lampu LED bekas termasuk limbah elektronik dan sebaiknya dikumpulkan terpisah.', 'Jangan dihancurkan. Simpan dalam kemasan agar tidak pecah dan serahkan ke titik pengumpulan limbah elektronik yang menerima lampu.', 'Komponen lampu dapat diproses melalui fasilitas limbah elektronik.')
) as v(name, category, description, sorting_instructions, recycling_info)
where not exists (
    select 1
    from public.waste_catalog w
    where lower(w.name) = lower(v.name)
);
