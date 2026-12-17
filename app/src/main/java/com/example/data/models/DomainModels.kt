package com.example.data.models

enum class TenantState(val apiValue: String, val arabicLabel: String) {
  PAID("paid", "مدفوع"),
  UNPAID("unpaid", "غير مدفوع");

  companion object {
    fun fromApi(raw: String?): TenantState {
      val normalized = raw?.trim()?.lowercase() ?: ""
      return when {
        normalized == "paid" || normalized == "مدفوع" || normalized == "1" || normalized == "true" -> PAID
        else -> UNPAID
      }
    }
  }
}

enum class RecordSyncState {
  SYNCED,
  PENDING_CREATE,
  PENDING_UPDATE,
  PENDING_DELETE,
}

data class Tenant(
  val localId: String,
  val remoteId: Long?,
  val name: String,
  val price: Double,
  val state: TenantState,
  val createdAt: String,
  val syncState: RecordSyncState,
  val updatedAtMillis: Long,
)

data class Discount(
  val localId: String,
  val remoteId: Long?,
  val name: String,
  val price: Double,
  val createdAt: String,
  val syncState: RecordSyncState,
  val updatedAtMillis: Long,
)

data class DashboardSummary(
  val totalRentAmount: Double = 0.0,
  val totalTenantsCount: Int = 0,
  val paidRentAmount: Double = 0.0,
  val paidTenantsCount: Int = 0,
  val unpaidRentAmount: Double = 0.0,
  val unpaidTenantsCount: Int = 0,
  val totalDiscountsAmount: Double = 0.0,
  val discountsCount: Int = 0,
  val netRevenue: Double = 0.0,
  val isLoading: Boolean = true,
)

enum class ConnectionSyncState {
  CONNECTED,
  OFFLINE,
  PENDING_SYNC,
  SYNCING,
  FAILED,
}

data class SyncStatusInfo(
  val state: ConnectionSyncState = ConnectionSyncState.OFFLINE,
  val pendingCount: Int = 0,
  val lastServerContactMillis: Long? = null,
  val lastSyncTimeMillis: Long? = null,
  val lastErrorMessage: String? = null,
)

data class UserSession(
  val token: String? = null,
  val username: String = "",
  val displayName: String = "",
  val savedAtMillis: Long = 0L,
) {
  val isAuthenticated: Boolean
    get() = !token.isNullOrBlank()

  val hasServerToken: Boolean
    get() = !token.isNullOrBlank()

  val effectiveUserName: String
    get() = displayName.ifBlank { username }.ifBlank { "المستخدم" }
}

data class ShareLink(
  val id: String,
  val token: String,
  val url: String,
  val createdAt: String,
  val isActive: Boolean,
  val isPermanent: Boolean,
  val expiresAt: String?,
)
