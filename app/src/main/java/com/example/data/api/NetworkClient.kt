package com.example.data.api

import com.example.auth.SecureTokenStore
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class AuthInterceptor(
  private val tokenStore: SecureTokenStore,
  private val onUnauthorized: () -> Unit,
) : Interceptor {
  override fun intercept(chain: Interceptor.Chain): Response {
    val originalRequest = chain.request()
    val path = originalRequest.url.encodedPath
    val isPublicAuthEndpoint = path.endsWith("/log") || path.endsWith("/signup")

    val token = tokenStore.currentToken()
    val request =
      if (!isPublicAuthEndpoint && !token.isNullOrBlank()) {
        originalRequest.newBuilder().header("Authorization", "Bearer $token").build()
      } else {
        originalRequest
      }

    val response = chain.proceed(request)
    if ((response.code == 401 || response.code == 403) && !isPublicAuthEndpoint) {
      onUnauthorized()
    }
    return response
  }
}

class NetworkClient(private val tokenStore: SecureTokenStore) {
  private val _unauthorizedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
  val unauthorizedEvents: SharedFlow<Unit> = _unauthorizedEvents.asSharedFlow()

  val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

  private val loggingInterceptor =
    HttpLoggingInterceptor().apply {
      level = HttpLoggingInterceptor.Level.BASIC
      redactHeader("Authorization")
    }

  private val okHttpClient: OkHttpClient =
    OkHttpClient.Builder()
      .addInterceptor(
        AuthInterceptor(
          tokenStore = tokenStore,
          onUnauthorized = { _unauthorizedEvents.tryEmit(Unit) },
        )
      )
      .addInterceptor(loggingInterceptor)
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .build()

  val apiService: TenantApiService =
    Retrofit.Builder()
      .baseUrl(BASE_URL)
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(TenantApiService::class.java)

  companion object {
    const val BASE_URL = "https://asss.pythonanywhere.com/"
  }
}
