package com.example.pilahkita.ui.splash

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.pilahkita.core.session.SessionManager
import com.example.pilahkita.core.utils.applyPilahKitaSystemBars
import com.example.pilahkita.data.repository.AuthRepository
import com.example.pilahkita.data.remote.api.SupabaseAuthService
import com.example.pilahkita.databinding.ActivitySplashScreenBinding
import com.example.pilahkita.ui.auth.login.LoginActivity
import com.example.pilahkita.ui.main.MainActivity
import com.example.pilahkita.ui.onboarding.TutorialActivity

class SplashScreenActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashScreenBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var authRepository: AuthRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashScreenBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyPilahKitaSystemBars(binding.splashRoot)

        sessionManager = SessionManager(this)
        authRepository = AuthRepository(sessionManager, SupabaseAuthService())

        if (!sessionManager.hasSeenTutorial()) {
            openScreen(TutorialActivity::class.java)
            return
        }

        authRepository.restoreSession { isAuthenticated ->
            if (isFinishing || isDestroyed) return@restoreSession
            if (isAuthenticated) {
                openScreen(MainActivity::class.java)
            } else {
                openScreen(LoginActivity::class.java)
            }
        }
    }

    private fun openScreen(destination: Class<*>) {
        startActivity(Intent(this, destination))
        finish()
    }
}
