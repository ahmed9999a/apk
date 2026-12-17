package com.example.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
  LOGIN,
  SIGN_UP,
}

data class LoginUiState(
  val mode: AuthMode = AuthMode.LOGIN,
  val username: String = "",
  val password: String = "",
  val isLoading: Boolean = false,
  val errorMessage: String? = null,
  val successMessage: String? = null,
)

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {
  private val _uiState = MutableStateFlow(LoginUiState())
  val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

  fun setMode(mode: AuthMode) {
    _uiState.update {
      it.copy(
        mode = mode,
        errorMessage = null,
        successMessage = null,
      )
    }
  }

  fun onUsernameChange(value: String) {
    _uiState.update { it.copy(username = value, errorMessage = null) }
  }

  fun onPasswordChange(value: String) {
    _uiState.update { it.copy(password = value, errorMessage = null) }
  }

  fun submit(onLoginSuccess: () -> Unit) {
    if (_uiState.value.mode == AuthMode.LOGIN) {
      submitLogin(onLoginSuccess)
    } else {
      submitSignUp()
    }
  }

  private fun submitLogin(onLoginSuccess: () -> Unit) {
    val current = _uiState.value
    if (current.isLoading) return

    val username = current.username.trim()
    val password = current.password
    if (username.isEmpty()) {
      _uiState.update { it.copy(errorMessage = "يرجى إدخال اسم المستخدم") }
      return
    }
    if (password.isEmpty()) {
      _uiState.update { it.copy(errorMessage = "يرجى إدخال كلمة المرور") }
      return
    }

    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isLoading = true,
          errorMessage = null,
          successMessage = null,
        )
      }
      when (val result = authRepository.login(username, password)) {
        is AuthResult.Success -> {
          _uiState.update { it.copy(isLoading = false, password = "") }
          onLoginSuccess()
        }
        is AuthResult.InvalidCredentials -> {
          _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
        }
        is AuthResult.ServerUnreachable -> {
          _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
        }
        is AuthResult.Error,
        is AuthResult.SignUpSuccess -> {
          val msg = (result as? AuthResult.Error)?.message ?: "حدث خطأ غير متوقع"
          _uiState.update { it.copy(isLoading = false, errorMessage = msg) }
        }
      }
    }
  }

  private fun submitSignUp() {
    val current = _uiState.value
    if (current.isLoading) return

    val username = current.username.trim()
    val password = current.password
    if (username.length !in 5..11) {
      _uiState.update { it.copy(errorMessage = "يجب أن يكون اسم المستخدم بين 5 و 11 حرفاً") }
      return
    }
    if (password.length < 8) {
      _uiState.update { it.copy(errorMessage = "يجب أن تكون كلمة المرور 8 أحرف على الأقل") }
      return
    }

    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isLoading = true,
          errorMessage = null,
          successMessage = null,
        )
      }
      when (val result = authRepository.signUp(username, password)) {
        is AuthResult.SignUpSuccess -> {
          _uiState.update {
            it.copy(
              isLoading = false,
              mode = AuthMode.LOGIN,
              username = username,
              password = password,
              successMessage = result.message,
              errorMessage = null,
            )
          }
        }
        is AuthResult.ServerUnreachable -> {
          _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
        }
        is AuthResult.Error,
        is AuthResult.InvalidCredentials,
        is AuthResult.Success -> {
          val msg =
            when (result) {
              is AuthResult.Error -> result.message
              is AuthResult.InvalidCredentials -> result.message
              else -> "تعذر إنشاء الحساب"
            }
          _uiState.update { it.copy(isLoading = false, errorMessage = msg) }
        }
      }
    }
  }

  class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return AuthViewModel(authRepository) as T
    }
  }
}
