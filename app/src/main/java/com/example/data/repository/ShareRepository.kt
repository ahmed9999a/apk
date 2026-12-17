package com.example.data.repository

import com.example.auth.SecureTokenStore
import com.example.data.api.ApiParsers
import com.example.data.api.CreateShareRequest
import com.example.data.api.TenantApiService
import com.example.data.models.ShareLink
import com.example.sync.NetworkMonitor
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface ShareResult<out T> {
  data class Success<T>(val data: T) : ShareResult<T>

  data object Unauthorized : ShareResult<Nothing>

  data class Error(val message: String) : ShareResult<Nothing>
}

class ShareRepository(
  private val apiService: TenantApiService,
  private val tokenStore: SecureTokenStore,
  private val networkMonitor: NetworkMonitor,
) {

  suspend fun fetchShareLinks(): ShareResult<List<ShareLink>> =
    withContext(Dispatchers.IO) {
      if (!tokenStore.sessionFlow.value.hasServerToken) {
        return@withContext ShareResult.Error("انتهت جلسة الدخول. سجّل الدخول مرة أخرى.")
      }
      if (!networkMonitor.checkCurrentConnectivity()) {
        return@withContext ShareResult.Error("لا يوجد اتصال بالإنترنت لعرض روابط المشاركة.")
      }

      try {
        val resp = apiService.getShares()
        if (resp.code() == 401 || resp.code() == 403) {
          tokenStore.clearSessionOnly()
          return@withContext ShareResult.Unauthorized
        }
        val body = resp.body()?.string().orEmpty()
        if (!resp.isSuccessful) {
          val errBody = resp.errorBody()?.string()
          if (ApiParsers.isTokenErrorResponse(errBody)) {
            tokenStore.clearSessionOnly()
            return@withContext ShareResult.Unauthorized
          }
          return@withContext ShareResult.Error(
            ApiParsers.parseErrorMessage(errBody) ?: "تعذر تحميل روابط المشاركة (${resp.code()})"
          )
        }
        if (ApiParsers.isTokenErrorResponse(body)) {
          tokenStore.clearSessionOnly()
          return@withContext ShareResult.Unauthorized
        }
        ApiParsers.parseBackendErrorField(body)?.let { err ->
          return@withContext ShareResult.Error(err)
        }
        ShareResult.Success(ApiParsers.parseSharesResponse(body))
      } catch (_: IOException) {
        ShareResult.Error("تعذر الاتصال بالخادم، يرجى المحاولة لاحقاً.")
      } catch (e: Exception) {
        ShareResult.Error(e.localizedMessage ?: "تعذر تحميل روابط المشاركة.")
      }
    }

  suspend fun createReadOnlyShareLink(): ShareResult<ShareLink> =
    withContext(Dispatchers.IO) {
      if (!tokenStore.sessionFlow.value.hasServerToken) {
        return@withContext ShareResult.Error("انتهت جلسة الدخول. سجّل الدخول مرة أخرى.")
      }
      if (!networkMonitor.checkCurrentConnectivity()) {
        return@withContext ShareResult.Error("لا يوجد اتصال بالإنترنت لإنشاء رابط مشاركة.")
      }

      try {
        val resp = apiService.createShare(CreateShareRequest(permission = "read_only", permanent = true))
        if (resp.code() == 401 || resp.code() == 403) {
          tokenStore.clearSessionOnly()
          return@withContext ShareResult.Unauthorized
        }
        val body = resp.body()?.string()
        if (!resp.isSuccessful) {
          val errBody = resp.errorBody()?.string()
          if (ApiParsers.isTokenErrorResponse(errBody)) {
            tokenStore.clearSessionOnly()
            return@withContext ShareResult.Unauthorized
          }
          return@withContext ShareResult.Error(
            ApiParsers.parseErrorMessage(errBody) ?: "تعذر إنشاء رابط المشاركة (${resp.code()})"
          )
        }
        if (ApiParsers.isTokenErrorResponse(body)) {
          tokenStore.clearSessionOnly()
          return@withContext ShareResult.Unauthorized
        }
        ApiParsers.parseBackendErrorField(body)?.let { err ->
          return@withContext ShareResult.Error(err)
        }
        val created = ApiParsers.parseCreatedShareResponse(body)
        if (created == null || created.url.isBlank()) {
          return@withContext ShareResult.Error("استجابة الخادم لا تحتوي على رابط مشاركة.")
        }
        ShareResult.Success(created)
      } catch (_: IOException) {
        ShareResult.Error("تعذر الاتصال بالخادم، يرجى المحاولة لاحقاً.")
      } catch (e: Exception) {
        ShareResult.Error(e.localizedMessage ?: "تعذر إنشاء رابط المشاركة.")
      }
    }

  suspend fun revokeShareLink(idOrToken: String): ShareResult<Unit> =
    withContext(Dispatchers.IO) {
      if (!tokenStore.sessionFlow.value.hasServerToken) {
        return@withContext ShareResult.Error("انتهت جلسة الدخول. سجّل الدخول مرة أخرى.")
      }
      if (!networkMonitor.checkCurrentConnectivity()) {
        return@withContext ShareResult.Error("لا يوجد اتصال بالإنترنت لإلغاء رابط المشاركة.")
      }

      try {
        val resp = apiService.deleteShare(idOrToken)
        if (resp.code() == 401 || resp.code() == 403) {
          tokenStore.clearSessionOnly()
          return@withContext ShareResult.Unauthorized
        }
        val body = resp.body()?.string()
        if (!resp.isSuccessful) {
          val errBody = resp.errorBody()?.string()
          if (ApiParsers.isTokenErrorResponse(errBody)) {
            tokenStore.clearSessionOnly()
            return@withContext ShareResult.Unauthorized
          }
          return@withContext ShareResult.Error(
            ApiParsers.parseErrorMessage(errBody) ?: "تعذر إلغاء الرابط (${resp.code()})"
          )
        }
        if (ApiParsers.isTokenErrorResponse(body)) {
          tokenStore.clearSessionOnly()
          return@withContext ShareResult.Unauthorized
        }
        ApiParsers.parseBackendErrorField(body)?.let { err ->
          return@withContext ShareResult.Error(err)
        }
        ShareResult.Success(Unit)
      } catch (_: IOException) {
        ShareResult.Error("تعذر الاتصال بالخادم، يرجى المحاولة لاحقاً.")
      } catch (e: Exception) {
        ShareResult.Error(e.localizedMessage ?: "تعذر إلغاء رابط المشاركة.")
      }
    }
}
