package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.api.TenantRequest
import com.example.data.local.AppDatabase
import com.example.data.local.PendingOperationEntity
import com.example.data.local.TenantEntity
import com.example.data.models.RecordSyncState
import com.example.data.models.Tenant
import com.example.data.models.TenantState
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

class TenantRepository(
  private val context: Context,
  private val database: AppDatabase,
  private val syncEngine: SyncEngine,
  moshi: Moshi,
) {
  private val tenantDao = database.tenantDao()
  private val pendingDao = database.pendingOperationDao()
  private val requestAdapter = moshi.adapter(TenantRequest::class.java)
  private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  val tenantsFlow: Flow<List<Tenant>> =
    tenantDao.observeActiveTenants().map { list -> list.map { it.toDomain() } }

  suspend fun createTenant(
    name: String,
    price: Double,
    state: TenantState,
    createdAt: String,
  ): Tenant {
    val cleanDate = Formatters.cleanApiDate(createdAt)
    val now = System.currentTimeMillis()
    val localId = "local_tenant_${UUID.randomUUID()}"
    val entity =
      TenantEntity(
        localId = localId,
        remoteId = null,
        name = name.trim(),
        price = price,
        state = state.apiValue,
        createdAt = cleanDate,
        syncState = RecordSyncState.PENDING_CREATE.name,
        updatedAtMillis = now,
        isDeleted = false,
      )
    val payload =
      requestAdapter.toJson(
        TenantRequest(
          name = entity.name,
          price = entity.price,
          state = entity.state,
          created_at = entity.createdAt,
        )
      )

    database.withTransaction {
      tenantDao.upsert(entity)
      pendingDao.enqueueOrCoalesce(
        PendingOperationEntity(
          entityType = SyncEngine.ENTITY_TENANT,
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

  suspend fun updateTenant(
    localId: String,
    name: String,
    price: Double,
    state: TenantState,
    createdAt: String,
  ) {
    val cleanDate = Formatters.cleanApiDate(createdAt)
    val now = System.currentTimeMillis()

    database.withTransaction {
      val existing = tenantDao.getByLocalId(localId) ?: return@withTransaction
      val nextSyncState =
        if (existing.remoteId == null || existing.syncState == RecordSyncState.PENDING_CREATE.name) {
          RecordSyncState.PENDING_CREATE.name
        } else {
          RecordSyncState.PENDING_UPDATE.name
        }
      val updated =
        existing.copy(
          name = name.trim(),
          price = price,
          state = state.apiValue,
          createdAt = cleanDate,
          syncState = nextSyncState,
          updatedAtMillis = now,
        )
      val payload =
        requestAdapter.toJson(
          TenantRequest(
            name = updated.name,
            price = updated.price,
            state = updated.state,
            created_at = updated.createdAt,
          )
        )
      tenantDao.upsert(updated)
      pendingDao.enqueueOrCoalesce(
        PendingOperationEntity(
          entityType = SyncEngine.ENTITY_TENANT,
          operationType = SyncEngine.OP_UPDATE,
          localRecordId = localId,
          remoteRecordId = updated.remoteId,
          payloadJson = payload,
          createdAtMillis = now,
        )
      )
    }

    triggerBackgroundSync()
  }

  suspend fun deleteTenant(localId: String) {
    val now = System.currentTimeMillis()
    database.withTransaction {
      val existing = tenantDao.getByLocalId(localId) ?: return@withTransaction
      if (existing.remoteId == null && existing.syncState == RecordSyncState.PENDING_CREATE.name) {
        pendingDao.deleteForRecord(SyncEngine.ENTITY_TENANT, localId)
        tenantDao.deleteByLocalId(localId)
      } else {
        tenantDao.upsert(
          existing.copy(
            isDeleted = true,
            syncState = RecordSyncState.PENDING_DELETE.name,
            updatedAtMillis = now,
          )
        )
        pendingDao.enqueueOrCoalesce(
          PendingOperationEntity(
            entityType = SyncEngine.ENTITY_TENANT,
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
