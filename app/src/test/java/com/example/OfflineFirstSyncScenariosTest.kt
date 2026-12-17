package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.auth.AuthRepository
import com.example.auth.AuthResult
import com.example.auth.SecureTokenStore
import com.example.data.api.CreateShareRequest
import com.example.data.api.DiscountRequest
import com.example.data.api.TenantApiService
import com.example.data.api.TenantRequest
import com.example.data.local.AppDatabase
import com.example.data.models.TenantState
import com.example.data.repository.DiscountRepository
import com.example.data.repository.SyncEngine
import com.example.data.repository.SyncOutcome
import com.example.data.repository.TenantRepository
import com.example.sync.NetworkMonitor
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.Response
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies all 10 mandatory Offline-First Authentication & Sync scenarios end-to-end.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineFirstSyncScenariosTest {

  private class FakeBackendApi : TenantApiService {
    var serverOnline = true
    var tokenExpired = false
    var nextItemId = 100L
    var nextDiscountId = 200L

    data class ItemRow(val id: Long, var name: String, var price: Double, var state: String, var date: String)
    data class DiscountRow(val id: Long, var name: String, var price: Double, var date: String)

    val items = mutableListOf(ItemRow(1L, "مستأجر مبدئي", 1500.0, "paid", "2026-12-15"))
    val discounts = mutableListOf(DiscountRow(10L, "خصم صيانة", 200.0, "2026-12-15"))

    var createItemCalls = 0
    var updateItemCalls = 0
    var deleteItemCalls = 0
    var createDiscountCalls = 0
    var deleteDiscountCalls = 0

    private fun jsonBody(json: String): ResponseBody =
      json.toResponseBody("application/json".toMediaType())

    override suspend fun logIn(body: Map<String, String>): Response<ResponseBody> {
      if (!serverOnline) throw IOException("No network")
      return if (body["name"] == "ahmed" && body["password"] == "123456") {
        tokenExpired = false
        Response.success(jsonBody("""{"message": "login success", "token": "valid_jwt_token_1"}"""))
      } else {
        Response.success(jsonBody("""{"error": "Invalid credentials"}"""))
      }
    }

    override suspend fun signUp(body: Map<String, String>): Response<ResponseBody> {
      if (!serverOnline) throw IOException("No network")
      return Response.success(jsonBody("""{"message": "Account created"}"""))
    }

    override suspend fun getItems(): Response<ResponseBody> {
      if (!serverOnline) throw IOException("No network")
      if (tokenExpired) return Response.error(401, jsonBody("""{"error": "Token expired"}"""))
      val rows =
        items.joinToString(",") {
          """[${it.id},"${it.name}",${it.price},"${it.state}","${it.date}T00:00:00"]"""
        }
      return Response.success(jsonBody("[$rows]"))
    }

    override suspend fun createItem(request: TenantRequest): Response<ResponseBody> {
      if (!serverOnline) throw IOException("No network")
      if (tokenExpired) return Response.error(401, jsonBody("""{"error": "Token expired"}"""))
      createItemCalls++
      val id = nextItemId++
      items.add(ItemRow(id, request.name, request.price, request.state, request.created_at))
      return Response.success(jsonBody("""{"id": $id}"""))
    }

    override suspend fun updateItem(id: Long, request: TenantRequest): Response<ResponseBody> {
      if (!serverOnline) throw IOException("No network")
      if (tokenExpired) return Response.error(401, jsonBody("""{"error": "Token expired"}"""))
      updateItemCalls++
      val target = items.firstOrNull { it.id == id }
      if (target != null) {
        target.name = request.name
        target.price = request.price
        target.state = request.state
        target.date = request.created_at
      }
      return Response.success(jsonBody("""{"message": "updated"}"""))
    }

    override suspend fun deleteItem(id: Long): Response<ResponseBody> {
      if (!serverOnline) throw IOException("No network")
      if (tokenExpired) return Response.error(401, jsonBody("""{"error": "Token expired"}"""))
      deleteItemCalls++
      items.removeAll { it.id == id }
      return Response.success(jsonBody("""{"message": "deleted"}"""))
    }

    override suspend fun getDiscounts(): Response<ResponseBody> {
      if (!serverOnline) throw IOException("No network")
      if (tokenExpired) return Response.error(401, jsonBody("""{"error": "Token expired"}"""))
      val rows =
        discounts.joinToString(",") {
          """[${it.id},"${it.name}",${it.price},"${it.date}T00:00:00"]"""
        }
      return Response.success(jsonBody("[$rows]"))
    }

    override suspend fun createDiscount(request: DiscountRequest): Response<ResponseBody> {
      if (!serverOnline) throw IOException("No network")
      if (tokenExpired) return Response.error(401, jsonBody("""{"error": "Token expired"}"""))
      createDiscountCalls++
      val id = nextDiscountId++
      discounts.add(DiscountRow(id, request.name, request.price, request.created_at))
      return Response.success(jsonBody("""{"id": $id}"""))
    }

    override suspend fun deleteDiscount(id: Long): Response<ResponseBody> {
      if (!serverOnline) throw IOException("No network")
      if (tokenExpired) return Response.error(401, jsonBody("""{"error": "Token expired"}"""))
      deleteDiscountCalls++
      discounts.removeAll { it.id == id }
      return Response.success(jsonBody("""{"message": "deleted"}"""))
    }

    override suspend fun getShares(): Response<ResponseBody> {
      if (!serverOnline) throw IOException("No network")
      if (tokenExpired) return Response.error(401, jsonBody("""{"error": "Token expired"}"""))
      return Response.success(jsonBody("""{"shares": []}"""))
    }

    override suspend fun createShare(request: CreateShareRequest): Response<ResponseBody> {
      if (!serverOnline) throw IOException("No network")
      if (tokenExpired) return Response.error(401, jsonBody("""{"error": "Token expired"}"""))
      return Response.success(jsonBody("""{"id": 1, "token": "share_tok_1", "permanent": true}"""))
    }

    override suspend fun deleteShare(id: String): Response<ResponseBody> {
      if (!serverOnline) throw IOException("No network")
      if (tokenExpired) return Response.error(401, jsonBody("""{"error": "Token expired"}"""))
      return Response.success(jsonBody("""{"message": "revoked"}"""))
    }
  }

  private lateinit var context: Context
  private lateinit var db: AppDatabase
  private lateinit var tokenStore: SecureTokenStore
  private lateinit var networkMonitor: NetworkMonitor
  private lateinit var fakeApi: FakeBackendApi
  private lateinit var moshi: Moshi

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    tokenStore = SecureTokenStore(context)
    networkMonitor = NetworkMonitor(context).apply { setOnlineForTesting(true) }
    fakeApi = FakeBackendApi()
    moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `offline login is rejected when no prior trusted session exists`() = runTest {
    tokenStore.clearSessionOnly()
    fakeApi.serverOnline = false
    networkMonitor.setOnlineForTesting(false)

    val authRepo = AuthRepository(fakeApi, tokenStore)
    val result = authRepo.login("ahmed", "123456")
    assertTrue(result is AuthResult.ServerUnreachable)
    assertFalse(tokenStore.sessionFlow.value.isAuthenticated)
  }

  @Test
  fun `all 10 offline-first scenarios including CRUD, persistence, reconnect sync, and 401 recovery`() =
    runTest {
      val authRepo = AuthRepository(fakeApi, tokenStore)
      val syncEngine = SyncEngine(db, fakeApi, tokenStore, networkMonitor, moshi)
      val tenantRepo = TenantRepository(context, db, syncEngine, moshi)
      val discountRepo = DiscountRepository(context, db, syncEngine, moshi)

      // 1. First login online + initial sync
      val loginRes = authRepo.login("ahmed", "123456")
      assertTrue(loginRes is AuthResult.Success)
      assertEquals(SyncOutcome.Success, syncEngine.syncAll())
      assertEquals(1, db.tenantDao().getActiveTenantsOnce().size)
      assertEquals(1, db.discountDao().getActiveDiscountsOnce().size)

      // 2 & 3. Simulated app reopen while offline -> saved trusted session unlocks immediately
      val reloadedSession = tokenStore.loadPersistedSession()
      assertTrue(reloadedSession.isAuthenticated)
      assertEquals("ahmed", reloadedSession.effectiveUserName)

      // Turn internet off
      fakeApi.serverOnline = false
      networkMonitor.setOnlineForTesting(false)

      // 4. Add tenant offline
      val addedTenant = tenantRepo.createTenant("خالد محمود", 2000.0, TenantState.PAID, "2026-12-17")
      assertEquals(2, db.tenantDao().getActiveTenantsOnce().size)

      // 5. Edit existing synced tenant (id=1) offline + edit newly added offline tenant
      val initialTenant = db.tenantDao().getActiveTenantsOnce().first { it.remoteId == 1L }
      tenantRepo.updateTenant(initialTenant.localId, "مستأجر معدل", 1800.0, TenantState.UNPAID, "2026-12-16")
      tenantRepo.updateTenant(addedTenant.localId, "خالد محمود المحدث", 2200.0, TenantState.PAID, "2026-12-17")

      // 6. Delete a third tenant created offline -> cancels its CREATE without hitting server
      val tempTenant = tenantRepo.createTenant("مؤقت", 500.0, TenantState.UNPAID, "2026-12-17")
      tenantRepo.deleteTenant(tempTenant.localId)

      // 7. Add and delete discounts offline
      val newDiscount = discountRepo.createDiscount("كهرباء", 300.0, "2026-12-17")
      val initialDiscount = db.discountDao().getActiveDiscountsOnce().first { it.remoteId == 10L }
      discountRepo.deleteDiscount(initialDiscount.localId)

      // Verify pending queue coalesced cleanly without duplicates
      val pendingBeforeReconnect = db.pendingOperationDao().getAllOrdered()
      assertEquals(4, pendingBeforeReconnect.size) // 1 CREATE tenant, 1 UPDATE tenant, 1 CREATE discount, 1 DELETE discount

      // 8. Verify data persists in Room & dashboard state reflects offline edits immediately
      val tenantsOffline = tenantRepo.tenantsFlow.first()
      val discountsOffline = discountRepo.discountsFlow.first()
      assertEquals(2, tenantsOffline.size)
      assertEquals(1, discountsOffline.size)
      assertEquals(newDiscount.localId, discountsOffline.first().localId)

      // 9 & 10. Reconnect -> Sync pushes all ops in order without duplicates
      fakeApi.serverOnline = true
      networkMonitor.setOnlineForTesting(true)
      val syncOutcome = syncEngine.syncAll()
      assertEquals(SyncOutcome.Success, syncOutcome)
      assertEquals(0, db.pendingOperationDao().getPendingCountOnce())
      assertEquals(1, fakeApi.createItemCalls)
      assertEquals(1, fakeApi.updateItemCalls)
      assertEquals(1, fakeApi.createDiscountCalls)
      assertEquals(1, fakeApi.deleteDiscountCalls)

      // Running syncAll again must NOT duplicate any records
      assertEquals(SyncOutcome.Success, syncEngine.syncAll())
      assertEquals(1, fakeApi.createItemCalls)
      assertEquals(2, fakeApi.items.size)
      assertEquals(1, fakeApi.discounts.size)

      // Token expiration (401) preserves local data & pending ops, and resumes sync after re-login
      fakeApi.serverOnline = false
      networkMonitor.setOnlineForTesting(false)
      tenantRepo.createTenant("بعد الانتهاء", 900.0, TenantState.PAID, "2026-12-17")
      assertEquals(1, db.pendingOperationDao().getPendingCountOnce())

      fakeApi.serverOnline = true
      fakeApi.tokenExpired = true
      networkMonitor.setOnlineForTesting(true)
      assertEquals(SyncOutcome.Unauthorized, syncEngine.syncAll())
      // Local records and pending queue are preserved!
      assertEquals(1, db.pendingOperationDao().getPendingCountOnce())
      assertEquals(3, db.tenantDao().getActiveTenantsOnce().size)

      // Re-login and sync resumes automatically
      assertTrue(authRepo.login("ahmed", "123456") is AuthResult.Success)
      assertEquals(SyncOutcome.Success, syncEngine.syncAll())
      assertEquals(0, db.pendingOperationDao().getPendingCountOnce())
      assertEquals(3, fakeApi.items.size)
    }
}
