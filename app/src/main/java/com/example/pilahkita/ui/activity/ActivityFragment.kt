package com.example.pilahkita.ui.activity

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.pilahkita.R
import com.example.pilahkita.data.remote.model.CollectionRequestDto
import com.example.pilahkita.databinding.FragmentActivityBinding
import com.example.pilahkita.ui.main.MainViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class ActivityFragment : Fragment() {
    private var _binding: FragmentActivityBinding? = null
    private val binding get() = requireNotNull(_binding)
    private lateinit var viewModel: MainViewModel
    private lateinit var adapter: CollectionRequestAdapter
    private var allRequests: List<CollectionRequestDto> = emptyList()
    private var showHistory = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentActivityBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]
        adapter = CollectionRequestAdapter(::showEditRequestDialog, ::confirmCancelRequest, ::showRequestTracking)
        binding.rvRequests.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRequests.adapter = adapter
        binding.activityTabs.addTab(binding.activityTabs.newTab().setText("Berjalan"))
        binding.activityTabs.addTab(binding.activityTabs.newTab().setText("Riwayat"))
        binding.activityTabs.addOnTabSelectedListener(object : com.google.android.material.tabs.TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: com.google.android.material.tabs.TabLayout.Tab) {
                showHistory = tab.position == 1
                renderRequests()
            }
            override fun onTabUnselected(tab: com.google.android.material.tabs.TabLayout.Tab) = Unit
            override fun onTabReselected(tab: com.google.android.material.tabs.TabLayout.Tab) = Unit
        })
        viewModel.requests.observe(viewLifecycleOwner) { requests ->
            allRequests = requests
            renderRequests()
        }
        viewModel.loadRequests()
    }

    private fun renderRequests() {
        if (_binding == null) return
        val rows = allRequests.filter { request ->
            val isHistory = request.status.orEmpty() in HISTORY_STATUSES
            if (showHistory) isHistory else !isHistory
        }
        adapter.submitItems(rows)
        binding.tvRequestsEmpty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        binding.rvRequests.visibility = if (rows.isEmpty()) View.GONE else View.VISIBLE
        binding.tvRequestsEmpty.text = if (showHistory) "Belum ada permintaan yang selesai atau dibatalkan." else "Belum ada permintaan yang sedang berjalan. Kamu bisa membuat permintaan dari menu Setor."
    }


    private fun showRequestTracking(request: CollectionRequestDto) {
        val context = requireContext()
        val primary = context.getColor(R.color.dash_primary)
        val textColor = context.getColor(R.color.dash_text)
        val muted = context.getColor(R.color.dash_muted)
        val line = context.getColor(R.color.dash_line)
        val soft = context.getColor(R.color.dash_tint)
        val status = request.status.orEmpty().lowercase(Locale("id", "ID"))
        val stages = listOf(
            "Permintaan dibuat",
            "Dikonfirmasi mitra",
            "Jadwal layanan ditetapkan",
            "Pengumpulan berlangsung",
            "Pengumpulan selesai"
        )
        val activeIndex = when (status) {
            "pending" -> 0
            "confirmed" -> 1
            "scheduled" -> 2
            "in_progress" -> 3
            "completed" -> 4
            else -> -1
        }
        val statusLabel = when (status) {
            "pending" -> "Menunggu konfirmasi"
            "confirmed" -> "Dikonfirmasi"
            "scheduled" -> "Terjadwal"
            "in_progress" -> "Sedang diproses"
            "completed" -> "Selesai"
            "cancelled" -> "Dibatalkan"
            "rejected" -> "Ditolak mitra"
            else -> "Status belum tersedia"
        }
        val dialog = BottomSheetDialog(context)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            background = GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = 0f }
        }
        root.addView(TextView(context).apply {
            text = "PERKEMBANGAN PERMINTAAN"
            textSize = 10f
            letterSpacing = 0.08f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(primary)
        })
        root.addView(TextView(context).apply {
            text = if (request.serviceType == "pickup") "Penjemputan sampah" else "Setor ke mitra"
            textSize = 18f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(textColor)
            setPadding(0, dp(6), 0, dp(4))
        })
        root.addView(TextView(context).apply {
            text = request.address?.takeIf { it.isNotBlank() } ?: "Lokasi permintaan belum tersedia"
            textSize = 12f
            setTextColor(muted)
        })
        val statusPanel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply { setColor(soft); cornerRadius = dp(12).toFloat() }
        }
        statusPanel.addView(TextView(context).apply {
            text = "STATUS SAAT INI"
            textSize = 10f
            letterSpacing = 0.06f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(primary)
        })
        statusPanel.addView(TextView(context).apply {
            text = statusLabel
            textSize = 15f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(textColor)
            setPadding(0, dp(4), 0, 0)
        })
        statusPanel.addView(TextView(context).apply {
            text = request.scheduledAt?.let { formatTrackingDate(it) } ?: "Jadwal belum ditentukan"
            textSize = 11f
            setTextColor(muted)
            setPadding(0, dp(4), 0, 0)
        })
        root.addView(statusPanel, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(14) })

        root.addView(TextView(context).apply {
            text = "TAHAPAN LAYANAN"
            textSize = 10f
            letterSpacing = 0.08f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(primary)
            setPadding(0, dp(18), 0, dp(10))
        })

        if (status == "cancelled" || status == "rejected") {
            root.addView(TextView(context).apply {
                text = if (status == "cancelled") {
                    "Permintaan ini telah dibatalkan. Jika masih membutuhkan layanan, buat permintaan baru dari menu Setor."
                } else {
                    "Mitra belum dapat menerima permintaan ini. Silakan pilih mitra lain atau buat jadwal baru."
                }
                textSize = 12f
                setTextColor(muted)
                setPadding(0, 0, 0, dp(12))
            })
        } else {
            stages.forEachIndexed { index, label ->
                val completed = index <= activeIndex
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.TOP
                    setPadding(0, dp(5), 0, dp(5))
                }
                val marker = TextView(context).apply {
                    text = if (completed) "✓" else "•"
                    textSize = if (completed) 13f else 18f
                    gravity = Gravity.CENTER
                    setTextColor(if (completed) Color.WHITE else muted)
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(if (completed) primary else soft)
                    }
                    layoutParams = LinearLayout.LayoutParams(dp(30), dp(30)).apply { marginEnd = dp(12) }
                }
                val copy = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(TextView(context).apply {
                        text = label
                        textSize = 13f
                        setTypeface(typeface, if (index == activeIndex) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
                        setTextColor(if (completed) textColor else muted)
                    })
                    if (index == activeIndex) {
                        addView(TextView(context).apply {
                            text = "Tahap yang sedang tercatat"
                            textSize = 10f
                            setTextColor(primary)
                            setPadding(0, dp(2), 0, 0)
                        })
                    }
                }
                row.addView(marker)
                row.addView(copy, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                root.addView(row)
                if (index < stages.lastIndex) {
                    root.addView(View(context).apply {
                        setBackgroundColor(line)
                        layoutParams = LinearLayout.LayoutParams(dp(1), dp(10)).apply {
                            leftMargin = dp(14)
                            topMargin = dp(-4)
                            bottomMargin = dp(-2)
                        }
                    })
                }
            }
            root.addView(TextView(context).apply {
                text = "Tahapan menampilkan status terakhir dari mitra. Waktu setiap perubahan akan ditampilkan jika riwayat status tersedia dari backend."
                textSize = 10f
                setTextColor(muted)
                setPadding(0, dp(10), 0, 0)
            })
        }

        val close = MaterialButton(context).apply {
            text = "Tutup"
            isAllCaps = false
            textSize = 13f
            minHeight = dp(46)
            insetTop = 0
            insetBottom = 0
            cornerRadius = dp(12)
            backgroundTintList = ColorStateList.valueOf(primary)
            setTextColor(Color.WHITE)
            setOnClickListener { dialog.dismiss() }
        }
        root.addView(close, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)).apply {
            topMargin = dp(18)
        })
        dialog.setContentView(root)
        dialog.setOnShowListener {
            dialog.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)?.let { sheet ->
                sheet.background = ColorDrawable(Color.WHITE)
                BottomSheetBehavior.from(sheet).apply {
                    state = BottomSheetBehavior.STATE_EXPANDED
                    skipCollapsed = true
                }
            }
        }
        dialog.show()
    }

    private fun formatTrackingDate(value: String): String = runCatching {
        val date = java.time.OffsetDateTime.parse(value).toInstant().toEpochMilli()
        java.text.SimpleDateFormat("EEE, dd MMM yyyy · HH:mm", Locale("id", "ID")).format(java.util.Date(date))
    }.getOrDefault(value)

    private fun showEditRequestDialog(request: CollectionRequestDto) {
        val context = requireContext()
        val primary = context.getColor(R.color.dash_primary)
        val textColor = context.getColor(R.color.dash_text)
        val mutedColor = context.getColor(R.color.dash_muted)
        val lineColor = context.getColor(R.color.dash_line)
        val fieldColor = context.getColor(R.color.dash_field)
        val softGreen = context.getColor(R.color.dash_tint)

        fun rounded(fill: Int, stroke: Int = Color.TRANSPARENT, radius: Int = 14): GradientDrawable =
            GradientDrawable().apply {
                setColor(fill)
                cornerRadius = dp(radius).toFloat()
                if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
            }

        val dialog = BottomSheetDialog(context)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (resources.displayMetrics.heightPixels * 0.78f).toInt()
            )
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(22), dp(17), dp(16), dp(15))
        }
        val headerText = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        headerText.addView(TextView(context).apply {
            text = "Ubah permintaan"
            textSize = 19f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(textColor)
        })
        headerText.addView(TextView(context).apply {
            text = "Perubahan tersedia selama status permintaan masih menunggu."
            textSize = 12f
            setTextColor(mutedColor)
            setPadding(0, dp(4), 0, 0)
        })
        header.addView(headerText)
        header.addView(TextView(context).apply {
            text = "×"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(mutedColor)
            background = rounded(fieldColor, lineColor, 24)
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
            setOnClickListener { dialog.dismiss() }
        })
        root.addView(header)
        root.addView(View(context).apply { setBackgroundColor(lineColor) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)))

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(4), dp(22), dp(18))
        }
        val scroll = ScrollView(context).apply {
            isFillViewport = true
            addView(content)
        }
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val addressField = createSheetField(
            label = "Alamat / lokasi setor",
            hint = "Contoh: Jl. Arifin Ahmad No. 21",
            value = request.address.orEmpty(),
            minLines = 2
        )
        val notesField = createSheetField(
            label = "Catatan tambahan",
            hint = "Contoh: botol sudah dibilas",
            value = request.notes.orEmpty(),
            minLines = 2
        )

        content.addView(sectionTitle("Lokasi permintaan"))
        addSheetField(content, addressField.first)

        content.addView(sectionTitle("Jadwal layanan"))
        val schedule = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
        }
        request.scheduledAt?.let { raw ->
            runCatching {
                val instant = java.time.OffsetDateTime.parse(raw).toInstant()
                schedule.timeInMillis = instant.toEpochMilli()
            }
        }
        val dateButton = MaterialButton(context).apply {
            text = "▦  ${formatDate(schedule)}"
            isAllCaps = false
            textSize = 12f
            minHeight = dp(50)
            insetTop = 0
            insetBottom = 0
            cornerRadius = dp(13)
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
            strokeColor = ColorStateList.valueOf(lineColor)
            strokeWidth = dp(1)
            setTextColor(textColor)
            setOnClickListener {
                DatePickerDialog(context, { _, year, month, day ->
                    schedule.set(Calendar.YEAR, year)
                    schedule.set(Calendar.MONTH, month)
                    schedule.set(Calendar.DAY_OF_MONTH, day)
                    text = "▦  ${formatDate(schedule)}"
                }, schedule.get(Calendar.YEAR), schedule.get(Calendar.MONTH), schedule.get(Calendar.DAY_OF_MONTH)).show()
            }
        }
        val timeButton = MaterialButton(context).apply {
            text = "◷  ${formatTime(schedule)}"
            isAllCaps = false
            textSize = 13f
            minHeight = dp(50)
            insetTop = 0
            insetBottom = 0
            cornerRadius = dp(13)
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
            strokeColor = ColorStateList.valueOf(lineColor)
            strokeWidth = dp(1)
            setTextColor(textColor)
            setOnClickListener {
                TimePickerDialog(context, { _, hour, minute ->
                    schedule.set(Calendar.HOUR_OF_DAY, hour)
                    schedule.set(Calendar.MINUTE, minute)
                    text = "◷  ${formatTime(schedule)}"
                }, schedule.get(Calendar.HOUR_OF_DAY), schedule.get(Calendar.MINUTE), true).show()
            }
        }
        val scheduleRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(dateButton, LinearLayout.LayoutParams(0, dp(50), 1f).apply {
                marginEnd = dp(7)
            })
            addView(timeButton, LinearLayout.LayoutParams(0, dp(50), 1f).apply {
                marginStart = dp(7)
            })
        }
        content.addView(scheduleRow, fieldParams())

        content.addView(sectionTitle("Informasi tambahan"))
        // Read-only request status: deliberately styled as a compact status
        // indicator, not as an editable input field.
        val statusRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(13), dp(11), dp(13), dp(11))
            background = rounded(Color.WHITE, lineColor, 13)
        }
        val statusIcon = TextView(context).apply {
            text = when (request.status.orEmpty().lowercase(Locale("id", "ID"))) {
                "pending" -> "◷"
                "completed" -> "✓"
                "cancelled", "rejected" -> "!"
                else -> "•"
            }
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(primary)
            background = rounded(softGreen, Color.TRANSPARENT, 20)
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply {
                marginEnd = dp(11)
            }
        }
        val statusText = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        statusText.addView(TextView(context).apply {
            text = "Status permintaan"
            textSize = 12f
            setTextColor(mutedColor)
        })
        statusText.addView(TextView(context).apply {
            text = mapStatusLabel(request.status)
            textSize = 14f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(textColor)
            setPadding(0, dp(3), 0, 0)
        })
        statusRow.addView(statusIcon)
        statusRow.addView(statusText)
        val readOnlyTag = TextView(context).apply {
            text = "INFO"
            textSize = 9f
            letterSpacing = 0.08f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(primary)
            setPadding(dp(9), dp(6), dp(9), dp(6))
            background = rounded(softGreen, Color.TRANSPARENT, 20)
        }
        statusRow.addView(readOnlyTag)
        content.addView(statusRow, fieldParams())
        addSheetField(content, notesField.first)

        root.addView(View(context).apply { setBackgroundColor(lineColor) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)))
        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(16))
            setBackgroundColor(Color.WHITE)
        }
        val cancelButton = MaterialButton(context).apply {
            text = "Batal"
            isAllCaps = false
            textSize = 14f
            cornerRadius = dp(14)
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
            strokeColor = ColorStateList.valueOf(lineColor)
            strokeWidth = dp(1)
            setTextColor(textColor)
        }
        val saveButton = MaterialButton(context).apply {
            text = "Simpan"
            isAllCaps = false
            textSize = 14f
            cornerRadius = dp(14)
            backgroundTintList = ColorStateList.valueOf(primary)
            setTextColor(Color.WHITE)
        }
        actions.addView(cancelButton, LinearLayout.LayoutParams(0, dp(50), 1f).apply {
            marginEnd = dp(6)
        })
        actions.addView(saveButton, LinearLayout.LayoutParams(0, dp(50), 1f).apply {
            marginStart = dp(6)
        })
        root.addView(actions)

        cancelButton.setOnClickListener { dialog.dismiss() }
        saveButton.setOnClickListener {
            val newAddress = addressField.second.text?.toString()?.trim().orEmpty()
            if (newAddress.length < 5) {
                addressField.second.error = "Alamat minimal 5 karakter."
                return@setOnClickListener
            }
            val scheduledAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Asia/Jakarta")
            }.format(schedule.time)
            viewModel.updateRequest(
                request.id.orEmpty(),
                newAddress,
                notesField.second.text?.toString()?.trim().orEmpty(),
                scheduledAt
            ) { success, error ->
                if (!isAdded || _binding == null) return@updateRequest
                if (success) {
                    Toast.makeText(requireContext(), "Permintaan berhasil diperbarui.", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                } else {
                    Toast.makeText(requireContext(), "Gagal mengubah permintaan. ${error.orEmpty().take(110)}", Toast.LENGTH_LONG).show()
                }
            }
        }

        dialog.setContentView(root)
        dialog.setOnShowListener {
            val bottomSheet = dialog.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)
            bottomSheet?.background = ColorDrawable(Color.TRANSPARENT)
            bottomSheet?.let { sheet ->
                val behavior = BottomSheetBehavior.from(sheet)
                behavior.state = BottomSheetBehavior.STATE_EXPANDED
                behavior.skipCollapsed = true
                sheet.layoutParams = sheet.layoutParams.apply {
                    height = (resources.displayMetrics.heightPixels * 0.78f).toInt()
                }
            }
            dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        dialog.show()
    }

    private fun formatDate(calendar: Calendar): String = SimpleDateFormat("EEE, dd MMM yyyy", Locale("id", "ID")).format(calendar.time)
    private fun formatTime(calendar: Calendar): String = SimpleDateFormat("HH:mm", Locale("id", "ID")).format(calendar.time)

    private fun confirmCancelRequest(request: CollectionRequestDto) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Batalkan permintaan?")
            .setMessage("Permintaan ini akan dipindahkan ke Riwayat dengan status Dibatalkan. Data tidak dihapus permanen.")
            .setNegativeButton("Kembali", null)
            .setPositiveButton("Ya, batalkan") { _, _ ->
                viewModel.cancelRequest(request.id.orEmpty()) { success, error ->
                    if (!isAdded || _binding == null) return@cancelRequest
                    Toast.makeText(
                        requireContext(),
                        if (success) "Permintaan berhasil dibatalkan." else "Pembatalan gagal. ${error.orEmpty().take(110)}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            .show()
    }

    private fun createSheetField(label: String, hint: String, value: String = "", minLines: Int = 1): Pair<TextInputLayout, TextInputEditText> {
        val context = requireContext()
        val fieldColor = context.getColor(R.color.dash_field)
        val outlineColor = context.getColor(R.color.dash_line)
        val input = TextInputEditText(context).apply {
            this.hint = hint
            setText(value)
            this.minLines = minLines
            textSize = 14f
            includeFontPadding = false
            gravity = if (minLines > 1) Gravity.TOP else Gravity.CENTER_VERTICAL
            setTextColor(context.getColor(R.color.dash_text))
            setHintTextColor(context.getColor(R.color.dash_muted))
            background = ColorDrawable(Color.TRANSPARENT)
            setPadding(dp(14), if (minLines > 1) dp(15) else dp(12), dp(14), dp(12))
            minHeight = if (minLines > 1) dp(96) else dp(58)
        }
        val wrapper = TextInputLayout(context).apply {
            setHintEnabled(false)
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_NONE
            background = GradientDrawable().apply {
                setColor(fieldColor)
                cornerRadius = dp(13).toFloat()
                setStroke(dp(1), outlineColor)
            }
            tag = label
            clipToOutline = true
            addView(input, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }
        return wrapper to input
    }

    private fun fieldCaption(text: String): TextView = TextView(requireContext()).apply {
        this.text = text
        textSize = 12f
        includeFontPadding = false
        setTextColor(requireContext().getColor(R.color.dash_muted))
        setPadding(0, 0, 0, dp(7))
    }

    private fun addSheetField(parent: LinearLayout, field: TextInputLayout) {
        val label = field.tag as? String
        if (!label.isNullOrBlank()) {
            parent.addView(fieldCaption(label), LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(2)
            })
        }
        parent.addView(field, fieldParams())
    }

    private fun sectionTitle(text: String): TextView = TextView(requireContext()).apply {
        this.text = text.uppercase(Locale("id", "ID"))
        textSize = 11f
        letterSpacing = 0.08f
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        setTextColor(requireContext().getColor(R.color.dash_primary))
        setPadding(0, dp(16), 0, dp(9))
    }

    private fun mapStatusLabel(status: String?): String = when (status.orEmpty().lowercase(Locale("id", "ID"))) {
        "pending" -> "Menunggu"
        "completed" -> "Selesai"
        "cancelled" -> "Dibatalkan"
        "rejected" -> "Ditolak"
        else -> status.orEmpty().ifBlank { "-" }
    }

    private fun fieldParams() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
        bottomMargin = dp(12)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private val HISTORY_STATUSES = setOf("completed", "cancelled", "rejected")
    }
}
