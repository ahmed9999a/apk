package com.example.data.api

import com.example.data.models.ShareLink
import com.example.data.models.TenantState
import com.example.utils.Formatters
import com.squareup.moshi.JsonClass
import java.net.URLEncoder
import org.json.JSONArray
import org.json.JSONObject

@JsonClass(generateAdapter = true)
data class TenantRequest(
  val name: String,
  val price: Double,
  val state: String,
  val created_at: String,
)

@JsonClass(generateAdapter = true)
data class DiscountRequest(
  val name: String,
  val price: Double,
  val created_at: String,
)

@JsonClass(generateAdapter = true)
data class CreateShareRequest(
  val permission: String = "read_only",
  val permanent: Boolean = true,
)

data class RemoteTenantDto(
  val id: Long,
  val name: String,
  val price: Double,
  val state: TenantState,
  val createdAt: String,
)

data class RemoteDiscountDto(
  val id: Long,
  val name: String,
  val price: Double,
  val createdAt: String,
)

data class LoginResponseData(
  val token: String,
  val username: String?,
  val displayName: String?,
)

object ApiParsers {
  fun parseTenantsResponse(rawBody: String): List<RemoteTenantDto> {
    val trimmed = rawBody.trim()
    if (trimmed.isEmpty()) return emptyList()

    val array: JSONArray =
      when {
        trimmed.startsWith("[") -> JSONArray(trimmed)
        trimmed.startsWith("{") -> {
          val obj = JSONObject(trimmed)
          obj.optJSONArray("items")
            ?: obj.optJSONArray("data")
            ?: obj.optJSONArray("tenants")
            ?: JSONArray()
        }
        else -> return emptyList()
      }

    val result = mutableListOf<RemoteTenantDto>()
    for (i in 0 until array.length()) {
      val element = array.opt(i) ?: continue
      when (element) {
        is JSONArray -> {
          if (element.length() >= 4) {
            val id = element.optLong(0, -1L)
            if (id > 0L) {
              val name = element.optString(1, "").trim()
              val price = element.optDouble(2, 0.0)
              val state = TenantState.fromApi(element.optString(3, "unpaid"))
              val createdAt = Formatters.cleanApiDate(element.optString(4, ""))
              result.add(RemoteTenantDto(id, name, price, state, createdAt))
            }
          }
        }
        is JSONObject -> {
          val id = element.optLong("id", -1L)
          if (id > 0L) {
            val name = element.optString("name", "").trim()
            val price = element.optDouble("price", 0.0)
            val state = TenantState.fromApi(element.optString("state", "unpaid"))
            val createdAt = Formatters.cleanApiDate(element.optString("created_at", ""))
            result.add(RemoteTenantDto(id, name, price, state, createdAt))
          }
        }
      }
    }
    return result
  }

  fun parseDiscountsResponse(rawBody: String): List<RemoteDiscountDto> {
    val trimmed = rawBody.trim()
    if (trimmed.isEmpty()) return emptyList()

    val array: JSONArray =
      when {
        trimmed.startsWith("[") -> JSONArray(trimmed)
        trimmed.startsWith("{") -> {
          val obj = JSONObject(trimmed)
          obj.optJSONArray("discounts")
            ?: obj.optJSONArray("items")
            ?: obj.optJSONArray("data")
            ?: JSONArray()
        }
        else -> return emptyList()
      }

    val result = mutableListOf<RemoteDiscountDto>()
    for (i in 0 until array.length()) {
      val element = array.opt(i) ?: continue
      when (element) {
        is JSONArray -> {
          if (element.length() >= 3) {
            val id = element.optLong(0, -1L)
            if (id > 0L) {
              val name = element.optString(1, "").trim()
              val price = element.optDouble(2, 0.0)
              val createdAt = Formatters.cleanApiDate(element.optString(3, ""))
              result.add(RemoteDiscountDto(id, name, price, createdAt))
            }
          }
        }
        is JSONObject -> {
          val id = element.optLong("id", -1L)
          if (id > 0L) {
            val name = element.optString("name", "").trim()
            val price = element.optDouble("price", 0.0)
            val createdAt = Formatters.cleanApiDate(element.optString("created_at", ""))
            result.add(RemoteDiscountDto(id, name, price, createdAt))
          }
        }
      }
    }
    return result
  }

