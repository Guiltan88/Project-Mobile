package com.example.pilahkita.ui.onboarding

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.pilahkita.R
import com.example.pilahkita.core.session.SessionManager
import com.example.pilahkita.core.utils.applyPilahKitaSystemBars
import com.example.pilahkita.databinding.ActivityTutorialBinding
import com.example.pilahkita.ui.auth.login.LoginActivity

class TutorialActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTutorialBinding
    private val sessionManager by lazy { SessionManager(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTutorialBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyPilahKitaSystemBars(binding.tutorialRoot)

        binding.viewPagerTutorial.adapter = TutorialPagerAdapter(this)
        binding.viewPagerTutorial.offscreenPageLimit = 1
        createDots()
        updatePage(0)

        binding.viewPagerTutorial.registerOnPageChangeCallback(
            object : androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    updatePage(position)
                }
            }
        )

        binding.btnSkip.setOnClickListener { finishTutorial() }
        binding.btnNext.setOnClickListener {
            val current = binding.viewPagerTutorial.currentItem
            if (current < 2) {
                binding.viewPagerTutorial.currentItem = current + 1
            } else {
                finishTutorial()
            }
        }
    }

    private fun createDots() {
        binding.layoutDots.removeAllViews()
        repeat(3) {
            val dot = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    dp(8),
                    dp(8)
                ).apply { setMargins(dp(5), 0, dp(5), 0) }
            }
            binding.layoutDots.addView(dot)
        }
    }

    private fun updatePage(position: Int) {
        for (index in 0 until binding.layoutDots.childCount) {
            val dot = binding.layoutDots.getChildAt(index)
            dot.background = ContextCompat.getDrawable(
                this,
                if (index == position) R.drawable.bg_dot_selected
                else R.drawable.bg_dot_unselected
            )
            val params = dot.layoutParams
            params.width = if (index == position) dp(22) else dp(8)
            params.height = dp(8)
            dot.layoutParams = params
        }
        binding.btnNext.setText(
            if (position == 2) R.string.tutorial_start else R.string.tutorial_next
        )
    }

    private fun finishTutorial() {
        sessionManager.markTutorialSeen()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
