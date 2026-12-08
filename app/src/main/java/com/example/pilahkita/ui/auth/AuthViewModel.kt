package com.example.pilahkita.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.pilahkita.data.repository.AuthRepository
import com.example.pilahkita.data.repository.AuthResult

data class AuthUiState(
    val isLoading: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val isAuthenticated: Boolean = false
)

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _state = MutableLiveData(AuthUiState())
    val state: LiveData<AuthUiState> = _state

    fun signIn(email: String, password: String) {
        _state.value = AuthUiState(isLoading = true)
        repository.signIn(email, password, ::handleResult)
    }

    fun signUp(fullName: String, email: String, phone: String, password: String) {
        _state.value = AuthUiState(isLoading = true)
        repository.signUp(fullName, email, phone, password, ::handleResult)
    }

    fun requestPasswordReset(email: String) {
        _state.value = AuthUiState(isLoading = true)
        repository.requestPasswordReset(email, ::handleResult)
    }

    private fun handleResult(result: AuthResult) {
        _state.value = when (result) {
            is AuthResult.Authenticated -> AuthUiState(
                message = "Berhasil masuk ke PilahKita.",
                isAuthenticated = true
            )
            is AuthResult.EmailConfirmationRequired -> AuthUiState(
                message = "Pendaftaran berhasil. Periksa email ${result.email.orEmpty()} untuk melakukan verifikasi sebelum masuk."
            )
            is AuthResult.Message -> AuthUiState(message = result.text)
            is AuthResult.Error -> AuthUiState(error = result.text)
        }
    }

    fun resetState() {
        _state.value = AuthUiState()
    }
}
