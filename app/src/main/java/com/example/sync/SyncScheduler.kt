package com.example.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.TenantManagerApp
import com.example.data.repository.SyncOutcome
import java.util.concurrent.TimeUnit

class SyncWorker(appContext: Context, params: WorkerParameters) :
  CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val app = applicationContext as? TenantManagerApp ?: return Result.failure()
    return when (app.container.syncEngine.syncAll()) {
      SyncOutcome.Success -> Result.success()
      SyncOutcome.Unauthorized -> Result.failure()
      is SyncOutcome.RetryableError -> Result.retry()
    }
  }
}

object SyncScheduler {
  private const val UNIQUE_SYNC_WORK = "tenant_manager_immediate_sync"
  private const val PERIODIC_SYNC_WORK = "tenant_manager_periodic_sync"

  private val connectedConstraints =
    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

  fun scheduleImmediateSync(context: Context) {
    val request =
      OneTimeWorkRequestBuilder<SyncWorker>()
        .setConstraints(connectedConstraints)
        .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
        .build()

    WorkManager.getInstance(context)
      .enqueueUniqueWork(UNIQUE_SYNC_WORK, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
  }

  fun schedulePeriodicSync(context: Context) {
    val request =
      PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
        .setConstraints(connectedConstraints)
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
        .build()

    WorkManager.getInstance(context)
      .enqueueUniquePeriodicWork(PERIODIC_SYNC_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
  }
}
