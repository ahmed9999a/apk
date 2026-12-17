package com.example.data.repository

import androidx.room.withTransaction
import com.example.auth.SecureTokenStore
import com.example.data.api.ApiParsers
import com.example.data.api.DiscountRequest
import com.example.data.api.TenantApiService
import com.example.data.api.TenantRequest
import com.example.data.local.AppDatabase
import com.example.data.local.DiscountEntity
import com.example.data.local.PendingOperationEntity
import com.example.data.local.TenantEntity
import com.example.data.models.ConnectionSyncState
import com.example.data.models.RecordSyncState
import com.example.data.models.SyncStatusInfo
import com.example.sync.NetworkMonitor
import com.squareup.moshi.Moshi
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface SyncOutcome {
  data object Success : SyncOutcome

  data object Unauthorized : SyncOutcome

  data class RetryableError(val message: String) : SyncOutcome
}

class SyncEngine(
  private val database: AppDatabase,
  private val apiService: TenantApiService,
  private val tokenStore: SecureTokenStore,
  private val networkMonitor: NetworkMonitor,
  private val moshi: Moshi,
) {
  private val syncMutex = Mutex()
  private val tenantDao = database.tenantDao()
  private val discountDao = database.discountDao()
  private val pendingDao = database.pendingOperationDao()

  private val tenantRequestAdapter = moshi.adapter(TenantRequest::class.java)
  private val discountRequestAdapter = moshi.adapter(DiscountRequest::class.java)

  private val _isSyncing = MutableStateFlow(false)
  private val _lastSyncFailed = MutableStateFlow(false)
  private val _lastErrorMessage = MutableStateFlow<String?>(null)

  private val syncTimesFlow: Flow<Pair<Long?, Long?>> =
    combine(tokenStore.lastSyncTimeFlow, tokenStore.lastServerContactFlow) {
      lastSyncMillis,
      lastServerContactMillis ->
      lastSyncMillis to lastServerContactMillis
    }

  val syncStatusFlow: Flow<SyncStatusInfo> =
    combine(
      networkMonitor.isOnline,
      _isSyncing,
      _lastSyncFailed,
      pendingDao.observePendingCount(),
      syncTimesFlow,
    ) { isOnline, isSyncing, lastFailed, pendingCount, (lastSyncMillis, lastServerContactMillis) ->
      val hasToken = tokenStore.sessionFlow.value.hasServerToken
      val state =
        when {
          isSyncing -> ConnectionSyncState.SYNCING
          !isOnline || !hasToken -> ConnectionSyncState.OFFLINE
          lastFailed -> ConnectionSyncState.FAILED
          pendingCount > 0 -> ConnectionSyncState.PENDING_SYNC
          else -> ConnectionSyncState.CONNECTED
        }
      SyncStatusInfo(
        state = state,
        pendingCount = pendingCount,
        lastServerContactMillis = lastServerContactMillis,
        lastSyncTimeMillis = lastSyncMillis,
        lastErrorMessage = _lastErrorMessage.value,
      )
    }

  suspend fun syncAll(): SyncOutcome =
    withContext(Dispatchers.IO) {
      if (!tokenStore.sessionFlow.value.hasServerToken) {
        return@withContext SyncOutcome.RetryableError("وضع عدم الاتصال نشط")
      }
      if (!networkMonitor.checkCurrentConnectivity()) {
        _lastSyncFailed.value = false
        return@withContext SyncOutcome.RetryableError("لا يوجد اتصال بالإنترنت")
      }

      syncMutex.withLock {
        _isSyncing.value = true
        _lastErrorMessage.value = null
        try {
          val pushOutcome = pushPendingOperations()
          if (pushOutcome != SyncOutcome.Success) {
            if (pushOutcome is SyncOutcome.RetryableError) {
              _lastSyncFailed.value = true
              _lastErrorMessage.value = pushOutcome.message
            }
            return@withLock pushOutcome
          }

          val pullOutcome = pullFreshServerData()
          if (pullOutcome != SyncOutcome.Success) {
            if (pullOutcome is SyncOutcome.RetryableError) {
              _lastSyncFailed.value = true
              _lastErrorMessage.value = pullOutcome.message
            }
            return@withLock pullOutcome
          }

          _lastSyncFailed.value = false
          _lastErrorMessage.value = null
          tokenStore.setLastSyncTime(System.currentTimeMillis())
          SyncOutcome.Success
        } finally {
          _isSyncing.value = false
        }
      }
    }

  private suspend fun pushPendingOperations(): SyncOutcome {
    while (true) {
      val operations = pendingDao.getAllOrdered()
      if (operations.isEmpty()) return SyncOutcome.Success
      for (op in operations) {
        val result = executeOperation(op)
        if (result != SyncOutcome.Success) {
          return result
        }
        tokenStore.setLastServerContactTime(System.currentTimeMillis())
      }
    }
  }

  private suspend fun executeOperation(op: PendingOperationEntity): SyncOutcome {
    return try {
      when (op.entityType) {
        ENTITY_TENANT -> executeTenantOp(op)
        ENTITY_DISCOUNT -> executeDiscountOp(op)
        else -> {
          pendingDao.deleteById(op.id)
          SyncOutcome.Success
        }
      }
    } catch (_: IOException) {
      val msg = "تعذر الوصول للخادم أثناء المزامنة"
      pendingDao.update(op.copy(retryCount = op.retryCount + 1, lastError = msg))
      SyncOutcome.RetryableError(msg)
    } catch (e: Exception) {
      val msg = e.localizedMessage ?: "خطأ غير متوقع أثناء المزامنة"
      pendingDao.update(op.copy(retryCount = op.retryCount + 1, lastError = msg))
      SyncOutcome.RetryableError(msg)
    }
  }

  private suspend fun executeTenantOp(op: PendingOperationEntity): SyncOutcome {
    when (op.operationType) {
      OP_CREATE -> {
        val existingBeforePost = tenantDao.getByLocalId(op.localRecordId)
        if (existingBeforePost?.remoteId != null) {
          pendingDao.deleteById(op.id)
          return SyncOutcome.Success
        }
        val req = tenantRequestAdapter.fromJson(op.payloadJson)
        if (req == null) {
          pendingDao.deleteById(op.id)
          return SyncOutcome.Success
        }
        val resp = apiService.createItem(req)
        if (resp.code() == 401 || resp.code() == 403) return SyncOutcome.Unauthorized
        val respBody = resp.body()?.string()
        if (!resp.isSuccessful) {
          val msg = ApiParsers.parseErrorMessage(resp.errorBody()?.string()) ?: "خطأ ${resp.code()}"
          pendingDao.update(op.copy(retryCount = op.retryCount + 1, lastError = msg))
          return SyncOutcome.RetryableError(msg)
        }
        if (ApiParsers.isTokenErrorResponse(respBody)) {
          tokenStore.clearSessionOnly()
          return SyncOutcome.Unauthorized
        }
        ApiParsers.parseBackendErrorField(respBody)?.let { msg ->
          pendingDao.update(op.copy(retryCount = op.retryCount + 1, lastError = msg))
          return SyncOutcome.RetryableError(msg)
        }
        val createdId = ApiParsers.parseCreatedId(respBody)
        database.withTransaction {
          val existing = tenantDao.getByLocalId(op.localRecordId)
          if (existing != null) {
            tenantDao.upsert(
              existing.copy(
                remoteId = createdId ?: existing.remoteId,
                syncState = RecordSyncState.SYNCED.name,
              )
            )
          }
          pendingDao.deleteById(op.id)
        }
        return SyncOutcome.Success
      }

      OP_UPDATE -> {
        val req = tenantRequestAdapter.fromJson(op.payloadJson)
        val remoteId = op.remoteRecordId ?: tenantDao.getByLocalId(op.localRecordId)?.remoteId
        if (req == null || remoteId == null) {
          pendingDao.deleteById(op.id)
          return SyncOutcome.Success
        }
        val resp = apiService.updateItem(remoteId, req)
        if (resp.code() == 401 || resp.code() == 403) return SyncOutcome.Unauthorized
        val respBody = resp.body()?.string()
        if (!resp.isSuccessful && resp.code() != 404) {
          val msg = ApiParsers.parseErrorMessage(resp.errorBody()?.string()) ?: "خطأ ${resp.code()}"
          pendingDao.update(op.copy(retryCount = op.retryCount + 1, lastError = msg))
          return SyncOutcome.RetryableError(msg)
        }
        if (ApiParsers.isTokenErrorResponse(respBody)) {
          tokenStore.clearSessionOnly()
          return SyncOutcome.Unauthorized
        }
        ApiParsers.parseBackendErrorField(respBody)?.let { msg ->
          pendingDao.update(op.copy(retryCount = op.retryCount + 1, lastError = msg))
          return SyncOutcome.RetryableError(msg)
        }
        database.withTransaction {
          val existing = tenantDao.getByLocalId(op.localRecordId)
          if (existing != null) {
            tenantDao.upsert(existing.copy(syncState = RecordSyncState.SYNCED.name))
          }
          pendingDao.deleteById(op.id)
        }
        return SyncOutcome.Success
      }

      OP_DELETE -> {
        val remoteId = op.remoteRecordId ?: tenantDao.getByLocalId(op.localRecordId)?.remoteId
        if (remoteId != null) {
          val resp = apiService.deleteItem(remoteId)
          if (resp.code() == 401 || resp.code() == 403) return SyncOutcome.Unauthorized
          if (!resp.isSuccessful && resp.code() != 404) {
            val msg =
              ApiParsers.parseErrorMessage(resp.errorBody()?.string()) ?: "خطأ ${resp.code()}"
            pendingDao.update(op.copy(retryCount = op.retryCount + 1, lastError = msg))
            return SyncOutcome.RetryableError(msg)
          }
        }
        database.withTransaction {
          tenantDao.deleteByLocalId(op.localRecordId)
          pendingDao.deleteById(op.id)
        }
        return SyncOutcome.Success
      }

      else -> {
        pendingDao.deleteById(op.id)
        return SyncOutcome.Success
      }
    }
  }

  private suspend fun executeDiscountOp(op: PendingOperationEntity): SyncOutcome {
    when (op.operationType) {
      OP_CREATE -> {
        val req = discountRequestAdapter.fromJson(op.payloadJson)
        if (req == null) {
          pendingDao.deleteById(op.id)
          return SyncOutcome.Success
        }
        val resp = apiService.createDiscount(req)
        if (resp.code() == 401 || resp.code() == 403) return SyncOutcome.Unauthorized
        val respBody = resp.body()?.string()
        if (!resp.isSuccessful) {
          val msg = ApiParsers.parseErrorMessage(resp.errorBody()?.string()) ?: "خطأ ${resp.code()}"
          pendingDao.update(op.copy(retryCount = op.retryCount + 1, lastError = msg))
          return SyncOutcome.RetryableError(msg)
        }
        if (ApiParsers.isTokenErrorResponse(respBody)) {
          tokenStore.clearSessionOnly()
          return SyncOutcome.Unauthorized
        }
        ApiParsers.parseBackendErrorField(respBody)?.let { msg ->
          pendingDao.update(op.copy(retryCount = op.retryCount + 1, lastError = msg))
          return SyncOutcome.RetryableError(msg)
        }
        val createdId = ApiParsers.parseCreatedId(respBody)
        database.withTransaction {
          val existing = discountDao.getByLocalId(op.localRecordId)
          if (existing != null) {
            discountDao.upsert(
              existing.copy(
                remoteId = createdId ?: existing.remoteId,
                syncState = RecordSyncState.SYNCED.name,
              )
            )
          }
          pendingDao.deleteById(op.id)
        }
        return SyncOutcome.Success
      }

      OP_DELETE -> {
        val remoteId = op.remoteRecordId ?: discountDao.getByLocalId(op.localRecordId)?.remoteId
        if (remoteId != null) {
          val resp = apiService.deleteDiscount(remoteId)
          if (resp.code() == 401 || resp.code() == 403) return SyncOutcome.Unauthorized
          if (!resp.isSuccessful && resp.code() != 404) {
            val msg =
              ApiParsers.parseErrorMessage(resp.errorBody()?.string()) ?: "خطأ ${resp.code()}"
            pendingDao.update(op.copy(retryCount = op.retryCount + 1, lastError = msg))
            return SyncOutcome.RetryableError(msg)
          }
        }
        database.withTransaction {
          discountDao.deleteByLocalId(op.localRecordId)
          pendingDao.deleteById(op.id)
        }
        return SyncOutcome.Success
      }

      else -> {
        pendingDao.deleteById(op.id)
        return SyncOutcome.Success
      }
    }
  }

  private suspend fun pullFreshServerData(): SyncOutcome {
    return try {
      val itemsResp = apiService.getItems()
      if (itemsResp.code() == 401 || itemsResp.code() == 403) return SyncOutcome.Unauthorized
      val itemsRaw = itemsResp.body()?.string().orEmpty()
      if (!itemsResp.isSuccessful) {
        val err = itemsResp.errorBody()?.string()
        if (ApiParsers.isTokenErrorResponse(err)) {
          tokenStore.clearSessionOnly()
          return SyncOutcome.Unauthorized
        }
        return SyncOutcome.RetryableError(
          ApiParsers.parseErrorMessage(err) ?: "تعذر جلب بيانات المستأجرين (${itemsResp.code()})"
        )
      }
      if (ApiParsers.isTokenErrorResponse(itemsRaw)) {
        tokenStore.clearSessionOnly()
        return SyncOutcome.Unauthorized
      }
      ApiParsers.parseBackendErrorField(itemsRaw)?.let { msg ->
        return SyncOutcome.RetryableError(msg)
      }
      val remoteTenants = ApiParsers.parseTenantsResponse(itemsRaw)

      val discountsResp = apiService.getDiscounts()
      if (discountsResp.code() == 401 || discountsResp.code() == 403) return SyncOutcome.Unauthorized
      val discountsRaw = discountsResp.body()?.string().orEmpty()
      if (!discountsResp.isSuccessful) {
        val err = discountsResp.errorBody()?.string()
        if (ApiParsers.isTokenErrorResponse(err)) {
          tokenStore.clearSessionOnly()
          return SyncOutcome.Unauthorized
        }
        return SyncOutcome.RetryableError(
          ApiParsers.parseErrorMessage(err) ?: "تعذر جلب بيانات الخصومات (${discountsResp.code()})"
        )
      }
      if (ApiParsers.isTokenErrorResponse(discountsRaw)) {
        tokenStore.clearSessionOnly()
        return SyncOutcome.Unauthorized
      }
      ApiParsers.parseBackendErrorField(discountsRaw)?.let { msg ->
        return SyncOutcome.RetryableError(msg)
      }
      val remoteDiscounts = ApiParsers.parseDiscountsResponse(discountsRaw)

      val now = System.currentTimeMillis()
      database.withTransaction {
        // Reconcile tenants without overwriting newer local pending changes
        val localTenants = tenantDao.getAllTenantsIncludingDeleted()
        val pendingRemoteIds =
          localTenants
            .filter { it.syncState != RecordSyncState.SYNCED.name && it.remoteId != null }
            .mapNotNull { it.remoteId }
            .toSet()
        val existingByRemoteId =
          localTenants.filter { it.remoteId != null }.associateBy { it.remoteId!! }

        val toUpsertTenants =
          remoteTenants
            .filter { it.id !in pendingRemoteIds }
            .map { dto ->
              val existing = existingByRemoteId[dto.id]
              TenantEntity(
                localId = existing?.localId ?: "remote_tenant_${dto.id}",
                remoteId = dto.id,
                name = dto.name,
                price = dto.price,
                state = dto.state.apiValue,
                createdAt = dto.createdAt,
                syncState = RecordSyncState.SYNCED.name,
                updatedAtMillis = now,
                isDeleted = false,
              )
            }

        val activeTenantRemoteIds = remoteTenants.map { it.id }
        if (activeTenantRemoteIds.isEmpty()) {
          tenantDao.deleteAllSynced()
        } else {
          tenantDao.deleteSyncedNotIn(activeTenantRemoteIds)
        }
        // Clean up any SYNCED local placeholders that had no remoteId
        localTenants
          .filter { it.syncState == RecordSyncState.SYNCED.name && it.remoteId == null }
          .forEach { tenantDao.deleteByLocalId(it.localId) }
        if (toUpsertTenants.isNotEmpty()) {
          tenantDao.upsertAll(toUpsertTenants)
        }

        // Reconcile discounts without overwriting newer local pending changes
        val localDiscounts = discountDao.getAllDiscountsIncludingDeleted()
        val pendingDiscountRemoteIds =
          localDiscounts
            .filter { it.syncState != RecordSyncState.SYNCED.name && it.remoteId != null }
            .mapNotNull { it.remoteId }
            .toSet()
        val existingDiscountsByRemoteId =
          localDiscounts.filter { it.remoteId != null }.associateBy { it.remoteId!! }

        val toUpsertDiscounts =
          remoteDiscounts
            .filter { it.id !in pendingDiscountRemoteIds }
            .map { dto ->
              val existing = existingDiscountsByRemoteId[dto.id]
              DiscountEntity(
                localId = existing?.localId ?: "remote_discount_${dto.id}",
                remoteId = dto.id,
                name = dto.name,
                price = dto.price,
                createdAt = dto.createdAt,
                syncState = RecordSyncState.SYNCED.name,
                updatedAtMillis = now,
                isDeleted = false,
              )
            }

        val activeDiscountRemoteIds = remoteDiscounts.map { it.id }
        if (activeDiscountRemoteIds.isEmpty()) {
          discountDao.deleteAllSynced()
        } else {
          discountDao.deleteSyncedNotIn(activeDiscountRemoteIds)
        }
        localDiscounts
          .filter { it.syncState == RecordSyncState.SYNCED.name && it.remoteId == null }
          .forEach { discountDao.deleteByLocalId(it.localId) }
        if (toUpsertDiscounts.isNotEmpty()) {
          discountDao.upsertAll(toUpsertDiscounts)
        }
      }

      SyncOutcome.Success
    } catch (_: IOException) {
      SyncOutcome.RetryableError("تعذر الاتصال بالخادم لتحديث البيانات")
    } catch (e: Exception) {
      SyncOutcome.RetryableError(e.localizedMessage ?: "خطأ في قراءة بيانات الخادم")
    }
  }

  companion object {
    const val ENTITY_TENANT = "TENANT"
    const val ENTITY_DISCOUNT = "DISCOUNT"
    const val OP_CREATE = "CREATE"
    const val OP_UPDATE = "UPDATE"
    const val OP_DELETE = "DELETE"
  }
}
