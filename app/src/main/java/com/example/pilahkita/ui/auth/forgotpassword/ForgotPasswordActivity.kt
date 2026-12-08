package com.example.pilahkita.ui.auth.forgotpassword

import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.pilahkita.R
import com.example.pilahkita.core.session.SessionManager
import com.example.pilahkita.core.utils.applyPilahKitaSystemBars
import com.example.pilahkita.data.repository.AuthRepository
import com.example.pilahkita.databinding.ActivityForgotPasswordBinding
import com.example.pilahkita.ui.auth.AuthViewModel
import com.example.pilahkita.ui.auth.AuthViewModelFactory

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding
    private lateinit var viewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyPilahKitaSystemBars(binding.forgotRoot)

        viewModel = ViewModelProvider(
            this,
            AuthViewModelFactory(AuthRepository(SessionManager(this)))
        )[AuthViewModel::class.java]

        binding.btnSendReset.setOnClickListener {
            binding.tilEmail.error = null
            val email = binding.etEmail.text?.toString()?.trim().orEmpty()
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                binding.tilEmail.error = getString(R.string.error_email_invalid)
            } else {
                viewModel.requestPasswordReset(email)
            }
        }
        binding.tvBackToLogin.setOnClickListener { finish() }

        viewModel.state.observe(this) { state ->
            binding.progressReset.visibility = if (state.isLoading) View.VISIBLE else View.GONE
            binding.btnSendReset.isEnabled = !state.isLoading
            state.error?.let {
                Toast.makeText(this, it, Toast.LENGTH_LONG).show()
                viewModel.resetState()
            }
            state.message?.let {
                Toast.makeText(this, it, Toast.LENGTH_LONG).show()
                viewModel.resetState()
            }
        }
    }
}
