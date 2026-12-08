package com.example.pilahkita.ui.rewards

import android.app.AlertDialog
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.pilahkita.R
import com.example.pilahkita.data.remote.model.EducationalContentDto
import com.example.pilahkita.data.remote.model.EcoPointsTransactionDto
import com.example.pilahkita.data.remote.model.RequestItemMetricDto
import com.example.pilahkita.data.remote.model.RewardDto
import com.example.pilahkita.data.remote.model.RewardRedemptionDto
import com.example.pilahkita.databinding.FragmentRewardsBinding
import com.example.pilahkita.ui.main.MainViewModel
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.tabs.TabLayout
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class RewardsFragment : Fragment() {
    private var _binding: FragmentRewardsBinding? = null
    private val binding get() = requireNotNull(_binding)
    private lateinit var viewModel: MainViewModel

    private var currentBalance = 0
    private var currentTransactions: List<EcoPointsTransactionDto> = emptyList()
    private var currentRedemptions: List<RewardRedemptionDto> = emptyList()
    private var currentMetrics: List<RequestItemMetricDto> = emptyList()
    private var currentRewards: List<RewardDto> = emptyList()
    private var currentArticles: List<EducationalContentDto> = emptyList()
    private var currentRequestsCompleted = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRewardsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]
        setupTabs()
        observeData()
        viewModel.loadRewardsAndReports()
    }

    private fun setupTabs() {
        binding.rewardsTabs.addTab(binding.rewardsTabs.newTab().setText("Hadiah"))
        binding.rewardsTabs.addTab(binding.rewardsTabs.newTab().setText("Riwayat"))
        binding.rewardsTabs.addTab(binding.rewardsTabs.newTab().setText("Laporan"))
        binding.rewardsTabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = showSection(tab.position)
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
        showSection(0)
    }

    private fun showSection(position: Int) {
        binding.sectionRewards.visibility = if (position == 0) View.VISIBLE else View.GONE
        binding.sectionHistory.visibility = if (position == 1) View.VISIBLE else View.GONE
        binding.sectionReport.visibility = if (position == 2) View.VISIBLE else View.GONE
    }

    private fun observeData() {
        viewModel.ecoPoints.observe(viewLifecycleOwner) { points ->
            currentBalance = points ?: 0
            renderBalance()
            renderRewards(currentRewards)
        }
        viewModel.pointTransactions.observe(viewLifecycleOwner) { rows ->
            currentTransactions = rows.orEmpty()
            renderBalance()
            renderHistory()
            renderReport()
        }
        viewModel.rewardRedemptions.observe(viewLifecycleOwner) { rows ->
            currentRedemptions = rows.orEmpty()
            renderHistory()
        }
        viewModel.rewards.observe(viewLifecycleOwner) { rows ->
            currentRewards = rows.orEmpty()
            renderRewards(currentRewards)
        }
        viewModel.verifiedMetrics.observe(viewLifecycleOwner) { rows ->
            currentMetrics = rows.orEmpty()
            renderReport()
        }
        viewModel.requests.observe(viewLifecycleOwner) { rows ->
            currentRequestsCompleted = rows.orEmpty().count { it.status.equals("completed", true) }
            renderReport()
        }
        viewModel.educationalContents.observe(viewLifecycleOwner) { rows ->
            currentArticles = rows.orEmpty()
            renderEducation()
        }
    }

    private fun renderBalance() {
        val earned = currentTransactions.filter { it.pointsDelta > 0 }.sumOf { it.pointsDelta }
        val redeemed = currentTransactions.filter { it.pointsDelta < 0 }.sumOf { -it.pointsDelta }
        binding.tvPointsBalance.text = formatNumber(currentBalance)
        binding.tvPointsEarned.text = "${formatNumber(earned)} poin"
        binding.tvPointsRedeemed.text = "${formatNumber(redeemed)} poin"
    }

    private fun renderRewards(rows: List<RewardDto>) {
        if (_binding == null) return
        binding.rewardsContainer.removeAllViews()
        binding.tvRewardsEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        rows.forEach { reward ->
            val item = layoutInflater.inflate(R.layout.item_reward, binding.rewardsContainer, false)
            item.findViewById<TextView>(R.id.tvRewardCategory).text =
                reward.category?.uppercase(Locale("id", "ID")).orEmpty().ifBlank { "REWARD" }
            item.findViewById<TextView>(R.id.tvRewardTitle).text =
                reward.title?.takeIf { it.isNotBlank() } ?: "Reward PilahKita"
            item.findViewById<TextView>(R.id.tvRewardDescription).text =
                reward.description?.takeIf { it.isNotBlank() } ?: "Hadiah apresiasi dari PilahKita."
            item.findViewById<TextView>(R.id.tvRewardCost).text = "${formatNumber(reward.pointsCost)} poin"
            val stockLabel = when {
                reward.stock == null -> "Tersedia"
                reward.stock!! <= 0 -> "Stok habis"
                else -> "Sisa ${reward.stock}"
            }
            item.findViewById<TextView>(R.id.tvRewardStock).text = stockLabel

            val button = item.findViewById<MaterialButton>(R.id.btnRedeemReward)
            val enoughPoints = currentBalance >= reward.pointsCost
            val inStock = reward.stock == null || reward.stock!! > 0
            button.isEnabled = enoughPoints && inStock && !reward.id.isNullOrBlank()
            button.text = when {
                !inStock -> "Habis"
                !enoughPoints -> "Poin kurang"
                else -> "Tukar"
            }
            button.setOnClickListener { confirmRedeem(reward) }
            binding.rewardsContainer.addView(item)
        }
    }

    private fun confirmRedeem(reward: RewardDto) {
        val rewardId = reward.id ?: return
        val title = reward.title ?: "reward ini"
        val message = buildString {
            append("Tukarkan ")
            append(formatNumber(reward.pointsCost))
            append(" poin untuk ")
            append(title)
            append("?")
            reward.terms?.takeIf { it.isNotBlank() }?.let {
                append("\n\nKetentuan: ")
                append(it)
            }
        }
        AlertDialog.Builder(requireContext())
            .setTitle("Konfirmasi penukaran")
            .setMessage(message)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Tukar") { _, _ ->
                viewModel.redeemReward(rewardId) { result, error ->
                    if (!isAdded || _binding == null) return@redeemReward
                    if (result != null) {
                        Toast.makeText(
                            requireContext(),
                            "Penukaran berhasil. Sisa poin ${formatNumber(result.pointsBalance)}.",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        Toast.makeText(
                            requireContext(),
                            error ?: "Penukaran belum berhasil.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
            .show()
    }

    private fun renderHistory() {
        if (_binding == null) return
        binding.pointsHistoryContainer.removeAllViews()
        binding.redemptionsContainer.removeAllViews()

        binding.tvHistoryEmpty.visibility =
            if (currentTransactions.isEmpty()) View.VISIBLE else View.GONE
        currentTransactions.forEach { row ->
            binding.pointsHistoryContainer.addView(createTransactionRow(row))
        }

        binding.tvRedemptionEmpty.visibility =
            if (currentRedemptions.isEmpty()) View.VISIBLE else View.GONE
        currentRedemptions.forEach { row ->
            binding.redemptionsContainer.addView(createRedemptionRow(row))
        }
    }

    private fun createTransactionRow(row: EcoPointsTransactionDto): View {
        val positive = row.pointsDelta >= 0
        val card = createSoftCard()
        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(13), dp(12), dp(13), dp(12))
        }
        val badge = TextView(requireContext()).apply {
            text = if (positive) "+" else "−"
            textSize = 19f
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(color(if (positive) R.color.dash_primary else R.color.dash_status_error_text))
            background = rounded(
                color(if (positive) R.color.dash_tint else R.color.dash_status_error),
                24
            )
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
        }
        val texts = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(11)
            }
        }
        texts.addView(TextView(requireContext()).apply {
            text = row.description?.takeIf { it.isNotBlank() }
                ?: if (positive) "Poin diperoleh" else "Penukaran poin"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(color(R.color.dash_text))
        })
        texts.addView(TextView(requireContext()).apply {
            text = formatDate(row.createdAt)
            textSize = 10f
            setTextColor(color(R.color.dash_muted))
            setPadding(0, dp(3), 0, 0)
        })
        val amount = TextView(requireContext()).apply {
            text = "${if (positive) "+" else ""}${formatNumber(row.pointsDelta)}"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(color(if (positive) R.color.dash_primary else R.color.dash_status_error_text))
        }
        root.addView(badge)
        root.addView(texts)
        root.addView(amount)
        card.addView(root)
        return card
    }

    private fun createRedemptionRow(row: RewardRedemptionDto): View {
        val card = createSoftCard()
        val root = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(12), dp(13), dp(12))
        }
        root.addView(TextView(requireContext()).apply {
            text = row.reward?.title ?: "Reward"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(color(R.color.dash_text))
        })
        val statusText = when (row.status?.lowercase(Locale.ROOT)) {
            "fulfilled" -> "Selesai"
            "approved" -> "Disetujui"
            "rejected" -> "Ditolak"
            "cancelled" -> "Dibatalkan"
            else -> "Menunggu proses"
        }
        root.addView(TextView(requireContext()).apply {
            text = "$statusText · ${formatDate(row.createdAt)}"
            textSize = 10f
            setTextColor(color(R.color.dash_muted))
            setPadding(0, dp(4), 0, 0)
        })
        if (!row.redemptionCode.isNullOrBlank()) {
            root.addView(TextView(requireContext()).apply {
                text = "Kode: ${row.redemptionCode}"
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(color(R.color.dash_primary))
                setPadding(0, dp(5), 0, 0)
            })
        }
        root.addView(TextView(requireContext()).apply {
            text = "${formatNumber(row.pointsSpent)} poin"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(color(R.color.dash_text))
            setPadding(0, dp(5), 0, 0)
        })
        card.addView(root)
        return card
    }

    private fun renderReport() {
        if (_binding == null) return
        val totalWeight = currentMetrics.sumOf { it.verifiedWeightKg ?: 0.0 }
        binding.tvReportWeight.text = String.format(Locale("id", "ID"), "%.1f kg", totalWeight)
        binding.tvReportCompleted.text = currentRequestsCompleted.toString()
        renderMonthlyChart(currentMetrics)
        renderCategories(currentMetrics)
    }

    private fun renderMonthlyChart(rows: List<RequestItemMetricDto>) {
        val container = binding.monthlyChartContainer
        container.removeAllViews()
        val now = YearMonth.now()
        val months = (5 downTo 0).map { now.minusMonths(it.toLong()) }
        val values = rows.mapNotNull { row ->
            val monthKey = row.recordedAt?.take(7) ?: return@mapNotNull null
            val month = runCatching { YearMonth.parse(monthKey) }.getOrNull() ?: return@mapNotNull null
            month to (row.verifiedWeightKg ?: 0.0)
        }.groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }
        val maxValue = months.maxOfOrNull { values[it] ?: 0.0 }?.coerceAtLeast(0.1) ?: 0.1
        val formatter = DateTimeFormatter.ofPattern("MMM", Locale("id", "ID"))

        months.forEach { month ->
            val value = values[month] ?: 0.0
            val column = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                setPadding(dp(2), 0, dp(2), 0)
            }
            val valueLabel = TextView(requireContext()).apply {
                text = if (value > 0) String.format(Locale("id", "ID"), "%.1f", value) else "–"
                textSize = 9f
                gravity = Gravity.CENTER
                setTextColor(color(R.color.dash_muted))
                includeFontPadding = false
            }
            val barArea = FrameLayout(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(104))
            }
            val barHeight = if (value <= 0) dp(4) else (dp(82) * (value / maxValue)).toInt().coerceIn(dp(8), dp(82))
            val bar = View(requireContext()).apply {
                background = rounded(color(R.color.dash_primary), 8)
                layoutParams = FrameLayout.LayoutParams(dp(20), barHeight, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
            }
            barArea.addView(bar)
            val monthLabel = TextView(requireContext()).apply {
                text = month.format(formatter)
                textSize = 9f
                gravity = Gravity.CENTER
                setTextColor(color(R.color.dash_muted))
                includeFontPadding = false
                setPadding(0, dp(5), 0, 0)
            }
            column.addView(valueLabel)
            column.addView(barArea)
            column.addView(monthLabel)
            container.addView(column)
        }
    }

    private fun renderCategories(rows: List<RequestItemMetricDto>) {
        val container = binding.categoryReportContainer
        container.removeAllViews()
        val grouped = rows.groupBy { it.category?.takeIf(String::isNotBlank) ?: "Lainnya" }
            .mapValues { (_, items) -> items.sumOf { it.verifiedWeightKg ?: 0.0 } }
            .filterValues { it > 0.0 }
            .toList()
            .sortedByDescending { it.second }
            .take(5)

        if (grouped.isEmpty()) {
            container.addView(TextView(requireContext()).apply {
                text = "Belum ada data kategori dari setoran yang selesai."
                textSize = 11f
                setTextColor(color(R.color.dash_muted))
            })
            return
        }

        val maxValue = grouped.maxOf { it.second }.coerceAtLeast(0.1)
        grouped.forEach { (category, weight) ->
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(12) }
            }
            val header = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            header.addView(TextView(requireContext()).apply {
                text = category
                textSize = 11f
                setTextColor(color(R.color.dash_text))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            header.addView(TextView(requireContext()).apply {
                text = String.format(Locale("id", "ID"), "%.1f kg", weight)
                textSize = 11f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(color(R.color.dash_text))
            })
            val progress = ProgressBar(requireContext(), null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = ((weight / maxValue) * 100).toInt().coerceIn(1, 100)
                progressTintList = android.content.res.ColorStateList.valueOf(color(R.color.dash_primary))
                progressBackgroundTintList = android.content.res.ColorStateList.valueOf(color(R.color.dash_chip_unselected))
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(6)).apply {
                    topMargin = dp(6)
                }
            }
            row.addView(header)
            row.addView(progress)
            container.addView(row)
        }
    }

    private fun renderEducation() {
        if (_binding == null) return
        val container = binding.educationContainer
        container.removeAllViews()
        currentArticles.forEach { article ->
            val card = createSoftCard()
            val root = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(13), dp(12), dp(13), dp(12))
            }
            root.addView(TextView(requireContext()).apply {
                text = article.category?.uppercase(Locale("id", "ID")) ?: "EDUKASI"
                textSize = 9f
                letterSpacing = 0.08f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(color(R.color.dash_primary))
            })
            root.addView(TextView(requireContext()).apply {
                text = article.title ?: "Artikel PilahKita"
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(color(R.color.dash_text))
                setPadding(0, dp(4), 0, 0)
            })
            root.addView(TextView(requireContext()).apply {
                text = article.summary.orEmpty()
                textSize = 11f
                setTextColor(color(R.color.dash_muted))
                maxLines = 2
                setPadding(0, dp(3), 0, 0)
            })
            val readTime = article.readTimeMinutes?.let { " · $it menit baca" }.orEmpty()
            root.addView(TextView(requireContext()).apply {
                text = "Baca selengkapnya$readTime"
                textSize = 10f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(color(R.color.dash_primary))
                setPadding(0, dp(7), 0, 0)
            })
            card.addView(root)
            card.setOnClickListener { showArticle(article) }
            container.addView(card)
        }
    }

    private fun showArticle(article: EducationalContentDto) {
        AlertDialog.Builder(requireContext())
            .setTitle(article.title ?: "Artikel edukasi")
            .setMessage(
                listOfNotNull(article.summary?.takeIf { it.isNotBlank() },
                    article.contentBody?.takeIf { it.isNotBlank() })
                    .joinToString("\n\n")
                    .ifBlank { "Konten artikel belum tersedia." }
            )
            .setPositiveButton("Tutup", null)
            .show()
    }

    private fun createSoftCard(): MaterialCardView = MaterialCardView(requireContext()).apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(9) }
        radius = dp(14).toFloat()
        cardElevation = 0f
        strokeWidth = dp(1)
        strokeColor = color(R.color.dash_line)
        setCardBackgroundColor(color(R.color.dash_surface))
    }

    private fun rounded(fill: Int, radiusDp: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radiusDp).toFloat()
        }

    private fun color(resId: Int): Int = ContextCompat.getColor(requireContext(), resId)
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun formatNumber(value: Int): String =
        String.format(Locale("id", "ID"), "%,d", value)

    private fun formatDate(value: String?): String {
        val date = value?.substringBefore('T') ?: return "Tanggal tidak tersedia"
        val parts = date.split("-")
        if (parts.size != 3) return date
        val monthNames = listOf(
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
        )
        val month = parts[1].toIntOrNull()?.takeIf { it in 1..12 }?.let { monthNames[it - 1] } ?: parts[1]
        return "${parts[2]} $month ${parts[0]}"
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
