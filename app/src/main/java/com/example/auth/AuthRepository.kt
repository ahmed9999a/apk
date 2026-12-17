package com.example.auth

import com.example.data.api.ApiParsers
import com.example.data.api.TenantApiService
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface AuthResult {
  data class Success(val username: String) : AuthResult

  data class SignUpSuccess(val message: String) : AuthResult

  data class InvalidCredentials(val message: String) : AuthResult

  data class ServerUnreachable(val message: String) : AuthResult

  data class Error(val message: String) : AuthResult
}

class AuthRepository(
  private val apiService: TenantApiService,
  private val tokenStore: SecureTokenStore,
) {
  suspend fun login(name: String, password: String): AuthResult =
    withContext(Dispatchers.IO) {
      val cleanName = name.trim()
      val payload = mapOf("name" to cleanName, "password" to password)

      try {
        val response = apiService.logIn(payload)
        val rawBody = response.body()?.string()
        val errBody = response.errorBody()?.string()
        val explicitErr =
          if (response.isSuccessful) ApiParsers.parseBackendErrorField(rawBody)
          else ApiParsers.parseErrorMessage(errBody ?: rawBody)

        if (response.isSuccessful && explicitErr == null) {
          val parsed = ApiParsers.parseLoginResponse(rawBody)
          if (parsed != null) {
            val displayName = parsed.displayName ?: cleanName
            tokenStore.saveAuthenticatedSession(
              token = parsed.token,
              username = parsed.username ?: cleanName,
              displayName = displayName,
            )
            return@withContext AuthResult.Success(displayName)
          } else {
            return@withContext AuthResult.Error("استجابة غير متوقعة من الخادم أثناء تسجيل الدخول")
          }
        }

        return@withContext when (response.code()) {
          400,
          401,
          403 -> AuthResult.InvalidCredentials(explicitErr ?: "اسم المستخدم أو كلمة المرور غير صحيحة")
          in 500..599 ->
            AuthResult.ServerUnreachable(
              "الخادم غير متاح حالياً (${response.code()}). يتطلب تسجيل الدخول لأول مرة الاتصال بالخادم."
            )
          else -> AuthResult.InvalidCredentials(explicitErr ?: "تعذر تسجيل الدخول (${response.code()})")
        }
      } catch (_: IOException) {
        AuthResult.ServerUnreachable(
          "لا يوجد اتصال بالخادم. يتطلب تسجيل الدخول لأول مرة الاتصال بالإنترنت للتحقق من حسابك."
        )
      } catch (e: Exception) {
        AuthResult.Error(e.localizedMessage ?: "حدث خطأ غير متوقع أثناء تسجيل الدخول")
      }
    }

  suspend fun signUp(name: String, password: String): AuthResult =
    withContext(Dispatchers.IO) {
      val cleanName = name.trim()
      val payload = mapOf("name" to cleanName, "password" to password)

      try {
        val response = apiService.signUp(payload)
        val rawBody = response.body()?.string()
        val errBody = response.errorBody()?.string()
        val explicitErr =
          if (response.isSuccessful) ApiParsers.parseBackendErrorField(rawBody)
          else ApiParsers.parseErrorMessage(errBody ?: rawBody)

        if (response.isSuccessful && explicitErr == null) {
          val successMsg =
            ApiParsers.parseSuccessMessage(rawBody) ?: "تم إنشاء الحساب بنجاح! يمكنك الآن تسجيل الدخول."
          return@withContext AuthResult.SignUpSuccess(successMsg)
        }

        return@withContext when (response.code()) {
          in 500..599 ->
            AuthResult.ServerUnreachable("الخادم غير متاح حالياً (${response.code()})")
          else -> AuthResult.Error(explicitErr ?: "تعذر إنشاء الحساب (${response.code()})")
        }
      } catch (_: IOException) {
        AuthResult.ServerUnreachable("تعذر الاتصال بالخادم. تحقق من اتصال الإنترنت.")
      } catch (e: Exception) {
        AuthResult.Error(e.localizedMessage ?: "حدث خطأ غير متوقع أثناء إنشاء الحساب")
      }
    }

  suspend fun logout() {
    // Only clear authentication session; never delete local Room data or pending ops.
    tokenStore.clearSessionOnly()
  }
}
