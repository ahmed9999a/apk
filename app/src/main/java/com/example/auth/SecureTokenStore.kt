package com.example.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.models.UserSession
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.sessionDataStore by preferencesDataStore(name = "secure_tenant_session")

class SecureTokenStore(private val context: Context) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _sessionFlow = MutableStateFlow(UserSession())
  val sessionFlow: StateFlow<UserSession> = _sessionFlow.asStateFlow()

  private val _isInitialized = MutableStateFlow(false)
  val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

  val lastSyncTimeFlow: Flow<Long?> =
    context.sessionDataStore.data.map { prefs -> prefs[KEY_LAST_SYNC_MILLIS] }

  val lastServerContactFlow: Flow<Long?> =
    context.sessionDataStore.data.map { prefs -> prefs[KEY_LAST_SERVER_CONTACT_MILLIS] }

  val darkThemePreferenceFlow: Flow<Boolean?> =
    context.sessionDataStore.data.map { prefs -> prefs[KEY_DARK_THEME] }

  init {
    scope.launch {
      loadPersistedSession()
    }
  }

  suspend fun loadPersistedSession(): UserSession {
    val prefs = context.sessionDataStore.data.first()
    val storedToken = prefs[KEY_ENCRYPTED_TOKEN]
    val decryptedToken = storedToken?.let { decryptToken(it) }
    val session =
      if (!decryptedToken.isNullOrBlank()) {
        UserSession(
          token = decryptedToken,
          username = prefs[KEY_USERNAME].orEmpty(),
          displayName = prefs[KEY_DISPLAY_NAME].orEmpty(),
          savedAtMillis = prefs[KEY_SAVED_AT_MILLIS] ?: 0L,
        )
      } else {
        UserSession()
      }
    _sessionFlow.value = session
    _isInitialized.value = true
    return session
  }

  fun currentToken(): String? = _sessionFlow.value.token

  suspend fun saveAuthenticatedSession(token: String, username: String, displayName: String) {
    val now = System.currentTimeMillis()
    val encrypted = encryptToken(token)
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_ENCRYPTED_TOKEN] = encrypted
      prefs[KEY_USERNAME] = username
      prefs[KEY_DISPLAY_NAME] = displayName
      prefs[KEY_SAVED_AT_MILLIS] = now
      prefs[KEY_LAST_SERVER_CONTACT_MILLIS] = now
    }
    _sessionFlow.value =
      UserSession(
        token = token,
        username = username,
        displayName = displayName,
        savedAtMillis = now,
      )
  }

  suspend fun clearSessionOnly() {
    context.sessionDataStore.edit { prefs ->
      prefs.remove(KEY_ENCRYPTED_TOKEN)
      prefs.remove(KEY_USERNAME)
      prefs.remove(KEY_DISPLAY_NAME)
      prefs.remove(KEY_SAVED_AT_MILLIS)
    }
    _sessionFlow.value = UserSession()
  }

  suspend fun setLastSyncTime(millis: Long) {
    context.sessionDataStore.edit { prefs ->
      prefs[KEY_LAST_SYNC_MILLIS] = millis
      prefs[KEY_LAST_SERVER_CONTACT_MILLIS] = millis
    }
  }

  suspend fun setLastServerContactTime(millis: Long) {
    context.sessionDataStore.edit { prefs -> prefs[KEY_LAST_SERVER_CONTACT_MILLIS] = millis }
  }

  suspend fun setDarkThemePreference(isDark: Boolean?) {
    context.sessionDataStore.edit { prefs ->
      if (isDark == null) {
        prefs.remove(KEY_DARK_THEME)
      } else {
        prefs[KEY_DARK_THEME] = isDark
      }
    }
  }

  private fun getOrCreateAesKey(): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val keyGenerator =
      KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec =
      KeyGenParameterSpec.Builder(
          KEYSTORE_ALIAS,
          KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    keyGenerator.init(spec)
    return keyGenerator.generateKey()
  }

  private fun encryptToken(plainText: String): String {
    return runCatching {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateAesKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
        "$KEYSTORE_PREFIX$ivB64:$dataB64"
      }
      .getOrElse {
        // Fallback encoding only when AndroidKeyStore is unavailable (e.g. JVM Robolectric tests)
        "$FALLBACK_PREFIX${Base64.encodeToString(plainText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)}"
      }
  }

  private fun decryptToken(stored: String): String? {
    if (stored.startsWith(FALLBACK_PREFIX)) {
      return runCatching {
          val encoded = stored.removePrefix(FALLBACK_PREFIX)
          String(Base64.decode(encoded, Base64.NO_WRAP), Charsets.UTF_8)
        }
        .getOrNull()
    }
    val raw = stored.removePrefix(KEYSTORE_PREFIX)
    val parts = raw.split(":")
    if (parts.size != 2) return null
    return runCatching {
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateAesKey(), GCMParameterSpec(128, iv))
        String(cipher.doFinal(encrypted), Charsets.UTF_8)
      }
      .getOrNull()
  }

  companion object {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEYSTORE_ALIAS = "tenant_manager_token_aes_key"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEYSTORE_PREFIX = "ks:"
    private const val FALLBACK_PREFIX = "fb:"

    private val KEY_ENCRYPTED_TOKEN = stringPreferencesKey("encrypted_auth_token")
    private val KEY_USERNAME = stringPreferencesKey("username")
    private val KEY_DISPLAY_NAME = stringPreferencesKey("display_name")
    private val KEY_SAVED_AT_MILLIS = longPreferencesKey("session_saved_at_millis")
    private val KEY_LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
    private val KEY_LAST_SERVER_CONTACT_MILLIS = longPreferencesKey("last_server_contact_millis")
    private val KEY_DARK_THEME = booleanPreferencesKey("dark_theme")
  }
}
