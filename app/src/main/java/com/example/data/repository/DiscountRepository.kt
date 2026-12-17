package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.api.DiscountRequest
import com.example.data.local.AppDatabase
import com.example.data.local.DiscountEntity
import com.example.data.local.PendingOperationEntity
import com.example.data.models.Discount
import com.example.data.models.RecordSyncState
import com.example.sync.SyncScheduler
import com.example.utils.Formatters
import com.squareup.moshi.Moshi
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class DiscountRepository(
  private val context: Context,
  private val database: AppDatabase,
  private val syncEngine: SyncEngine,
  moshi: Moshi,
) {
  private val discountDao = database.discountDao()
  private val pendingDao = database.pendingOperationDao()
  private val requestAdapter = moshi.adapter(DiscountRequest::class.java)
  private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  val discountsFlow: Flow<List<Discount>> =
    discountDao.observeActiveDiscounts().map { list -> list.map { it.toDomain() } }

  suspend fun createDiscount(name: String, price: Double, createdAt: String): Discount {
    val cleanDate = Formatters.cleanApiDate(createdAt)
    val now = System.currentTimeMillis()
    val localId = "local_discount_${UUID.randomUUID()}"
    val entity =
      DiscountEntity(
        localId = localId,
        remoteId = null,
        name = name.trim(),
        price = price,
        createdAt = cleanDate,
        syncState = RecordSyncState.PENDING_CREATE.name,
        updatedAtMillis = now,
        isDeleted = false,
      )
    val payload =
      requestAdapter.toJson(
        DiscountRequest(
          name = entity.name,
          price = entity.price,
          created_at = entity.createdAt,
        )
      )

    database.withTransaction {
      discountDao.upsert(entity)
      pendingDao.enqueueOrCoalesce(
        PendingOperationEntity(
          entityType = SyncEngine.ENTITY_DISCOUNT,
          operationType = SyncEngine.OP_CREATE,
          localRecordId = localId,
          remoteRecordId = null,
          payloadJson = payload,
          createdAtMillis = now,
        )
      )
    }

    triggerBackgroundSync()
    return entity.toDomain()
  }

  suspend fun deleteDiscount(localId: String) {
    val now = System.currentTimeMillis()
    database.withTransaction {
      val existing = discountDao.getByLocalId(localId) ?: return@withTransaction
      if (existing.remoteId == null && existing.syncState == RecordSyncState.PENDING_CREATE.name) {
        pendingDao.deleteForRecord(SyncEngine.ENTITY_DISCOUNT, localId)
        discountDao.deleteByLocalId(localId)
      } else {
        discountDao.upsert(
          existing.copy(
            isDeleted = true,
            syncState = RecordSyncState.PENDING_DELETE.name,
            updatedAtMillis = now,
          )
        )
        pendingDao.enqueueOrCoalesce(
          PendingOperationEntity(
            entityType = SyncEngine.ENTITY_DISCOUNT,
            operationType = SyncEngine.OP_DELETE,
            localRecordId = localId,
            remoteRecordId = existing.remoteId,
            payloadJson = "",
            createdAtMillis = now,
          )
        )
      }
    }

    triggerBackgroundSync()
  }

  fun refreshFromServer() {
    triggerBackgroundSync()
  }

  private fun triggerBackgroundSync() {
    SyncScheduler.scheduleImmediateSync(context)
    bgScope.launch { syncEngine.syncAll() }
  }
}
