package com.example.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DashboardSnapshotDao
import com.example.data.local.DashboardSnapshotEntity
import com.example.data.models.DashboardSummary
import com.example.data.models.Discount
import com.example.data.models.SyncStatusInfo
import com.example.data.models.Tenant
import com.example.data.models.TenantState
import com.example.data.repository.DiscountRepository
import com.example.data.repository.SyncEngine
import com.example.data.repository.TenantRepository
import com.example.utils.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DashboardViewModel(
  private val tenantRepository: TenantRepository,
  private val discountRepository: DiscountRepository,
  private val syncEngine: SyncEngine,
  private val snapshotDao: DashboardSnapshotDao? = null,
) : ViewModel() {

  private val _selectedMonth = MutableStateFlow(Formatters.currentMonthKey())
  val selectedMonth: StateFlow<String> = _selectedMonth.asStateFlow()

  val tenantsFlow: StateFlow<List<Tenant>> =
    combine(tenantRepository.tenantsFlow, _selectedMonth) { tenants, month ->
        tenants.filter { Formatters.getMonthKey(it.createdAt) == month }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  val discountsFlow: StateFlow<List<Discount>> =
    combine(discountRepository.discountsFlow, _selectedMonth) { discounts, month ->
        discounts.filter { Formatters.getMonthKey(it.createdAt) == month }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  val summaryFlow: StateFlow<DashboardSummary> =
    combine(tenantRepository.tenantsFlow, discountRepository.discountsFlow, _selectedMonth) {
        allTenants,
        allDiscounts,
        month ->
        val tenants = allTenants.filter { Formatters.getMonthKey(it.createdAt) == month }
        val discounts = allDiscounts.filter { Formatters.getMonthKey(it.createdAt) == month }
        val paidTenants = tenants.filter { it.state == TenantState.PAID }
        val unpaidTenants = tenants.filter { it.state == TenantState.UNPAID }
        val paidTotal = paidTenants.sumOf { it.price }
        val unpaidTotal = unpaidTenants.sumOf { it.price }
        val totalRent = paidTotal + unpaidTotal
        val discountsTotal = discounts.sumOf { it.price }
        val netRevenue = paidTotal - discountsTotal

        DashboardSummary(
          totalRentAmount = totalRent,
          totalTenantsCount = tenants.size,
          paidRentAmount = paidTotal,
          paidTenantsCount = paidTenants.size,
          unpaidRentAmount = unpaidTotal,
          unpaidTenantsCount = unpaidTenants.size,
          totalDiscountsAmount = discountsTotal,
          discountsCount = discounts.size,
          netRevenue = netRevenue,
          isLoading = false,
        )
      }
      .onEach { summary ->
        if (_selectedMonth.value == Formatters.currentMonthKey()) {
          snapshotDao?.upsert(
            DashboardSnapshotEntity(
              id = 1,
              totalRentAmount = summary.totalRentAmount,
              totalTenantsCount = summary.totalTenantsCount,
              paidRentAmount = summary.paidRentAmount,
              paidTenantsCount = summary.paidTenantsCount,
              unpaidRentAmount = summary.unpaidRentAmount,
              unpaidTenantsCount = summary.unpaidTenantsCount,
              totalDiscountsAmount = summary.totalDiscountsAmount,
              discountsCount = summary.discountsCount,
              netRevenue = summary.netRevenue,
              updatedAtMillis = System.currentTimeMillis(),
            )
          )
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardSummary(isLoading = true),
      )

  val syncStatusFlow: StateFlow<SyncStatusInfo> =
    syncEngine.syncStatusFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = SyncStatusInfo(),
    )

  fun previousMonth() {
    _selectedMonth.update { current -> Formatters.shiftMonthKey(current, -1L) }
  }

  fun nextMonth() {
    val currentMonth = Formatters.currentMonthKey()
    _selectedMonth.update { selected ->
      if (selected < currentMonth) Formatters.shiftMonthKey(selected, 1L) else selected
    }
  }

  fun goToCurrentMonth() {
    _selectedMonth.value = Formatters.currentMonthKey()
  }

  fun triggerSync() {
    viewModelScope.launch { syncEngine.syncAll() }
  }

  class Factory(
    private val tenantRepository: TenantRepository,
    private val discountRepository: DiscountRepository,
    private val syncEngine: SyncEngine,
    private val snapshotDao: DashboardSnapshotDao? = null,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return DashboardViewModel(tenantRepository, discountRepository, syncEngine, snapshotDao) as T
    }
  }
}
