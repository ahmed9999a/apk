package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.models.Discount
import com.example.data.models.RecordSyncState
import com.example.data.models.Tenant
import com.example.data.models.TenantState

@Entity(tableName = "tenants")
data class TenantEntity(
  @PrimaryKey val localId: String,
  val remoteId: Long? = null,
  val name: String,
  val price: Double,
  val state: String,
  val createdAt: String,
  val syncState: String = RecordSyncState.SYNCED.name,
  val updatedAtMillis: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
) {
  fun toDomain(): Tenant =
    Tenant(
      localId = localId,
      remoteId = remoteId,
      name = name,
      price = price,
      state = TenantState.fromApi(state),
      createdAt = createdAt,
      syncState = runCatching { RecordSyncState.valueOf(syncState) }.getOrDefault(RecordSyncState.SYNCED),
      updatedAtMillis = updatedAtMillis,
    )
}

@Entity(tableName = "discounts")
data class DiscountEntity(
  @PrimaryKey val localId: String,
  val remoteId: Long? = null,
  val name: String,
  val price: Double,
  val createdAt: String,
  val syncState: String = RecordSyncState.SYNCED.name,
  val updatedAtMillis: Long = System.currentTimeMillis(),
  val isDeleted: Boolean = false,
) {
  fun toDomain(): Discount =
    Discount(
      localId = localId,
      remoteId = remoteId,
      name = name,
      price = price,
      createdAt = createdAt,
      syncState = runCatching { RecordSyncState.valueOf(syncState) }.getOrDefault(RecordSyncState.SYNCED),
      updatedAtMillis = updatedAtMillis,
    )
}

@Entity(tableName = "pending_operations")
data class PendingOperationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val entityType: String, // "TENANT" or "DISCOUNT"
  val operationType: String, // "CREATE", "UPDATE", "DELETE"
  val localRecordId: String,
  val remoteRecordId: Long? = null,
  val payloadJson: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
  val retryCount: Int = 0,
  val lastError: String? = null,
)

@Entity(tableName = "dashboard_snapshot")
data class DashboardSnapshotEntity(
  @PrimaryKey val id: Int = 1,
  val totalRentAmount: Double = 0.0,
  val totalTenantsCount: Int = 0,
  val paidRentAmount: Double = 0.0,
  val paidTenantsCount: Int = 0,
  val unpaidRentAmount: Double = 0.0,
  val unpaidTenantsCount: Int = 0,
  val totalDiscountsAmount: Double = 0.0,
  val discountsCount: Int = 0,
  val netRevenue: Double = 0.0,
  val updatedAtMillis: Long = System.currentTimeMillis(),
)
