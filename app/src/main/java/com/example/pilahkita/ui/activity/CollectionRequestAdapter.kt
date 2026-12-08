package com.example.pilahkita.ui.activity

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.pilahkita.R
import com.example.pilahkita.data.remote.model.CollectionRequestDto
import com.example.pilahkita.databinding.ItemCollectionRequestBinding
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date
import java.time.OffsetDateTime
import java.util.TimeZone

class CollectionRequestAdapter(
    private val onEdit: (CollectionRequestDto) -> Unit,
    private val onCancel: (CollectionRequestDto) -> Unit,
    private val onTrack: (CollectionRequestDto) -> Unit
) : RecyclerView.Adapter<CollectionRequestAdapter.RequestViewHolder>() {
    private val items = mutableListOf<CollectionRequestDto>()

    fun submitItems(data: List<CollectionRequestDto>) {
        items.clear()
        items.addAll(data)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RequestViewHolder {
        val binding = ItemCollectionRequestBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RequestViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RequestViewHolder, position: Int) = holder.bind(items[position])
    override fun getItemCount(): Int = items.size

    inner class RequestViewHolder(private val binding: ItemCollectionRequestBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CollectionRequestDto) {
            binding.tvRequestType.text = if (item.serviceType == "pickup") "Penjemputan sampah" else "Setor ke mitra"
            val status = item.status.orEmpty()
            binding.tvRequestStatus.text = when (status) {
                "pending" -> "Menunggu"
                "confirmed" -> "Dikonfirmasi"
                "scheduled" -> "Terjadwal"
                "in_progress" -> "Diproses"
                "completed" -> "Selesai"
                "cancelled" -> "Dibatalkan"
                "rejected" -> "Ditolak"
                else -> status.ifBlank { "Status belum tersedia" }
            }
            val (statusBackground, statusTextColor) = when (status) {
                "completed" -> R.drawable.bg_status_done to R.color.dash_status_done_text
                "cancelled", "rejected" -> R.drawable.bg_status_error to R.color.dash_status_error_text
                "pending" -> R.drawable.bg_status_waiting to R.color.dash_status_waiting_text
                else -> R.drawable.bg_status_done to R.color.dash_status_done_text
            }
            binding.tvRequestStatus.setBackgroundResource(statusBackground)
            binding.tvRequestStatus.setTextColor(binding.root.context.getColor(statusTextColor))
            binding.tvRequestAddress.text = item.address?.takeIf { it.isNotBlank() } ?: "Lokasi mitra dipilih melalui aplikasi"
            binding.tvRequestDate.text = formatDate(item.scheduledAt ?: item.createdAt)
            binding.btnTrackRequest.setOnClickListener { onTrack(item) }
            val canManage = status == "pending" && !item.id.isNullOrBlank()
            binding.layoutRequestActions.visibility = if (canManage) View.VISIBLE else View.GONE
            binding.btnEditRequest.setOnClickListener { onEdit(item) }
            binding.btnCancelRequest.setOnClickListener { onCancel(item) }
        }
    }

    private fun formatDate(value: String?): String {
        if (value.isNullOrBlank()) return "Jadwal belum ditentukan"
        return runCatching {
            val date = runCatching { Date.from(OffsetDateTime.parse(value).toInstant()) }.getOrElse {
                val normalized = value.substringBefore('.').removeSuffix("Z")
                val input = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
                input.parse(normalized) ?: throw it
            }
            SimpleDateFormat("EEE, dd MMM yyyy · HH:mm", Locale("id", "ID")).format(date)
        }.getOrDefault(value)
    }
}
