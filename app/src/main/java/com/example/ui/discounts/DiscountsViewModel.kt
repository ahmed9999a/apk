package com.example.ui.discounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.models.Discount
import com.example.data.repository.DiscountRepository
import com.example.utils.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DiscountsViewModel(private val discountRepository: DiscountRepository) : ViewModel() {
  private val _selectedMonth = MutableStateFlow(Formatters.currentMonthKey())

  val discountsFlow: StateFlow<List<Discount>> =
    combine(discountRepository.discountsFlow, _selectedMonth) { discounts, month ->
        discounts.filter { Formatters.getMonthKey(it.createdAt) == month }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  private val _isSaving = MutableStateFlow(false)
  val isSaving: StateFlow<Boolean> = _isSaving

  fun setSelectedMonth(monthKey: String) {
    _selectedMonth.value = monthKey
  }

  fun createDiscount(name: String, price: Double, createdAt: String, onDone: () -> Unit) {
    if (_isSaving.value) return
    viewModelScope.launch {
      _isSaving.value = true
      try {
        discountRepository.createDiscount(name, price, createdAt)
        onDone()
      } finally {
        _isSaving.value = false
      }
    }
  }

  fun deleteDiscount(localId: String) {
    viewModelScope.launch { discountRepository.deleteDiscount(localId) }
  }

  class Factory(private val discountRepository: DiscountRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return DiscountsViewModel(discountRepository) as T
    }
  }
}
