package com.example.pilahkita.ui.pilah

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.pilahkita.R
import com.example.pilahkita.data.remote.model.WasteGuideDto
import com.example.pilahkita.databinding.ItemWasteGuideBinding

data class WasteGuideUi(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val sortingInstructions: String,
    val recyclingInfo: String,
    val imageUrl: String? = null
) {
    val iconRes: Int
        get() = when (category.lowercase()) {
            "kertas" -> R.drawable.ic_waste_paper
            "logam" -> R.drawable.ic_waste_metal
            "kaca" -> R.drawable.ic_waste_glass
            "organik" -> R.drawable.ic_waste_organic
            "elektronik" -> R.drawable.ic_waste_electronic
            "minyak jelantah", "cair" -> R.drawable.ic_waste_oil
            else -> R.drawable.ic_waste_plastic
        }

    companion object {
        fun from(dto: WasteGuideDto): WasteGuideUi = WasteGuideUi(
            id = dto.id ?: "guide-${dto.name.orEmpty().lowercase().replace(' ', '-')}",
            name = dto.name.orEmpty().ifBlank { "Panduan sampah" },
            category = dto.category.orEmpty().ifBlank { "Lainnya" },
            description = dto.description.orEmpty(),
            sortingInstructions = dto.sortingInstructions.orEmpty(),
            recyclingInfo = dto.recyclingInfo.orEmpty(),
            imageUrl = dto.imageUrl
        )

        fun demoGuides(): List<WasteGuideUi> = listOf(
            WasteGuideUi("demo-plastic-bottle", "Botol plastik PET", "Plastik", "Botol minuman PET kosong dapat dikumpulkan sebagai material daur ulang.", "Kosongkan isi botol, bilas bila kotor, keringkan, lalu pipihkan. Pisahkan tutup dan label jika diminta mitra.", "PET dapat diolah menjadi serat tekstil dan produk daur ulang."),
            WasteGuideUi("demo-plastic-cup", "Gelas plastik", "Plastik", "Gelas plastik perlu dipastikan jenis dan kondisinya sebelum dikumpulkan.", "Kosongkan sisa minuman, bilas, keringkan, dan pisahkan dari sedotan serta sisa makanan.", "Sebagian gelas plastik dapat didaur ulang sesuai jenis resin dan fasilitas pengolah."),
            WasteGuideUi("demo-plastic-bag", "Kantong plastik", "Plastik", "Kantong plastik tipis sering memerlukan jalur pengumpulan khusus.", "Bersihkan, keringkan, kumpulkan terpisah, dan tanyakan penerimaan kepada mitra.", "Kantong plastik tertentu dapat diproses di fasilitas yang sesuai."),
            WasteGuideUi("demo-plastic-sachet", "Kemasan sachet", "Plastik", "Kemasan sachet umumnya multilapis dan tidak selalu diterima bank sampah.", "Kosongkan, bersihkan, keringkan, dan pisahkan dari plastik umum.", "Pengolahan sachet memerlukan fasilitas atau program khusus."),
            WasteGuideUi("demo-paper-cardboard", "Kardus bekas", "Kertas", "Kardus bersih dan kering dapat dikumpulkan untuk didaur ulang.", "Pastikan tidak basah atau berminyak, lalu lipat agar ringkas.", "Serat kardus dapat diolah kembali menjadi kertas atau karton."),
            WasteGuideUi("demo-paper-hvs", "Kertas HVS", "Kertas", "Kertas tulis dan cetak dapat didaur ulang jika bersih.", "Pisahkan dari tisu, kertas berminyak, dan sampah makanan. Susun atau ikat.", "Serat kertas dapat digunakan kembali sebagai bahan baku kertas."),
            WasteGuideUi("demo-paper-news", "Koran dan majalah", "Kertas", "Koran dan majalah bekas dapat dikumpulkan dalam keadaan kering.", "Lepaskan plastik pembungkus dan ikat dalam tumpukan rapi.", "Kertas koran dapat diproses menjadi produk kertas baru."),
            WasteGuideUi("demo-metal-can", "Kaleng minuman", "Logam", "Kaleng aluminium dapat didaur ulang melalui fasilitas pengolahan logam.", "Kosongkan, bilas, keringkan, dan pipihkan dengan aman.", "Aluminium dapat dilebur dan digunakan kembali."),
            WasteGuideUi("demo-metal-food-can", "Kaleng makanan", "Logam", "Kaleng makanan perlu dipisahkan dari sisa makanan.", "Kosongkan, bilas, keringkan, dan hati-hati terhadap tepi tajam.", "Logam dapat dilebur untuk menjadi bahan baku baru."),
            WasteGuideUi("demo-glass-bottle", "Botol kaca", "Kaca", "Botol kaca dapat digunakan kembali atau didaur ulang jika aman.", "Kosongkan, bilas, dan pisahkan berdasarkan warna bila diminta. Bungkus pecahan kaca.", "Kaca dapat dilebur dan dibentuk kembali."),
            WasteGuideUi("demo-organic-food", "Sisa sayur dan buah", "Organik", "Sisa sayur dan buah dapat diolah melalui pengomposan.", "Pisahkan dari material anorganik dan tiriskan cairan berlebih.", "Material organik dapat diolah menjadi kompos."),
            WasteGuideUi("demo-organic-leaves", "Daun kering", "Organik", "Daun kering dan potongan tanaman dapat dimanfaatkan sebagai bahan kompos.", "Pisahkan dari sampah anorganik dan cacah daun berukuran besar.", "Daun kering dapat menjadi kompos atau mulsa."),
            WasteGuideUi("demo-used-oil", "Minyak jelantah", "Minyak Jelantah", "Minyak goreng bekas tidak boleh dibuang ke saluran air atau tanah.", "Dinginkan, saring sisa makanan, simpan dalam wadah tertutup, dan jangan campur air.", "Serahkan kepada pengumpul atau pengolah khusus."),
            WasteGuideUi("demo-battery", "Baterai bekas", "Elektronik", "Baterai bekas perlu ditangani terpisah dari sampah rumah tangga biasa.", "Jangan dibongkar atau dibakar. Simpan kering dan lindungi terminal dari kontak logam.", "Serahkan ke fasilitas pengumpulan limbah khusus."),
            WasteGuideUi("demo-electronic-cable", "Kabel dan charger rusak", "Elektronik", "Kabel dan charger tidak terpakai termasuk limbah elektronik kecil.", "Jangan dibakar atau dibongkar sendiri. Simpan kering dan cari fasilitas pengumpulan e-waste.", "Sebagian komponen dapat dipulihkan melalui pengolahan khusus."),
            WasteGuideUi("demo-led-lamp", "Lampu LED bekas", "Elektronik", "Lampu LED bekas termasuk limbah elektronik.", "Jangan dihancurkan. Simpan dalam kemasan dan serahkan ke titik pengumpulan yang menerima lampu.", "Komponen lampu dapat diproses melalui fasilitas limbah elektronik.")
        )
    }
}

