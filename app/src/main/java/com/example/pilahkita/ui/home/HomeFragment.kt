package com.example.pilahkita.ui.home

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.pilahkita.R
import com.example.pilahkita.databinding.FragmentHomeBinding
import com.example.pilahkita.ui.main.MainActivity
import com.example.pilahkita.ui.main.MainViewModel
import com.google.android.material.chip.Chip
import java.util.Calendar
import java.util.Locale

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = requireNotNull(_binding)
    private lateinit var viewModel: MainViewModel

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]
        val emailName = viewModel.userEmail().substringBefore('@').replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("id", "ID")) else it.toString() }
        binding.tvUserName.text = emailName.ifBlank { "Sahabat PilahKita!" }
        binding.tvGreeting.text = greeting()

        binding.cardEcoPoints.setOnClickListener { (activity as? MainActivity)?.openRewards() }
        binding.tilePilah.setOnClickListener { (activity as? MainActivity)?.selectTab(R.id.nav_pilah) }
        binding.tileSetor.setOnClickListener { (activity as? MainActivity)?.selectTab(R.id.nav_setor) }
        binding.tileActivity.setOnClickListener { (activity as? MainActivity)?.selectTab(R.id.nav_activity) }
        binding.tileSaved.setOnClickListener { (activity as? MainActivity)?.openSavedGuides() }
        binding.btnFindPartner.setOnClickListener { (activity as? MainActivity)?.selectTab(R.id.nav_setor) }
        binding.tvSeeAllWaste.setOnClickListener { (activity as? MainActivity)?.selectTab(R.id.nav_pilah) }
        showCategoryChips(listOf("Plastik", "Kertas", "Logam", "Organik", "Kaca"))
        observeDashboard()
        viewModel.loadDashboard()
    }

    private fun observeDashboard() {
        viewModel.profile.observe(viewLifecycleOwner) { profile ->
            profile?.fullName?.takeIf { it.isNotBlank() }?.let { binding.tvUserName.text = it.substringBefore(' ') }
        }
        viewModel.ecoPoints.observe(viewLifecycleOwner) { points ->
            binding.tvEcoPoints.text = String.format(Locale("id", "ID"), "%,d", points)
        }
        viewModel.verifiedWeightKg.observe(viewLifecycleOwner) { weight ->
            binding.tvWasteWeight.text = String.format(Locale("id", "ID"), "%.1f kg", weight)
        }
        viewModel.requests.observe(viewLifecycleOwner) { requests ->
            val list = requests.orEmpty()
            binding.tvActiveRequests.text = list.count { it.status.orEmpty() in ACTIVE_STATUSES }.toString()
            val recent = list.firstOrNull()
            binding.tvRecentActivity.text = if (recent == null) {
                "Belum ada aktivitas. Mulai setor sampah pertamamu!"
            } else {
                val type = if (recent.serviceType == "pickup") "Penjemputan sampah" else "Setor ke mitra"
                val status = recent.status.orEmpty().replace('_', ' ').replaceFirstChar { it.titlecase(Locale("id", "ID")) }
                "$type · $status"
            }
        }
        viewModel.wasteCatalog.observe(viewLifecycleOwner) { guides ->
            val categories = guides.mapNotNull { it.category?.takeIf { category -> category.isNotBlank() } }.distinct().take(8)
            showCategoryChips(categories.ifEmpty { listOf("Plastik", "Kertas", "Logam", "Organik", "Kaca") })
        }
    }

    private fun greeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..10 -> "Selamat pagi,"
            in 11..14 -> "Selamat siang,"
            in 15..18 -> "Selamat sore,"
            else -> "Selamat malam,"
        }
    }

    private fun showCategoryChips(categories: List<String>) {
        binding.chipWasteCategories.removeAllViews()
        categories.forEach { category ->
            val chip = Chip(requireContext()).apply {
                text = category
                isCheckable = false
                isClickable = true
                setEnsureMinTouchTargetSize(false)
                chipMinHeight = resources.displayMetrics.density * 32f
                chipCornerRadius = resources.displayMetrics.density * 18f
                chipStrokeWidth = 0f
                chipBackgroundColor = ColorStateList.valueOf(requireContext().getColor(R.color.dash_chip_unselected))
                setTextColor(requireContext().getColor(R.color.dash_chip_text))
                textSize = 11f
                setOnClickListener { (activity as? MainActivity)?.selectTab(R.id.nav_pilah, category) }
            }
            binding.chipWasteCategories.addView(chip)
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private val ACTIVE_STATUSES = setOf("pending", "confirmed", "scheduled", "in_progress")
    }
}