  fun parseCreatedId(rawBody: String?): Long? {
    if (rawBody.isNullOrBlank()) return null
    val trimmed = rawBody.trim()
    return runCatching {
        when {
          trimmed.startsWith("{") -> {
            val obj = JSONObject(trimmed)
            val id =
              when {
                obj.has("id") -> obj.optLong("id", -1L)
                obj.has("item_id") -> obj.optLong("item_id", -1L)
                obj.has("discount_id") -> obj.optLong("discount_id", -1L)
                obj.has("data") && obj.optJSONObject("data") != null ->
                  obj.getJSONObject("data").optLong("id", -1L)
                else -> -1L
              }
            id.takeIf { it > 0L }
          }
          trimmed.startsWith("[") -> {
            val arr = JSONArray(trimmed)
            arr.optLong(0, -1L).takeIf { it > 0L }
          }
          else -> trimmed.toLongOrNull()?.takeIf { it > 0L }
        }
      }
      .getOrNull()
  }

  fun parseLoginResponse(rawBody: String?): LoginResponseData? {
    if (rawBody.isNullOrBlank()) return null
    val trimmed = rawBody.trim()
    if (!trimmed.startsWith("{")) return null
    return runCatching {
        val obj = JSONObject(trimmed)
        if (obj.has("error") && obj.optString("error", "").isNotBlank() && obj.optString("error") != "null") {
          return null
        }
        val token =
          listOf("token", "access_token", "jwt", "auth_token", "key")
            .firstNotNullOfOrNull { key ->
              obj.optString(key, "").takeIf { it.isNotBlank() && it != "null" }
            }
            ?: obj.optJSONObject("data")?.let { dataObj ->
              listOf("token", "access_token", "jwt")
                .firstNotNullOfOrNull { key ->
                  dataObj.optString(key, "").takeIf { it.isNotBlank() && it != "null" }
                }
            }
            ?: return null

        val userObj = obj.optJSONObject("user") ?: obj.optJSONObject("data")?.optJSONObject("user")
        val username =
          userObj?.optString("name", "")?.takeIf { it.isNotBlank() && it != "null" }
            ?: userObj?.optString("username", "")?.takeIf { it.isNotBlank() && it != "null" }
            ?: obj.optString("name", "").takeIf { it.isNotBlank() && it != "null" }
            ?: obj.optString("username", "").takeIf { it.isNotBlank() && it != "null" }
        val displayName =
          userObj?.optString("full_name", "")?.takeIf { it.isNotBlank() && it != "null" }
            ?: obj.optString("user_name", "").takeIf { it.isNotBlank() && it != "null" }
            ?: username

        LoginResponseData(token = token, username = username, displayName = displayName)
      }
      .getOrNull()
  }

  fun parseSuccessMessage(rawBody: String?): String? {
    if (rawBody.isNullOrBlank()) return null
    val trimmed = rawBody.trim()
    if (!trimmed.startsWith("{")) return null
    return runCatching {
        val obj = JSONObject(trimmed)
        obj.optString("message", "").takeIf { it.isNotBlank() && it != "null" }
      }
      .getOrNull()
  }

  fun isTokenErrorResponse(rawBody: String?): Boolean {
    val err = parseBackendErrorField(rawBody)?.lowercase() ?: return false
    return err.contains("token") || err.contains("unauthorized") || err.contains("expired") || err.contains("auth")
  }

