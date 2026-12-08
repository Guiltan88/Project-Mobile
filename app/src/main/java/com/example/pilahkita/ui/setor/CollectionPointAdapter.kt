package com.example.pilahkita.ui.setor

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.pilahkita.data.remote.model.CollectionPointDto
import com.example.pilahkita.databinding.ItemCollectionPointBinding

class CollectionPointAdapter(
    private val onClick: (CollectionPointDto) -> Unit
) : RecyclerView.Adapter<CollectionPointAdapter.PointViewHolder>() {
    private val items = mutableListOf<CollectionPointDto>()

    fun submitItems(data: List<CollectionPointDto>) {
        items.clear()
        items.addAll(data)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PointViewHolder {
        val binding = ItemCollectionPointBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return PointViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PointViewHolder, position: Int) = holder.bind(items[position])
    override fun getItemCount(): Int = items.size

    inner class PointViewHolder(private val binding: ItemCollectionPointBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CollectionPointDto) {
            binding.tvPointName.text = item.name ?: "Mitra pengumpulan"
            binding.tvPointAddress.text = listOfNotNull(item.address, item.city).joinToString(", ")
            binding.tvPointMaterials.text = item.acceptedMaterials.takeIf { it.isNotEmpty() }?.joinToString(" · ")
                ?: "Informasi material belum tersedia"
            binding.root.setOnClickListener { onClick(item) }
        }
    }
}
