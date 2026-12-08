package com.example.pilahkita.ui.auth.login

import android.content.Intent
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
import com.example.pilahkita.databinding.ActivityLoginBinding
import com.example.pilahkita.ui.auth.AuthViewModel
import com.example.pilahkita.ui.auth.AuthViewModelFactory
import com.example.pilahkita.ui.auth.forgotpassword.ForgotPasswordActivity
import com.example.pilahkita.ui.auth.register.RegisterActivity
import com.example.pilahkita.ui.main.MainActivity

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var viewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyPilahKitaSystemBars(binding.loginRoot)

        val repository = AuthRepository(SessionManager(this))
        viewModel = ViewModelProvider(this, AuthViewModelFactory(repository))[AuthViewModel::class.java]

        binding.btnLogin.setOnClickListener { submitLogin() }
        binding.tvGoRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        binding.tvForgotPassword.setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        viewModel.state.observe(this) { state ->
            binding.progressLogin.visibility = if (state.isLoading) View.VISIBLE else View.GONE
            binding.btnLogin.isEnabled = !state.isLoading

            state.error?.let { showToast(it) }
            state.message?.let { message ->
                showToast(message)
                if (state.isAuthenticated) {
                    viewModel.resetState()
                    startActivity(
                        Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                    )
                    finish()
                }
            }
        }
    }

    private fun submitLogin() {
        binding.tilEmail.error = null
        binding.tilPassword.error = null

        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()

        if (email.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = getString(R.string.error_email_invalid)
            return
        }
        if (password.isBlank()) {
            binding.tilPassword.error = getString(R.string.error_password_required)
            return
        }
        viewModel.signIn(email, password)
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
