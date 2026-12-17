package com.example

import android.app.Application
import android.content.Context
import com.example.auth.AuthRepository
import com.example.auth.SecureTokenStore
import com.example.data.api.NetworkClient
import com.example.data.local.AppDatabase
import com.example.data.repository.DiscountRepository
import com.example.data.repository.ShareRepository
import com.example.data.repository.SyncEngine
import com.example.data.repository.TenantRepository
import com.example.sync.NetworkMonitor
import com.example.sync.SyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  val database: AppDatabase = AppDatabase.getInstance(context)
  val tokenStore: SecureTokenStore = SecureTokenStore(context)
  val networkMonitor: NetworkMonitor = NetworkMonitor(context)
  val networkClient: NetworkClient = NetworkClient(tokenStore)
  val authRepository: AuthRepository = AuthRepository(networkClient.apiService, tokenStore)
  val syncEngine: SyncEngine =
    SyncEngine(
      database = database,
      apiService = networkClient.apiService,
      tokenStore = tokenStore,
      networkMonitor = networkMonitor,
      moshi = networkClient.moshi,
    )
  val tenantRepository: TenantRepository =
    TenantRepository(
      context = context,
      database = database,
      syncEngine = syncEngine,
      moshi = networkClient.moshi,
    )
  val discountRepository: DiscountRepository =
    DiscountRepository(
      context = context,
      database = database,
      syncEngine = syncEngine,
      moshi = networkClient.moshi,
    )
  val shareRepository: ShareRepository =
    ShareRepository(
      apiService = networkClient.apiService,
      tokenStore = tokenStore,
      networkMonitor = networkMonitor,
    )

  init {
    networkMonitor.setOnConnectedListener {
      if (tokenStore.sessionFlow.value.hasServerToken) {
        SyncScheduler.scheduleImmediateSync(context)
        appScope.launch { syncEngine.syncAll() }
      }
    }

    appScope.launch {
      networkClient.unauthorizedEvents.collect {
        // Session expired (401): clear auth token ONLY, preserve Room data & pending ops
        tokenStore.clearSessionOnly()
      }
    }
  }
}

class TenantManagerApp : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    if (!androidx.work.WorkManager.isInitialized()) {
      androidx.work.WorkManager.initialize(
        this,
        androidx.work.Configuration.Builder().build(),
      )
    }
    SyncScheduler.schedulePeriodicSync(this)
  }
}
