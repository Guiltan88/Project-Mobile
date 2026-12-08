package com.example.pilahkita.ui.main

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.Fragment
import com.example.pilahkita.R
import com.example.pilahkita.core.session.SessionManager
import com.example.pilahkita.core.utils.applyPilahKitaSystemBars
import com.example.pilahkita.data.repository.AuthRepository
import com.example.pilahkita.data.repository.PilahKitaRepository
import com.example.pilahkita.databinding.ActivityMainBinding
import com.example.pilahkita.ui.activity.ActivityFragment
import com.example.pilahkita.ui.auth.login.LoginActivity
import com.example.pilahkita.ui.home.HomeFragment
import com.example.pilahkita.ui.pilah.PilahFragment
import com.example.pilahkita.ui.profile.ProfileFragment
import com.example.pilahkita.ui.rewards.RewardsFragment
import com.example.pilahkita.ui.setor.SetorFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var authRepository: AuthRepository
    private lateinit var dataRepository: PilahKitaRepository
    private var pendingCategory: String? = null
    private var pendingSavedOnly = false
    private var currentTab: Int = R.id.nav_home

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyPilahKitaSystemBars(binding.mainRoot)

        sessionManager = SessionManager(this)
        authRepository = AuthRepository(sessionManager)
        dataRepository = PilahKitaRepository(this)
        if (sessionManager.getSession() == null) {
            openLogin()
            return
        }

        val selectedTab = savedInstanceState?.getInt(STATE_SELECTED_TAB) ?: R.id.nav_home
        binding.mainToolbar.inflateMenu(R.menu.menu_main_toolbar)
        binding.mainToolbar.setNavigationContentDescription("Beranda PilahKita")
        binding.mainToolbar.setNavigationOnClickListener { selectTab(R.id.nav_home) }
        binding.mainToolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_notifications) {
                showNotifications()
                true
            } else false
        }

        setupBottomNavigation(selectedTab)
        updateToolbar(selectedTab)
        if (savedInstanceState == null) showTab(selectedTab)
    }

    private data class NavDestination(val id: Int, val label: String, val icon: Int)

    private val navDestinations = listOf(
        NavDestination(R.id.nav_home, "Beranda", R.drawable.ic_nav_home),
        NavDestination(R.id.nav_pilah, "Pilah", R.drawable.ic_nav_recycle),
        NavDestination(R.id.nav_setor, "Setor", R.drawable.ic_nav_map),
        NavDestination(R.id.nav_activity, "Aktivitas", R.drawable.ic_nav_history),
        NavDestination(R.id.nav_profile, "Profil", R.drawable.ic_nav_profile)
    )

    private fun setupBottomNavigation(selectedTab: Int) {
        val nav = binding.bottomNavigation
        nav.removeAllViews()
        nav.orientation = LinearLayout.HORIZONTAL
        nav.gravity = Gravity.CENTER
        nav.clipChildren = false
        nav.clipToPadding = false

        navDestinations.forEach { destination ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                isClickable = true
                isFocusable = true
                tag = destination.id
                setPadding(dp(2), dp(3), dp(2), dp(3))
                setOnClickListener { selectTab(destination.id) }
            }

            val icon = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(23), dp(23))
                setImageResource(destination.icon)
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = destination.label
            }

            val label = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(4)
                }
                text = destination.label
                textSize = 10f
                gravity = Gravity.CENTER
                maxLines = 1
                includeFontPadding = false
                typeface = ResourcesCompat.getFont(this@MainActivity, R.font.inter_18pt_medium)
            }

            item.addView(icon)
            item.addView(label)
            nav.addView(item)
        }
        nav.visibility = View.VISIBLE
        nav.isEnabled = true
        updateBottomNavigationSelection(selectedTab)
    }

    private fun updateBottomNavigationSelection(selectedId: Int) {
        currentTab = selectedId
        val nav = binding.bottomNavigation
        for (index in 0 until nav.childCount) {
            val item = nav.getChildAt(index) as? LinearLayout ?: continue
            val selected = (item.tag as? Int) == selectedId
            val icon = item.getChildAt(0) as? ImageView ?: continue
            val label = item.getChildAt(1) as? TextView ?: continue

            item.background = if (selected) {
                ContextCompat.getDrawable(this, R.drawable.bg_nav_item_selected)
            } else null
            icon.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this, if (selected) R.color.dash_primary else R.color.dash_muted)
            )
            label.setTextColor(ContextCompat.getColor(this, if (selected) R.color.dash_primary_dark else R.color.dash_muted))
            label.alpha = if (selected) 1f else 0.92f
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    fun selectTab(itemId: Int, category: String? = null) {
        pendingCategory = category
        pendingSavedOnly = false
        updateBottomNavigationSelection(itemId)
        showTab(itemId)
    }

    fun openSavedGuides() {
        pendingSavedOnly = true
        pendingCategory = null
        updateBottomNavigationSelection(R.id.nav_pilah)
        showTab(R.id.nav_pilah)
    }

    private fun updateToolbar(itemId: Int) {
        binding.mainToolbar.title = when (itemId) {
            R.id.nav_pilah -> "Panduan Pilah"
            R.id.nav_setor -> "Setor Sampah"
            R.id.nav_activity -> "Aktivitas"
            R.id.nav_profile -> "Profil"
            else -> "PilahKita"
        }
        binding.mainToolbar.menu.findItem(R.id.action_notifications)?.isVisible = itemId == R.id.nav_home
    }

    private fun showTab(itemId: Int) {
        updateToolbar(itemId)
        val fragment: Fragment = when (itemId) {
            R.id.nav_pilah -> PilahFragment.newInstance(savedOnly = pendingSavedOnly, category = pendingCategory)
            R.id.nav_setor -> SetorFragment()
            R.id.nav_activity -> ActivityFragment()
            R.id.nav_profile -> ProfileFragment()
            else -> HomeFragment()
        }
        pendingCategory = null
        pendingSavedOnly = false
        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.fragmentContainer, fragment, itemId.toString())
            .commit()
    }


    fun openRewards() {
        updateBottomNavigationSelection(R.id.nav_home)
        binding.mainToolbar.title = "EcoPoints & Reward"
        binding.mainToolbar.menu.findItem(R.id.action_notifications)?.isVisible = true
        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.fragmentContainer, RewardsFragment(), "rewards")
            .commit()
    }

    private fun showNotifications() {
        dataRepository.loadNotifications { rows, error ->
            if (isFinishing || isDestroyed) return@loadNotifications
            if (rows.isEmpty()) {
                AlertDialog.Builder(this)
                    .setTitle("Notifikasi")
                    .setMessage(error ?: "Belum ada notifikasi untuk akunmu.")
                    .setPositiveButton("Tutup", null)
                    .show()
                return@loadNotifications
            }
            val labels = rows.map { notification ->
                val marker = if (notification.isRead) "" else "● "
                val title = notification.title ?: "Notifikasi PilahKita"
                val message = notification.message.orEmpty()
                marker + title + if (message.isBlank()) "" else "\n$message"
            }.toTypedArray()
            AlertDialog.Builder(this)
                .setTitle("Notifikasi terbaru")
                .setItems(labels) { _, index ->
                    val selected = rows[index]
                    AlertDialog.Builder(this)
                        .setTitle(selected.title ?: "Notifikasi")
                        .setMessage(selected.message ?: "Tidak ada detail.")
                        .setPositiveButton("Tutup", null)
                        .show()
                    if (!selected.isRead) {
                        dataRepository.markNotificationRead(selected.id.orEmpty()) { }
                    }
                }
                .setNegativeButton("Tutup", null)
                .show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val current = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
        if (current is RewardsFragment) {
            selectTab(R.id.nav_home)
        } else {
            super.onBackPressed()
        }
    }

    fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle("Keluar dari PilahKita?")
            .setMessage("Kamu perlu masuk kembali untuk menggunakan akun ini.")
            .setNegativeButton("Tidak", null)
            .setPositiveButton("Ya") { _, _ ->
                binding.bottomNavigation.isEnabled = false
                for (index in 0 until binding.bottomNavigation.childCount) {
                    binding.bottomNavigation.getChildAt(index).isEnabled = false
                }
                authRepository.signOut { openLogin() }
            }
            .show()
    }

    private fun openLogin() {
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(STATE_SELECTED_TAB, currentTab)
        super.onSaveInstanceState(outState)
    }

    companion object {
        private const val STATE_SELECTED_TAB = "selected_main_tab"
    }
}
