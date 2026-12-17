package com.example.data.api

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface TenantApiService {
  // Authentication (exact endpoints from backend)
  @POST("log")
  suspend fun logIn(@Body body: Map<String, String>): Response<ResponseBody>

  @POST("signup")
  suspend fun signUp(@Body body: Map<String, String>): Response<ResponseBody>

  // Tenants
  @GET("items")
  suspend fun getItems(): Response<ResponseBody>

  @POST("items")
  suspend fun createItem(@Body request: TenantRequest): Response<ResponseBody>

  @PUT("items/{id}")
  suspend fun updateItem(@Path("id") id: Long, @Body request: TenantRequest): Response<ResponseBody>

  @DELETE("items/{id}")
  suspend fun deleteItem(@Path("id") id: Long): Response<ResponseBody>

  // Discounts
  @GET("discounts")
  suspend fun getDiscounts(): Response<ResponseBody>

  @POST("discounts")
  suspend fun createDiscount(@Body request: DiscountRequest): Response<ResponseBody>

  @DELETE("discounts/{id}")
  suspend fun deleteDiscount(@Path("id") id: Long): Response<ResponseBody>

  // Read-Only Account Shares
  @GET("shares")
  suspend fun getShares(): Response<ResponseBody>

  @POST("shares")
  suspend fun createShare(@Body request: CreateShareRequest): Response<ResponseBody>

  @DELETE("shares/{id}")
  suspend fun deleteShare(@Path("id") id: String): Response<ResponseBody>
}
