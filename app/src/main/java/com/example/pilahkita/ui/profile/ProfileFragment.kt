package com.example.pilahkita.ui.profile

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.os.Build
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.pilahkita.R
import com.example.pilahkita.data.remote.model.ProfileDto
import com.example.pilahkita.databinding.FragmentProfileBinding
import com.example.pilahkita.ui.main.MainActivity
import com.example.pilahkita.ui.main.MainViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class ProfileFragment : Fragment() {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = requireNotNull(_binding)
    private lateinit var viewModel: MainViewModel
    private var currentProfile: ProfileDto? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]
        binding.tvProfileEmail.text = viewModel.userEmail()
        binding.tvProfileName.text = viewModel.userEmail().substringBefore('@').ifBlank { "Pengguna PilahKita" }

        binding.btnEditProfile.setOnClickListener { showEditProfileDialog() }
        binding.btnLogout.setOnClickListener { (activity as? MainActivity)?.confirmLogout() }
        binding.btnSavedGuides.setOnClickListener { (activity as? MainActivity)?.openSavedGuides() }
        viewModel.profile.observe(viewLifecycleOwner) { profile ->
            currentProfile = profile
            profile?.let { renderProfile(it) }
        }
        viewModel.loadProfile()
    }

    private fun renderProfile(profile: ProfileDto) {
        binding.tvProfileName.text = profile.fullName?.takeIf { it.isNotBlank() } ?: "Pengguna PilahKita"
        binding.tvProfilePhone.text = profile.phone?.takeIf { it.isNotBlank() } ?: "Belum diisi"
        binding.tvProfileAddress.text = profile.address?.takeIf { it.isNotBlank() } ?: "Belum diisi"
    }

    private fun showEditProfileDialog() {
        val context = requireContext()
        val profile = currentProfile
        val primary = context.getColor(R.color.dash_primary)
        val textColor = context.getColor(R.color.dash_text)
        val mutedColor = context.getColor(R.color.dash_muted)
        val lineColor = context.getColor(R.color.dash_line)
        val fieldColor = context.getColor(R.color.dash_field)

        fun rounded(fill: Int, stroke: Int = Color.TRANSPARENT, radius: Int = 14): GradientDrawable =
            GradientDrawable().apply {
                setColor(fill)
                cornerRadius = dp(context, radius).toFloat()
                if (stroke != Color.TRANSPARENT) setStroke(dp(context, 1), stroke)
            }

        fun caption(label: String): TextView = TextView(context).apply {
            text = label
            textSize = 12f
            includeFontPadding = false
            setTextColor(mutedColor)
            setPadding(0, 0, 0, dp(context, 7))
        }

        fun sectionTitle(label: String): TextView = TextView(context).apply {
            text = label.uppercase(java.util.Locale("id", "ID"))
            textSize = 11f
            letterSpacing = 0.08f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(primary)
            setPadding(0, dp(context, 15), 0, dp(context, 11))
        }

        fun createField(
            label: String,
            hint: String,
            iconRes: Int,
            inputType: Int,
            initialValue: String,
            minLines: Int = 1
        ): Pair<TextInputLayout, TextInputEditText> {
            val input = TextInputEditText(context).apply {
                this.hint = hint
                this.inputType = inputType
                setText(initialValue)
                textSize = 14f
                includeFontPadding = false
                setMinLines(minLines)
                gravity = if (minLines > 1) Gravity.TOP else Gravity.CENTER_VERTICAL
                setTextColor(textColor)
                setHintTextColor(mutedColor)
                background = ColorDrawable(Color.TRANSPARENT)
                setPadding(
                    dp(context, 12),
                    if (minLines > 1) dp(context, 15) else dp(context, 12),
                    dp(context, 12),
                    dp(context, 12)
                )
                minHeight = if (minLines > 1) dp(context, 100) else dp(context, 58)
            }
            val wrapper = TextInputLayout(context).apply {
                setHintEnabled(false)
                boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_NONE
                setStartIconDrawable(iconRes)
                setStartIconTintList(ColorStateList.valueOf(primary))
                setStartIconContentDescription(label)
                background = rounded(fieldColor, lineColor, 14)
                clipToOutline = true
                addView(input, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ))
            }
            return wrapper to input
        }

        val dialog = BottomSheetDialog(context)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = ColorDrawable(Color.WHITE)
            clipToOutline = false
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                minOf((resources.displayMetrics.heightPixels * 0.82f).toInt(), dp(context, 680))
            )
        }

        // Header
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(context, 22), dp(context, 18), dp(context, 17), dp(context, 16))
        }
        val headerTexts = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        headerTexts.addView(TextView(context).apply {
            text = "Edit profil"
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
        })
        headerTexts.addView(TextView(context).apply {
            text = "Perbarui informasi akunmu."
            textSize = 12f
            setTextColor(mutedColor)
            setPadding(0, dp(context, 4), 0, 0)
        })
        header.addView(headerTexts)
        header.addView(TextView(context).apply {
            text = "×"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(mutedColor)
            background = rounded(fieldColor, lineColor, 22)
            layoutParams = LinearLayout.LayoutParams(dp(context, 40), dp(context, 40))
            setOnClickListener { dialog.dismiss() }
        })
        root.addView(header)
        root.addView(View(context).apply { setBackgroundColor(lineColor) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 1)))

        // Scrollable fields
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 22), dp(context, 3), dp(context, 22), dp(context, 18))
        }
        val scroll = ScrollView(context).apply {
            isFillViewport = true
            clipToPadding = false
            addView(form)
        }
        root.addView(scroll, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        form.addView(sectionTitle("Informasi pribadi"))

        form.addView(caption("Nama lengkap"))
        val nameField = createField(
            "Nama lengkap",
            "Masukkan nama lengkap",
            R.drawable.ic_field_person,
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS,
            profile?.fullName.orEmpty()
        )
        form.addView(nameField.first, profileFieldParams(context))

        form.addView(caption("Nomor telepon"))
        val phoneField = createField(
            "Nomor telepon",
            "Masukkan nomor telepon",
            R.drawable.ic_field_phone,
            InputType.TYPE_CLASS_PHONE,
            profile?.phone.orEmpty()
        )
        form.addView(phoneField.first, profileFieldParams(context))

        form.addView(caption("Alamat"))
        val addressField = createField(
            "Alamat",
            "Masukkan alamat lengkap",
            R.drawable.ic_nav_map,
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_MULTI_LINE,
            profile?.address.orEmpty(),
            minLines = 2
        )
        form.addView(addressField.first, profileFieldParams(context))

        // Fixed action row: match the Setor ke Mitra MaterialButton dimensions exactly.
        root.addView(View(context).apply { setBackgroundColor(lineColor) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 1)))
        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(context, 20), dp(context, 12), dp(context, 20), dp(context, 16))
            setBackgroundColor(Color.WHITE)
        }
        val cancelButton = MaterialButton(context).apply {
            text = "Batal"
            isAllCaps = false
            textSize = 14f
            cornerRadius = dp(context, 14)
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
            strokeColor = ColorStateList.valueOf(lineColor)
            strokeWidth = dp(context, 1)
            setTextColor(textColor)
        }
        val saveButton = MaterialButton(context).apply {
            text = "Simpan"
            isAllCaps = false
            textSize = 14f
            cornerRadius = dp(context, 14)
            backgroundTintList = ColorStateList.valueOf(primary)
            setTextColor(Color.WHITE)
        }
        actions.addView(cancelButton, LinearLayout.LayoutParams(0, dp(context, 50), 1f).apply {
            marginEnd = dp(context, 6)
        })
        actions.addView(saveButton, LinearLayout.LayoutParams(0, dp(context, 50), 1f).apply {
            marginStart = dp(context, 6)
        })
        root.addView(actions)

        // Keep both action buttons clear of Android's gesture/navigation bar.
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
            actions.setPadding(
                dp(context, 20),
                dp(context, 12),
                dp(context, 20),
                dp(context, 16) + bottomInset
            )
            insets
        }

        cancelButton.setOnClickListener { dialog.dismiss() }
        saveButton.setOnClickListener {
            val fullName = nameField.second.text?.toString()?.trim().orEmpty()
            val phoneNumber = phoneField.second.text?.toString()?.trim().orEmpty()
            val homeAddress = addressField.second.text?.toString()?.trim().orEmpty()
            if (fullName.length < 2) {
                nameField.second.error = "Nama minimal 2 karakter."
                nameField.second.requestFocus()
                return@setOnClickListener
            }
            if (phoneNumber.isNotBlank() && phoneNumber.count { it.isDigit() } < 8) {
                phoneField.second.error = "Nomor telepon minimal 8 digit."
                phoneField.second.requestFocus()
                return@setOnClickListener
            }

            saveButton.isEnabled = false
            saveButton.text = "Menyimpan..."
            saveButton.alpha = 0.75f
            viewModel.updateProfile(fullName, phoneNumber, homeAddress) { success, error ->
                if (!isAdded || _binding == null) return@updateProfile
                if (success) {
                    Toast.makeText(requireContext(), "Profil berhasil diperbarui.", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                } else {
                    saveButton.isEnabled = true
                    saveButton.text = "Simpan"
                    saveButton.alpha = 1f
                    Toast.makeText(
                        requireContext(),
                        "Gagal memperbarui profil. ${error.orEmpty().take(100)}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        dialog.setContentView(root)
        dialog.setOnShowListener {
            val sheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            sheet?.let {
                // Remove the Material BottomSheet surface shape as well as the
                // root background radius: the edit form must have square corners.
                it.background = ColorDrawable(Color.TRANSPARENT)
                it.clipToOutline = false
                val behavior = BottomSheetBehavior.from(it)
                behavior.state = BottomSheetBehavior.STATE_EXPANDED
                behavior.skipCollapsed = true
                it.layoutParams = it.layoutParams.apply {
                    height = minOf((resources.displayMetrics.heightPixels * 0.82f).toInt(), dp(context, 680))
                }
            }
            dialog.window?.let { window ->
                window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }
        }
        dialog.show()
    }

    private fun profileFieldParams(context: Context) = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply {
        bottomMargin = dp(context, 16)
    }

    private fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
