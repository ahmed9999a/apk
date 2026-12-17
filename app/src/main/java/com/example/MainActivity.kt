package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.navigation.AppNavigation
import com.example.ui.theme.TenantManagerTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val container = (application as TenantManagerApp).container

    setContent {
      val darkPref by
        container.tokenStore.darkThemePreferenceFlow.collectAsStateWithLifecycle(initialValue = null)
      val systemDark = isSystemInDarkTheme()
      val effectiveDark = darkPref ?: systemDark
      val scope = rememberCoroutineScope()

      TenantManagerTheme(darkTheme = effectiveDark) {
        AppNavigation(
          container = container,
          isDarkTheme = effectiveDark,
          onToggleTheme = {
            scope.launch { container.tokenStore.setDarkThemePreference(!effectiveDark) }
          },
        )
      }
    }
  }
}
