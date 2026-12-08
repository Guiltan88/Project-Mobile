package com.example.pilahkita.ui.pilah

import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pilahkita.R
import com.example.pilahkita.databinding.FragmentPilahBinding
import com.example.pilahkita.ui.main.MainActivity
import com.example.pilahkita.ui.main.MainViewModel
import com.google.android.material.chip.Chip
import java.util.Locale

class PilahFragment : Fragment() {
    private var _binding: FragmentPilahBinding? = null
    private val binding get() = requireNotNull(_binding)
    private lateinit var viewModel: MainViewModel
    private lateinit var adapter: WasteGuideAdapter
    private val savedIds = mutableSetOf<String>()
    private var allGuides: List<WasteGuideUi> = emptyList()
    private var selectedCategory = "Semua"
    private var savedOnly = false
    private var usingDemoData = false
    private var usingCachedData = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentPilahBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]
        savedOnly = arguments?.getBoolean(ARG_SAVED_ONLY) ?: false
        selectedCategory = arguments?.getString(ARG_CATEGORY)?.takeIf { it.isNotBlank() } ?: "Semua"

        adapter = WasteGuideAdapter(::showGuideDetail, ::toggleSaved)
        binding.rvWasteGuides.layoutManager = LinearLayoutManager(requireContext())
        binding.rvWasteGuides.adapter = adapter
        binding.tvSavedGuides.text = if (savedOnly) "Lihat semua" else "Tersimpan"

        binding.tvSavedGuides.setOnClickListener {
            savedOnly = !savedOnly
            binding.tvSavedGuides.text = if (savedOnly) "Lihat semua" else "Tersimpan"
            refreshList()
        }

        binding.tvRetryWasteCatalog.setOnClickListener {
            viewModel.loadWasteCatalog()
        }

        binding.etSearchWaste.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = refreshList()
            override fun afterTextChanged(s: Editable?) = Unit
        })

        loadSavedIds()

        viewModel.wasteCatalog.observe(viewLifecycleOwner) { remote ->
            val remoteRows = remote.map { WasteGuideUi.from(it) }
            val baseRows = if (remoteRows.isNotEmpty()) remoteRows else WasteGuideUi.demoGuides()
            viewModel.loadSavedWasteGuides { rows ->
                if (!isAdded || _binding == null) return@loadSavedWasteGuides
                val savedRows = rows.map {
                    WasteGuideUi(
                        id = it.id,
                        name = it.name,
                        category = it.category,
                        description = it.description.orEmpty(),
                        sortingInstructions = it.sortingInstructions.orEmpty(),
                        recyclingInfo = it.recyclingInfo.orEmpty(),
                        imageUrl = it.imageUrl
                    )
                }
                val merged = baseRows + savedRows.filterNot { saved -> baseRows.any { it.id == saved.id } }
                allGuides = merged.sortedBy { it.name.lowercase(Locale("id", "ID")) }
                buildCategoryChips()
                refreshList()
            }
        }

        viewModel.wasteCatalogIsFallback.observe(viewLifecycleOwner) { fallback ->
            usingDemoData = fallback == true && !usingCachedData
            updateCatalogSource()
        }
        viewModel.wasteCatalogIsCached.observe(viewLifecycleOwner) { cached ->
            usingCachedData = cached == true
            if (usingCachedData) usingDemoData = false
            updateCatalogSource()
        }

        viewModel.wasteCatalogLoading.observe(viewLifecycleOwner) { loading ->
            binding.progressWasteCatalog.visibility = if (loading == true && allGuides.isEmpty()) View.VISIBLE else View.GONE
            binding.tvRetryWasteCatalog.isEnabled = loading != true
            binding.tvRetryWasteCatalog.alpha = if (loading == true) 0.45f else 1f
        }

        viewModel.loadWasteCatalog()
    }

    private fun updateCatalogSource() {
        if (_binding == null) return
        binding.tvWasteSource.text = when {
            usingCachedData -> "Katalog tersimpan · dapat dibuka offline"
            usingDemoData -> "Panduan dasar offline · data contoh"
            else -> "Katalog dari PilahKita"
        }
        binding.tvRetryWasteCatalog.visibility = if (usingDemoData || usingCachedData) View.VISIBLE else View.GONE
    }

    private fun loadSavedIds() {
        viewModel.loadSavedWasteGuideIds { ids ->
            if (!isAdded || _binding == null) return@loadSavedWasteGuideIds
            savedIds.clear()
            savedIds.addAll(ids)
            adapter.setSavedIds(savedIds)
            refreshList()
        }
    }

    private fun buildCategoryChips() {
        if (_binding == null) return
        val priority = listOf("Plastik", "Kertas", "Logam", "Kaca", "Organik", "Elektronik", "Minyak Jelantah")
        val found = allGuides.map { it.category }.distinct()
        val categories = listOf("Semua") + found.sortedWith(
            compareBy<String> { category ->
                val index = priority.indexOfFirst { it.equals(category, true) }
                if (index < 0) priority.size else index
            }.thenBy { it.lowercase(Locale("id", "ID")) }
        )
        if (categories.none { it.equals(selectedCategory, ignoreCase = true) }) selectedCategory = "Semua"

        val counts = allGuides.groupingBy { it.category }.eachCount()
        binding.chipWasteFilter.removeAllViews()
        categories.forEach { category ->
            val count = if (category == "Semua") allGuides.size else counts[category] ?: 0
            val chip = Chip(requireContext()).apply {
                text = "$category  $count"
                isCheckable = true
                isChecked = category.equals(selectedCategory, ignoreCase = true)
                setEnsureMinTouchTargetSize(false)
                chipMinHeight = resources.displayMetrics.density * 34f
                chipCornerRadius = resources.displayMetrics.density * 18f
                chipStrokeWidth = 0f
                chipBackgroundColor = ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(
                        requireContext().getColor(R.color.dash_chip_selected),
                        requireContext().getColor(R.color.dash_chip_unselected)
                    )
                )
                setTextColor(ColorStateList(
                    arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(
                        requireContext().getColor(R.color.dash_chip_text_selected),
                        requireContext().getColor(R.color.dash_chip_text)
                    )
                ))
                textSize = 11f
                setOnClickListener {
                    selectedCategory = category
                    buildCategoryChips()
                    refreshList()
                }
            }
            binding.chipWasteFilter.addView(chip)
        }
    }

    private fun refreshList() {
        if (_binding == null) return
        val query = binding.etSearchWaste.text?.toString()?.trim().orEmpty()
        val normalizedQuery = query.lowercase(Locale("id", "ID"))
        val filtered = allGuides.filter { guide ->
            val categoryMatch = selectedCategory == "Semua" || guide.category.equals(selectedCategory, true)
            val savedMatch = !savedOnly || guide.id in savedIds
            val searchableText = listOf(
                guide.name,
                guide.category,
                guide.description,
                guide.sortingInstructions,
                guide.recyclingInfo
            ).joinToString(" ").lowercase(Locale("id", "ID"))
            val searchMatch = normalizedQuery.isBlank() || searchableText.contains(normalizedQuery)
            categoryMatch && savedMatch && searchMatch
        }

        adapter.submitItems(filtered, savedIds)
        binding.tvWasteResultCount.text = when {
            savedOnly -> "Panduan tersimpan (${filtered.size})"
            selectedCategory != "Semua" -> "$selectedCategory (${filtered.size})"
            else -> "Semua panduan (${filtered.size})"
        }
        binding.tvWasteEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        binding.rvWasteGuides.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
        binding.tvWasteEmpty.text = when {
            savedOnly && filtered.isEmpty() -> "Belum ada panduan tersimpan. Tekan ikon bookmark pada panduan untuk menyimpannya."
            query.isNotBlank() -> "Panduan untuk “$query” belum ditemukan. Coba kata kunci lain."
            selectedCategory != "Semua" -> "Belum ada panduan pada kategori $selectedCategory."
            else -> "Panduan belum tersedia."
        }
        updateCatalogSource()
    }

    private fun toggleSaved(guide: WasteGuideUi) {
        setSavedState(guide, guide.id !in savedIds)
    }

    private fun setSavedState(guide: WasteGuideUi, shouldSave: Boolean) {
        viewModel.setSavedWasteGuide(
            id = guide.id,
            name = guide.name,
            category = guide.category,
            description = guide.description,
            sortingInstructions = guide.sortingInstructions,
            recyclingInfo = guide.recyclingInfo,
            imageUrl = guide.imageUrl,
            shouldSave = shouldSave
        ) { ids ->
            if (!isAdded || _binding == null) return@setSavedWasteGuide
            savedIds.clear()
            savedIds.addAll(ids)
            adapter.setSavedIds(savedIds)
            refreshList()
            Toast.makeText(
                requireContext(),
                if (shouldSave) "Panduan disimpan." else "Panduan dihapus dari tersimpan.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun showGuideDetail(guide: WasteGuideUi) {
        WasteGuideDetailSheet.show(
            fragment = this,
            guide = guide,
            initiallySaved = guide.id in savedIds,
            onSaveChanged = { shouldSave -> setSavedState(guide, shouldSave) },
            onFindPartner = {
                (activity as? MainActivity)?.selectTab(R.id.nav_setor)
            }
        )
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private const val ARG_SAVED_ONLY = "saved_only"
        private const val ARG_CATEGORY = "category"

        fun newInstance(savedOnly: Boolean = false, category: String? = null) = PilahFragment().apply {
            arguments = Bundle().apply {
                putBoolean(ARG_SAVED_ONLY, savedOnly)
                putString(ARG_CATEGORY, category)
            }
        }
    }
}
