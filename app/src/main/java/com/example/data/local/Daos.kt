package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TenantDao {
  @Query("SELECT * FROM tenants WHERE isDeleted = 0 ORDER BY createdAt DESC, updatedAtMillis DESC")
  fun observeActiveTenants(): Flow<List<TenantEntity>>

  @Query("SELECT * FROM tenants WHERE isDeleted = 0")
  suspend fun getActiveTenantsOnce(): List<TenantEntity>

  @Query("SELECT * FROM tenants")
  suspend fun getAllTenantsIncludingDeleted(): List<TenantEntity>

  @Query("SELECT * FROM tenants WHERE localId = :localId LIMIT 1")
  suspend fun getByLocalId(localId: String): TenantEntity?

  @Query("SELECT * FROM tenants WHERE remoteId = :remoteId LIMIT 1")
  suspend fun getByRemoteId(remoteId: Long): TenantEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: TenantEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(entities: List<TenantEntity>)

  @Query("DELETE FROM tenants WHERE localId = :localId")
  suspend fun deleteByLocalId(localId: String)

  @Query("DELETE FROM tenants WHERE syncState = 'SYNCED' AND remoteId NOT IN (:activeRemoteIds)")
  suspend fun deleteSyncedNotIn(activeRemoteIds: List<Long>)

  @Query("DELETE FROM tenants WHERE syncState = 'SYNCED'")
  suspend fun deleteAllSynced()
}

@Dao
interface DiscountDao {
  @Query("SELECT * FROM discounts WHERE isDeleted = 0 ORDER BY createdAt DESC, updatedAtMillis DESC")
  fun observeActiveDiscounts(): Flow<List<DiscountEntity>>

  @Query("SELECT * FROM discounts WHERE isDeleted = 0")
  suspend fun getActiveDiscountsOnce(): List<DiscountEntity>

  @Query("SELECT * FROM discounts")
  suspend fun getAllDiscountsIncludingDeleted(): List<DiscountEntity>

  @Query("SELECT * FROM discounts WHERE localId = :localId LIMIT 1")
  suspend fun getByLocalId(localId: String): DiscountEntity?

  @Query("SELECT * FROM discounts WHERE remoteId = :remoteId LIMIT 1")
  suspend fun getByRemoteId(remoteId: Long): DiscountEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: DiscountEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(entities: List<DiscountEntity>)

  @Query("DELETE FROM discounts WHERE localId = :localId")
  suspend fun deleteByLocalId(localId: String)

  @Query("DELETE FROM discounts WHERE syncState = 'SYNCED' AND remoteId NOT IN (:activeRemoteIds)")
  suspend fun deleteSyncedNotIn(activeRemoteIds: List<Long>)

  @Query("DELETE FROM discounts WHERE syncState = 'SYNCED'")
  suspend fun deleteAllSynced()
}

@Dao
interface PendingOperationDao {
  @Query("SELECT COUNT(*) FROM pending_operations")
  fun observePendingCount(): Flow<Int>

  @Query("SELECT COUNT(*) FROM pending_operations")
  suspend fun getPendingCountOnce(): Int

  @Query("SELECT COUNT(*) FROM pending_operations WHERE entityType = :entityType")
  suspend fun getPendingCountForType(entityType: String): Int

  @Query("SELECT * FROM pending_operations ORDER BY createdAtMillis ASC, id ASC")
  suspend fun getAllOrdered(): List<PendingOperationEntity>

  @Query(
    "SELECT * FROM pending_operations WHERE entityType = :entityType AND localRecordId = :localRecordId ORDER BY id ASC"
  )
  suspend fun getForRecord(entityType: String, localRecordId: String): List<PendingOperationEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(op: PendingOperationEntity): Long

  @Update
  suspend fun update(op: PendingOperationEntity)

  @Query("DELETE FROM pending_operations WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM pending_operations WHERE entityType = :entityType AND localRecordId = :localRecordId")
  suspend fun deleteForRecord(entityType: String, localRecordId: String)

  @Transaction
  suspend fun enqueueOrCoalesce(op: PendingOperationEntity) {
    val existing = getForRecord(op.entityType, op.localRecordId)
    when (op.operationType) {
      "CREATE" -> {
        if (existing.none { it.operationType == "CREATE" }) {
          insert(op)
        }
      }
      "UPDATE" -> {
        val pendingCreate = existing.firstOrNull { it.operationType == "CREATE" }
        if (pendingCreate != null) {
          // Record hasn't been created on server yet; update its CREATE payload instead.
          update(pendingCreate.copy(payloadJson = op.payloadJson, createdAtMillis = op.createdAtMillis))
        } else {
          val pendingUpdate = existing.firstOrNull { it.operationType == "UPDATE" }
          if (pendingUpdate != null) {
            update(
              pendingUpdate.copy(
                payloadJson = op.payloadJson,
                remoteRecordId = op.remoteRecordId ?: pendingUpdate.remoteRecordId,
                createdAtMillis = op.createdAtMillis,
              )
            )
          } else {
            insert(op)
          }
        }
      }
      "DELETE" -> {
        val pendingCreate = existing.firstOrNull { it.operationType == "CREATE" }
        if (pendingCreate != null) {
          // Never synced to server: cancel all pending ops for this record.
          deleteForRecord(op.entityType, op.localRecordId)
        } else {
          // Replace any pending UPDATE with a single DELETE.
          deleteForRecord(op.entityType, op.localRecordId)
          insert(op)
        }
      }
      else -> insert(op)
    }
  }
}

@Dao
interface DashboardSnapshotDao {
  @Query("SELECT * FROM dashboard_snapshot WHERE id = 1 LIMIT 1")
  fun observeSnapshot(): Flow<DashboardSnapshotEntity?>

  @Query("SELECT * FROM dashboard_snapshot WHERE id = 1 LIMIT 1")
  suspend fun getSnapshotOnce(): DashboardSnapshotEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(snapshot: DashboardSnapshotEntity)
}
