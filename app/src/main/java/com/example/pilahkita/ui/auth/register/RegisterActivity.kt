package com.example.pilahkita.ui.auth.register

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
import com.example.pilahkita.databinding.ActivityRegisterBinding
import com.example.pilahkita.ui.auth.AuthViewModel
import com.example.pilahkita.ui.auth.AuthViewModelFactory
import com.example.pilahkita.ui.main.MainActivity

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var viewModel: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyPilahKitaSystemBars(binding.registerRoot)

        val repository = AuthRepository(SessionManager(this))
        viewModel = ViewModelProvider(this, AuthViewModelFactory(repository))[AuthViewModel::class.java]

        binding.btnRegister.setOnClickListener { submitRegistration() }
        binding.tvGoLogin.setOnClickListener { finish() }

        viewModel.state.observe(this) { state ->
            binding.progressRegister.visibility = if (state.isLoading) View.VISIBLE else View.GONE
            binding.btnRegister.isEnabled = !state.isLoading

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
                } else if (!state.isLoading) {
                    // Return to the LoginActivity already underneath this screen.
                    viewModel.resetState()
                    finish()
                }
            }
        }
    }

    private fun submitRegistration() {
        clearErrors()

        val fullName = binding.etFullName.text?.toString()?.trim().orEmpty()
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val phone = binding.etPhone.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        val confirmPassword = binding.etConfirmPassword.text?.toString().orEmpty()

        if (fullName.length < 2) {
            binding.tilFullName.error = getString(R.string.error_name_required)
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = getString(R.string.error_email_invalid)
            return
        }
        if (phone.filter { it.isDigit() }.length < 8) {
            binding.tilPhone.error = getString(R.string.error_phone_invalid)
            return
        }
        if (password.length < 8) {
            binding.tilPassword.error = getString(R.string.error_password_minimum)
            return
        }
        if (password != confirmPassword) {
            binding.tilConfirmPassword.error = getString(R.string.error_password_mismatch)
            return
        }
        if (!binding.cbTerms.isChecked) {
            showToast(getString(R.string.error_terms_required))
            return
        }

        viewModel.signUp(fullName, email, phone, password)
    }

    private fun clearErrors() {
        binding.tilFullName.error = null
        binding.tilEmail.error = null
        binding.tilPhone.error = null
        binding.tilPassword.error = null
        binding.tilConfirmPassword.error = null
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
