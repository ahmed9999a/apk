package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.api.ApiParsers
import com.example.data.local.AppDatabase
import com.example.data.local.PendingOperationEntity
import com.example.data.local.TenantEntity
import com.example.data.models.RecordSyncState
import com.example.data.models.TenantState
import com.example.data.repository.SyncEngine
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private lateinit var db: AppDatabase

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `read Arabic app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `parseTenantsResponse parses array row format`() {
    val json =
      """[[1, "أحمد علي", 2500, "paid", "2026-12-17T10:00:00"], [2, "محمد حسن", 1800, "unpaid", "2026-12-16"]]"""
    val parsed = ApiParsers.parseTenantsResponse(json)
    assertEquals(2, parsed.size)
    assertEquals(1L, parsed[0].id)
    assertEquals("أحمد علي", parsed[0].name)
    assertEquals(2500.0, parsed[0].price, 0.01)
    assertEquals(TenantState.PAID, parsed[0].state)
    assertEquals("2026-12-17", parsed[0].createdAt)
    assertEquals(TenantState.UNPAID, parsed[1].state)
  }

  @Test
  fun `parseDiscountsResponse parses array row format`() {
    val json = """[[10, "صيانة المصعد", 350, "2026-12-17T08:15:00"]]"""
    val parsed = ApiParsers.parseDiscountsResponse(json)
    assertEquals(1, parsed.size)
    assertEquals(10L, parsed[0].id)
    assertEquals("صيانة المصعد", parsed[0].name)
    assertEquals(350.0, parsed[0].price, 0.01)
    assertEquals("2026-12-17", parsed[0].createdAt)
  }

  @Test
  fun `parseLoginResponse extracts token and username and rejects error payloads`() {
    val json = """{"message": "login success", "token": "jwt_abc_123"}"""
    assertEquals(null, ApiParsers.parseBackendErrorField(json))
    val login = ApiParsers.parseLoginResponse(json)
    assertNotNull(login)
    assertEquals("jwt_abc_123", login!!.token)

    val errJson = """{"error": "Invalid credentials"}"""
    assertEquals(null, ApiParsers.parseLoginResponse(errJson))
    assertEquals("Invalid credentials", ApiParsers.parseBackendErrorField(errJson))
    assertEquals("Invalid credentials", ApiParsers.parseErrorMessage(errJson))
    assertTrue(ApiParsers.isTokenErrorResponse("""{"error": "Invalid token"}"""))
  }

  @Test
  fun `offline pending operations coalesce create and update and cancel on delete`() = runTest {
    val pendingDao = db.pendingOperationDao()
    val tenantDao = db.tenantDao()
    val localId = "local_t_1"

    tenantDao.upsert(
      TenantEntity(
        localId = localId,
        remoteId = null,
        name = "يوسف",
        price = 1000.0,
        state = "unpaid",
        createdAt = "2026-12-17",
        syncState = RecordSyncState.PENDING_CREATE.name,
      )
    )
    pendingDao.enqueueOrCoalesce(
      PendingOperationEntity(
        entityType = SyncEngine.ENTITY_TENANT,
        operationType = SyncEngine.OP_CREATE,
        localRecordId = localId,
        payloadJson = """{"name":"يوسف","price":1000.0,"state":"unpaid","created_at":"2026-12-17"}""",
      )
    )

    // Update while still offline
    pendingDao.enqueueOrCoalesce(
      PendingOperationEntity(
        entityType = SyncEngine.ENTITY_TENANT,
        operationType = SyncEngine.OP_UPDATE,
        localRecordId = localId,
        payloadJson = """{"name":"يوسف","price":1200.0,"state":"paid","created_at":"2026-12-17"}""",
      )
    )

    var ops = pendingDao.getAllOrdered()
    assertEquals(1, ops.size)
    assertEquals(SyncEngine.OP_CREATE, ops[0].operationType)
    assertTrue(ops[0].payloadJson.contains("1200.0"))

    // Delete while still unsynced -> cancels pending create
    pendingDao.enqueueOrCoalesce(
      PendingOperationEntity(
        entityType = SyncEngine.ENTITY_TENANT,
        operationType = SyncEngine.OP_DELETE,
        localRecordId = localId,
      )
    )
    ops = pendingDao.getAllOrdered()
    assertEquals(0, ops.size)
  }

  @Test
  fun `parseSharesResponse and parseCreatedShareResponse handle permanent and active fields`() {
    val listJson =
      """
      {
        "shares": [
          {
            "id": 42,
            "token": "abc_tok_1",
            "created_at": "2026-12-17T08:00:00Z",
            "active": true,
            "permanent": true
          },
          {
            "id": 43,
            "token": "abc_tok_2",
            "url": "https://asss.pythonanywhere.com/view/custom_tok",
            "active": false,
            "expires_at": "2026-12-20"
          }
        ]
      }
      """.trimIndent()
    val parsed = ApiParsers.parseSharesResponse(listJson)
    assertEquals(2, parsed.size)
    assertEquals("42", parsed[0].id)
    assertEquals("https://asss.pythonanywhere.com/view/abc_tok_1", parsed[0].url)
    assertTrue(parsed[0].isActive)
    assertTrue(parsed[0].isPermanent)

    assertEquals("https://asss.pythonanywhere.com/view/custom_tok", parsed[1].url)
    assertEquals(false, parsed[1].isActive)
    assertEquals(false, parsed[1].isPermanent)

    val created =
      ApiParsers.parseCreatedShareResponse(
        """{"share": {"id": 99, "token": "new_tok", "permanent": true}}"""
      )
    assertNotNull(created)
    assertEquals("https://asss.pythonanywhere.com/view/new_tok", created!!.url)
  }
}
