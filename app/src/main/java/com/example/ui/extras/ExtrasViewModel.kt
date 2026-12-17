package com.example.ui.extras

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.models.ShareLink
import com.example.data.repository.ShareRepository
import com.example.data.repository.ShareResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExtrasUiState(
  val links: List<ShareLink> = emptyList(),
  val isLoading: Boolean = false,
  val isCreating: Boolean = false,
  val revokingId: String? = null,
  val statusMessage: String? = null,
  val isErrorStatus: Boolean = false,
  val hasLoadedOnce: Boolean = false,
)

class ExtrasViewModel(private val shareRepository: ShareRepository) : ViewModel() {
  private val _uiState = MutableStateFlow(ExtrasUiState())
  val uiState: StateFlow<ExtrasUiState> = _uiState.asStateFlow()

  fun loadShareLinks(clearStatusFirst: Boolean = false) {
    if (_uiState.value.isLoading) return
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isLoading = true,
          statusMessage = if (clearStatusFirst) null else it.statusMessage,
          isErrorStatus = if (clearStatusFirst) false else it.isErrorStatus,
        )
      }
      when (val result = shareRepository.fetchShareLinks()) {
        is ShareResult.Success -> {
          _uiState.update {
            it.copy(
              links = result.data,
              isLoading = false,
              hasLoadedOnce = true,
            )
          }
        }
        is ShareResult.Unauthorized -> {
          _uiState.update { it.copy(isLoading = false) }
        }
        is ShareResult.Error -> {
          _uiState.update {
            it.copy(
              isLoading = false,
              hasLoadedOnce = true,
              statusMessage = result.message,
              isErrorStatus = true,
            )
          }
        }
      }
    }
  }

  fun createShareLink(onLinkReady: (String) -> Unit) {
    if (_uiState.value.isCreating) return
    viewModelScope.launch {
      _uiState.update { it.copy(isCreating = true, statusMessage = null, isErrorStatus = false) }
      when (val result = shareRepository.createReadOnlyShareLink()) {
        is ShareResult.Success -> {
          _uiState.update {
            it.copy(
              isCreating = false,
              statusMessage = "تم إنشاء رابط دائم للعرض فقط.",
              isErrorStatus = false,
            )
          }
          onLinkReady(result.data.url)
          loadShareLinks(clearStatusFirst = false)
        }
        is ShareResult.Unauthorized -> {
          _uiState.update { it.copy(isCreating = false) }
        }
        is ShareResult.Error -> {
          _uiState.update {
            it.copy(
              isCreating = false,
              statusMessage = result.message,
              isErrorStatus = true,
            )
          }
        }
      }
    }
  }

  fun revokeShareLink(link: ShareLink) {
    val targetId = link.id.ifBlank { link.token }
    if (targetId.isBlank() || _uiState.value.revokingId != null) return
    viewModelScope.launch {
      _uiState.update { it.copy(revokingId = targetId, statusMessage = null, isErrorStatus = false) }
      when (val result = shareRepository.revokeShareLink(targetId)) {
        is ShareResult.Success -> {
          _uiState.update {
            it.copy(
              revokingId = null,
              statusMessage = "تم إلغاء الرابط.",
              isErrorStatus = false,
            )
          }
          loadShareLinks(clearStatusFirst = false)
        }
        is ShareResult.Unauthorized -> {
          _uiState.update { it.copy(revokingId = null) }
        }
        is ShareResult.Error -> {
          _uiState.update {
            it.copy(
              revokingId = null,
              statusMessage = result.message,
              isErrorStatus = true,
            )
          }
        }
      }
    }
  }

  fun showStatus(message: String, isError: Boolean = false) {
    _uiState.update { it.copy(statusMessage = message, isErrorStatus = isError) }
  }

  class Factory(private val shareRepository: ShareRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return ExtrasViewModel(shareRepository) as T
    }
  }
}
