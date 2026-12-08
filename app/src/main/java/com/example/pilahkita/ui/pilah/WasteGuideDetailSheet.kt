package com.example.pilahkita.ui.pilah

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.pilahkita.R
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton

/**
 * Content-first detail sheet for the waste guide.
 *
 * This is intentionally an information layout, not an input form:
 * - no field captions or input-like boxes for read-only content
 * - guide title and category lead the page
 * - instructions are displayed as numbered reading steps
 * - recycling benefit gets one subtle highlight panel
 * - actions stay in a fixed footer
 */
object WasteGuideDetailSheet {

    fun show(
        fragment: Fragment,
        guide: WasteGuideUi,
        initiallySaved: Boolean,
        onSaveChanged: (Boolean) -> Unit,
        onFindPartner: () -> Unit
    ) {
        val context = fragment.requireContext()
        val primary = context.getColor(R.color.dash_primary)
        val textColor = context.getColor(R.color.dash_text)
        val muted = context.getColor(R.color.dash_muted)
        val line = context.getColor(R.color.dash_line)
        val field = context.getColor(R.color.dash_field)
        val soft = context.getColor(R.color.dash_tint)

        fun dp(value: Int): Int =
            (value * context.resources.displayMetrics.density).toInt()

        // Match the drawable helper used by SetorFragment:
        // fill + optional stroke + explicit corner radius.
        fun rounded(
            fill: Int,
            stroke: Int = Color.TRANSPARENT,
            radius: Int = 14
        ) = GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radius).toFloat()
            if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
        }

        fun sectionTitle(label: String) = TextView(context).apply {
            text = label.uppercase()
            textSize = 11f
            letterSpacing = 0.09f
            includeFontPadding = false
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(primary)
        }

        val dialog = BottomSheetDialog(context)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackground(rounded(Color.WHITE, Color.TRANSPARENT, 0))
            clipToOutline = true
        }

        // Header follows SetorFragment: title + helper text + pale close control.
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(22), dp(16), dp(16), dp(14))
        }
        val headerTexts = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
        }
        headerTexts.addView(TextView(context).apply {
            text = "Detail panduan"
            textSize = 18f
            includeFontPadding = false
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
        })
        headerTexts.addView(TextView(context).apply {
            text = "Kenali cara memilah sebelum menyetor"
            textSize = 12f
            includeFontPadding = false
            setTextColor(muted)
            setPadding(0, dp(4), 0, 0)
        })
        header.addView(headerTexts)

        val closeButton = TextView(context).apply {
            text = "×"
            textSize = 25f
            gravity = Gravity.CENTER
            includeFontPadding = false
            setTextColor(muted)
            background = rounded(
                context.getColor(R.color.dash_field),
                context.getColor(R.color.dash_line),
                24
            )
            contentDescription = "Tutup detail panduan"
            setOnClickListener { dialog.dismiss() }
        }
        header.addView(
            closeButton,
            LinearLayout.LayoutParams(dp(40), dp(40))
        )
        root.addView(header)
        root.addView(
            View(context).apply { setBackgroundColor(line) },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
            )
        )

        // Short guides wrap naturally; long guides scroll while the footer stays fixed.
        // Keep enough vertical room for the header, fixed action footer,
        // and Android system navigation area. Long content scrolls above the footer.
        val maxContentHeight = (
            context.resources.displayMetrics.heightPixels * 0.64f
        ).toInt().coerceAtLeast(dp(220))

        val scroll = object : ScrollView(context) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                val mode = View.MeasureSpec.getMode(heightMeasureSpec)
                val parentLimit = if (mode == View.MeasureSpec.UNSPECIFIED) {
                    maxContentHeight
                } else {
                    minOf(maxContentHeight, View.MeasureSpec.getSize(heightMeasureSpec))
                }
                super.onMeasure(
                    widthMeasureSpec,
                    View.MeasureSpec.makeMeasureSpec(parentLimit, View.MeasureSpec.AT_MOST)
                )
            }
        }.apply {
            isFillViewport = false
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        }

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(16), dp(22), dp(34))
        }
        scroll.addView(content)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        // Hero: icon, category, and guide name — like an article/detail page.
        val hero = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val iconFrame = FrameLayout(context).apply {
            background = rounded(field, line, 13)
        }
        val wasteIcon = ImageView(context).apply {
            setImageResource(guide.iconRes)
            imageTintList = ColorStateList.valueOf(primary)
            contentDescription = "Ikon ${guide.category}"
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        iconFrame.addView(
            wasteIcon,
            FrameLayout.LayoutParams(dp(40), dp(40), Gravity.CENTER)
        )
        hero.addView(
            iconFrame,
            LinearLayout.LayoutParams(dp(66), dp(66)).apply {
                marginEnd = dp(14)
            }
        )

        val titleColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        titleColumn.addView(TextView(context).apply {
            text = guide.category.uppercase()
            textSize = 10f
            letterSpacing = 0.08f
            includeFontPadding = false
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(primary)
        })
        titleColumn.addView(TextView(context).apply {
            text = guide.name
            textSize = 18f
            includeFontPadding = false
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
            setPadding(0, dp(5), 0, 0)
        })
        hero.addView(
            titleColumn,
            LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
        )
        content.addView(hero)

        // Description is plain supporting copy, not a read-only input field.
        val description = TextView(context).apply {
            text = guide.description.ifBlank {
                "Kenali cara menangani jenis sampah ini sebelum menyetorkannya."
            }
            textSize = 14f
            includeFontPadding = false
            setTextColor(muted)
            setLineSpacing(dp(4).toFloat(), 1f)
        }
        content.addView(
            description,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(20)
                bottomMargin = dp(26)
            }
        )

        // Sorting steps are shown as open rows with numbered markers, not inside a field/card.
        content.addView(
            sectionTitle("Cara memilah"),
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(3)
            }
        )
        val instructions = guide.sortingInstructions
            .split(Regex("\\n+|(?<=[.!?])\\s+|;\\s*"))
            .map {
                it.trim()
                    .replace(Regex("^(?:\\d+[.)]|[-•])\\s*"), "")
                    .trim()
                    .trimEnd('.', ';')
            }
            .filter { it.isNotBlank() }

        if (instructions.isEmpty()) {
            content.addView(TextView(context).apply {
                text = "Pisahkan sampah sesuai jenisnya dan pastikan material dalam kondisi aman sebelum disetor."
                textSize = 13f
                includeFontPadding = false
                setTextColor(textColor)
                setPadding(0, dp(10), 0, 0)
            })
        } else {
            instructions.forEachIndexed { index, instruction ->
                val step = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val number = TextView(context).apply {
                    text = (index + 1).toString()
                    textSize = 11f
                    includeFontPadding = false
                    setTypeface(typeface, Typeface.BOLD)
                    gravity = Gravity.CENTER
                    setTextColor(primary)
                    background = rounded(soft, Color.TRANSPARENT, 24)
                }
                step.addView(
                    number,
                    LinearLayout.LayoutParams(dp(27), dp(27)).apply {
                        marginEnd = dp(11)
                    }
                )
                step.addView(TextView(context).apply {
                    text = instruction
                    textSize = 14f
                    includeFontPadding = false
                    setTextColor(textColor)
                    setLineSpacing(dp(4).toFloat(), 1f)
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                    )
                })
                content.addView(
                    step,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = dp(14)
                    }
                )
            }
        }

        // One highlighted benefit panel; the rest of the content remains open and minimal.
        content.addView(
            sectionTitle("Manfaat daur ulang"),
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(30)
                bottomMargin = dp(12)
            }
        )

        val benefitPanel = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(soft, Color.TRANSPARENT, 14)
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        val recycleIcon = ImageView(context).apply {
            setImageResource(R.drawable.ic_nav_recycle)
            imageTintList = ColorStateList.valueOf(primary)
            contentDescription = "Daur ulang"
        }
        benefitPanel.addView(
            recycleIcon,
            LinearLayout.LayoutParams(dp(21), dp(21)).apply {
                marginEnd = dp(11)
            }
        )
        benefitPanel.addView(TextView(context).apply {
            text = guide.recyclingInfo.ifBlank {
                "Material ini dapat dimanfaatkan kembali melalui proses daur ulang yang sesuai."
            }
            textSize = 14f
            includeFontPadding = false
            setTextColor(textColor)
            setLineSpacing(dp(4).toFloat(), 1f)
            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
        })
        content.addView(benefitPanel)

        // A small note is plain text, separated from the benefit panel.
        content.addView(TextView(context).apply {
            text = "Catatan: ketentuan penerimaan material dapat berbeda pada setiap mitra. Periksa jenis material yang diterima sebelum menyetor."
            textSize = 11.5f
            includeFontPadding = false
            setTextColor(muted)
            setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(0, dp(17), 0, 0)
        })

        // Fixed action footer; buttons remain equal width without turning the content into a form.
        root.addView(
            View(context).apply { setBackgroundColor(line) },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
            )
        )

        var saved = initiallySaved
        val footer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            // Bottom inset is added below after the view receives WindowInsets.
            setPadding(dp(20), dp(12), dp(20), dp(16))
            setBackgroundColor(Color.WHITE)
            clipToPadding = false
        }

        val saveButton = MaterialButton(context).apply {
            text = if (saved) "Tersimpan" else "Simpan"
            isAllCaps = false
            textSize = 14f
            cornerRadius = dp(14)
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
            strokeColor = ColorStateList.valueOf(line)
            strokeWidth = dp(1)
            setTextColor(primary)
        }
        val partnerButton = MaterialButton(context).apply {
            text = "Cari mitra"
            isAllCaps = false
            textSize = 14f
            cornerRadius = dp(14)
            backgroundTintList = ColorStateList.valueOf(primary)
            setTextColor(Color.WHITE)
        }

        footer.addView(
            saveButton,
            LinearLayout.LayoutParams(0, dp(50), 1f).apply {
                marginEnd = dp(6)
            }
        )
        footer.addView(
            partnerButton,
            LinearLayout.LayoutParams(0, dp(50), 1f).apply {
                marginStart = dp(6)
            }
        )
        root.addView(footer)

        // Prevent the fixed footer buttons from sitting underneath Android's
        // gesture/navigation bar. Keep the same horizontal layout and button sizes.
        @Suppress("DEPRECATION")
        fun navigationBarInset(insets: WindowInsets): Int {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                insets.getInsets(WindowInsets.Type.navigationBars()).bottom
            } else {
                insets.systemWindowInsetBottom
            }
        }

        root.setOnApplyWindowInsetsListener { _, insets ->
            val bottomInset = navigationBarInset(insets)
            footer.setPadding(
                dp(20),
                dp(12),
                dp(20),
                dp(16) + bottomInset
            )
            insets
        }

        saveButton.setOnClickListener {
            saved = !saved
            saveButton.text = if (saved) "Tersimpan" else "Simpan"
            onSaveChanged(saved)
        }
        partnerButton.setOnClickListener {
            dialog.dismiss()
            onFindPartner()
        }

        dialog.setContentView(root)
        dialog.setOnShowListener {
            val sheet = dialog.findViewById<FrameLayout>(
                com.google.android.material.R.id.design_bottom_sheet
            )
            sheet?.background = rounded(Color.WHITE, Color.TRANSPARENT, 0)
            sheet?.let {
                BottomSheetBehavior.from(it).apply {
                    state = BottomSheetBehavior.STATE_EXPANDED
                    skipCollapsed = true
                    isDraggable = true
                }
                it.layoutParams = it.layoutParams.apply {
                    height = ViewGroup.LayoutParams.WRAP_CONTENT
                }
                it.requestLayout()
            }
            root.post { root.requestApplyInsets() }
        }
        dialog.show()
    }
}