class WasteGuideAdapter(
    private val onGuideClick: (WasteGuideUi) -> Unit,
    private val onSaveClick: (WasteGuideUi) -> Unit
) : RecyclerView.Adapter<WasteGuideAdapter.GuideViewHolder>() {

    private val items = mutableListOf<WasteGuideUi>()
    private val savedIds = mutableSetOf<String>()

    fun submitItems(data: List<WasteGuideUi>, saved: Set<String> = savedIds) {
        items.clear()
        items.addAll(data)
        savedIds.clear()
        savedIds.addAll(saved)
        notifyDataSetChanged()
    }

    fun setSavedIds(ids: Set<String>) {
        savedIds.clear()
        savedIds.addAll(ids)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GuideViewHolder {
        val binding = ItemWasteGuideBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return GuideViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GuideViewHolder, position: Int) = holder.bind(items[position])
    override fun getItemCount(): Int = items.size

    inner class GuideViewHolder(private val binding: ItemWasteGuideBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: WasteGuideUi) {
            binding.imgWasteIcon.setImageResource(item.iconRes)
            binding.tvWasteName.text = item.name
            binding.tvWasteCategory.text = item.category
            binding.tvWasteDescription.text = item.description.ifBlank { "Ketuk untuk melihat panduan pemilahan." }
            val saved = item.id in savedIds
            binding.btnSaveWaste.setImageResource(if (saved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark_outline)
            binding.btnSaveWaste.contentDescription = if (saved) "Hapus dari panduan tersimpan" else "Simpan panduan"
            binding.btnSaveWaste.setOnClickListener { onSaveClick(item) }
            binding.root.setOnClickListener { onGuideClick(item) }
        }
    }
}
