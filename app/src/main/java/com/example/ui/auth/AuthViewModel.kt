package com.example.ui.auth

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.auth.AuthRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Loading : AuthUiState
    data class Success(val user: FirebaseUser?) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

class AuthViewModel(
    private val repo: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(
        repo.currentUser()?.let { AuthUiState.Success(it) } ?: AuthUiState.Idle,
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repo.authState().collect { user ->
                _uiState.value = if (user != null) {
                    AuthUiState.Success(user)
                } else if (_uiState.value is AuthUiState.Success) {
                    AuthUiState.Idle
                } else {
                    _uiState.value
                }
            }
        }
    }

    fun signIn(activityContext: Context) {
        if (_uiState.value is AuthUiState.Loading) return
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                repo.signInWithGoogle(activityContext)
                    .onSuccess { user ->
                        _uiState.value = AuthUiState.Success(user)
                    }
                    .onFailure { err ->
                        _uiState.value = if (err is GetCredentialCancellationException) {
                            AuthUiState.Idle
                        } else {
                            AuthUiState.Error(err.localizedMessage ?: "Đăng nhập Google thất bại.")
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(e.localizedMessage ?: "Đăng nhập Google thất bại.")
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repo.signOut()
            _uiState.value = AuthUiState.Idle
        }
    }

    fun deleteAccount(onResult: (Boolean) -> Unit) {
        if (_uiState.value is AuthUiState.Loading) return
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            try {
                repo.deleteAccount()
                    .onSuccess {
                        _uiState.value = AuthUiState.Idle
                        onResult(true)
                    }
                    .onFailure { err ->
                        _uiState.value = AuthUiState.Error(
                            err.localizedMessage ?: "Không thể xóa tài khoản. Vui lòng đăng nhập lại và thử lại.",
                        )
                        onResult(false)
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Error(
                    e.localizedMessage ?: "Không thể xóa tài khoản. Vui lòng đăng nhập lại và thử lại.",
                )
                onResult(false)
            }
        }
    }

    fun clearError() {
        if (_uiState.value is AuthUiState.Error) {
            _uiState.value = AuthUiState.Idle
        }
    }
}