  /** Checks strictly for an explicit "error" field (used on HTTP 2xx JSON responses). */
  fun parseBackendErrorField(rawBody: String?): String? {
    if (rawBody.isNullOrBlank()) return null
    val trimmed = rawBody.trim()
    if (!trimmed.startsWith("{")) return null
    return runCatching {
        val obj = JSONObject(trimmed)
        obj.optString("error", "").takeIf { it.isNotBlank() && it != "null" }
      }
      .getOrNull()
  }

  /** Checks common error keys (used on HTTP 4xx/5xx error bodies). */
  fun parseErrorMessage(rawBody: String?): String? {
    if (rawBody.isNullOrBlank()) return null
    val trimmed = rawBody.trim()
    if (!trimmed.startsWith("{")) return null
    return runCatching {
        val obj = JSONObject(trimmed)
        listOf("error", "message", "detail", "msg")
          .firstNotNullOfOrNull { key ->
            obj.optString(key, "").takeIf { it.isNotBlank() && it != "null" }
          }
      }
      .getOrNull()
  }

  fun parseSharesResponse(
    rawBody: String,
    baseApiUrl: String = "https://asss.pythonanywhere.com",
  ): List<ShareLink> {
    val trimmed = rawBody.trim()
    if (trimmed.isEmpty()) return emptyList()

    val array: JSONArray =
      when {
        trimmed.startsWith("[") -> JSONArray(trimmed)
        trimmed.startsWith("{") -> {
          val obj = JSONObject(trimmed)
          obj.optJSONArray("shares")
            ?: obj.optJSONArray("data")
            ?: obj.optJSONArray("links")
            ?: JSONArray()
        }
        else -> return emptyList()
      }

    val result = mutableListOf<ShareLink>()
    for (i in 0 until array.length()) {
      val obj = array.optJSONObject(i) ?: continue
      parseShareObject(obj, baseApiUrl)?.let { result.add(it) }
    }
    return result
  }

  fun parseCreatedShareResponse(
    rawBody: String?,
    baseApiUrl: String = "https://asss.pythonanywhere.com",
  ): ShareLink? {
    if (rawBody.isNullOrBlank()) return null
    val trimmed = rawBody.trim()
    if (!trimmed.startsWith("{")) return null
    return runCatching {
        val obj = JSONObject(trimmed)
        val target = obj.optJSONObject("share") ?: obj.optJSONObject("data") ?: obj
        parseShareObject(target, baseApiUrl)
      }
      .getOrNull()
  }

  private fun parseShareObject(obj: JSONObject, baseApiUrl: String): ShareLink? {
    val token = obj.optString("token", "").trim().takeIf { it.isNotEmpty() && it != "null" } ?: ""
    val rawId =
      when {
        obj.has("id") && !obj.isNull("id") -> obj.opt("id")?.toString()?.trim().orEmpty()
        else -> ""
      }
    val id = rawId.ifBlank { token }
    if (id.isBlank() && token.isBlank()) return null

    val explicitUrl =
      listOf("url", "share_url")
        .firstNotNullOfOrNull { key ->
          obj.optString(key, "").trim().takeIf { it.isNotEmpty() && it != "null" }
        }
    val url =
      explicitUrl
        ?: if (token.isNotBlank()) {
          "${baseApiUrl.trimEnd('/')}/view/${URLEncoder.encode(token, "UTF-8")}"
        } else {
          ""
        }
    val createdAt =
      obj.optString("created_at", "").trim().takeIf { it.isNotEmpty() && it != "null" } ?: ""
    val isActive = !obj.has("active") || obj.optBoolean("active", true)
    val expiresAt =
      obj.optString("expires_at", "").trim().takeIf { it.isNotEmpty() && it != "null" }
    val isPermanent = (!obj.has("permanent") || obj.optBoolean("permanent", true)) && expiresAt == null

    return ShareLink(
      id = id,
      token = token,
      url = url,
      createdAt = createdAt,
      isActive = isActive,
      isPermanent = isPermanent,
      expiresAt = expiresAt,
    )
  }
}
