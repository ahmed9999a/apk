package com.example.ui.tenants

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.models.Tenant
import com.example.data.models.TenantState
import com.example.data.repository.TenantRepository
import com.example.utils.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TenantSearchType(val label: String) {
  NAME("الاسم"),
  DATE("التاريخ"),
  AMOUNT("المبلغ"),
  STATE("الحالة"),
}

data class TenantsFilterState(
  val searchType: TenantSearchType = TenantSearchType.NAME,
  val query: String = "",
  val stateFilter: TenantState? = null,
)

class TenantsViewModel(private val tenantRepository: TenantRepository) : ViewModel() {
  private val _selectedMonth = MutableStateFlow(Formatters.currentMonthKey())
  private val _filterState = MutableStateFlow(TenantsFilterState())
  val filterState: StateFlow<TenantsFilterState> = _filterState

  private val _isSaving = MutableStateFlow(false)
  val isSaving: StateFlow<Boolean> = _isSaving

  val filteredTenantsFlow: StateFlow<List<Tenant>> =
    combine(tenantRepository.tenantsFlow, _selectedMonth, _filterState) { tenants, month, filter ->
        tenants
          .filter { Formatters.getMonthKey(it.createdAt) == month }
          .filter { tenant ->
            when (filter.searchType) {
              TenantSearchType.NAME -> {
                val q = filter.query.trim()
                q.isEmpty() || tenant.name.contains(q, ignoreCase = true)
              }
              TenantSearchType.DATE -> {
                val q = filter.query.trim()
                q.isEmpty() || tenant.createdAt.contains(q, ignoreCase = true)
              }
              TenantSearchType.AMOUNT -> {
                val q = filter.query.trim()
                q.isEmpty() ||
                  tenant.price.toString().contains(q) ||
                  tenant.price.toLong().toString().contains(q)
              }
              TenantSearchType.STATE -> {
                filter.stateFilter == null || tenant.state == filter.stateFilter
              }
            }
          }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  fun setSelectedMonth(monthKey: String) {
    _selectedMonth.value = monthKey
  }

  fun setSearchType(type: TenantSearchType) {
    _filterState.update {
      it.copy(
        searchType = type,
        query = if (type == TenantSearchType.STATE) "" else it.query,
        stateFilter = if (type != TenantSearchType.STATE) null else it.stateFilter,
      )
    }
  }

  fun setQuery(query: String) {
    _filterState.update { it.copy(query = query) }
  }

  fun setStateFilter(state: TenantState?) {
    _filterState.update { current ->
      val next = if (current.stateFilter == state) null else state
      current.copy(stateFilter = next)
    }
  }

  fun clearFilters() {
    _filterState.value = TenantsFilterState()
  }

  fun saveTenant(
    editingLocalId: String?,
    name: String,
    price: Double,
    state: TenantState,
    createdAt: String,
    onDone: () -> Unit,
  ) {
    if (_isSaving.value) return
    viewModelScope.launch {
      _isSaving.value = true
      try {
        if (editingLocalId == null) {
          tenantRepository.createTenant(name, price, state, createdAt)
        } else {
          tenantRepository.updateTenant(editingLocalId, name, price, state, createdAt)
        }
        onDone()
      } finally {
        _isSaving.value = false
      }
    }
  }

  fun deleteTenant(localId: String) {
    viewModelScope.launch { tenantRepository.deleteTenant(localId) }
  }

  class Factory(private val tenantRepository: TenantRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return TenantsViewModel(tenantRepository) as T
    }
  }
}
