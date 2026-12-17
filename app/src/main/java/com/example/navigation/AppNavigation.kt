package com.example.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.AppContainer
import com.example.auth.AuthViewModel
import com.example.auth.LoginScreen
import com.example.ui.dashboard.DashboardViewModel
import com.example.ui.discounts.DiscountsViewModel
import com.example.ui.extras.ExtrasViewModel
import com.example.ui.tenants.TenantsViewModel
import com.example.ui.theme.BrandPrimary
import kotlinx.coroutines.launch

const val ROUTE_LOGIN = "login"
const val ROUTE_WORKSPACE = "workspace"

@Composable
fun AppNavigation(
  container: AppContainer,
  isDarkTheme: Boolean,
  onToggleTheme: () -> Unit,
) {
  val isInitialized by container.tokenStore.isInitialized.collectAsStateWithLifecycle()
  val session by container.tokenStore.sessionFlow.collectAsStateWithLifecycle()
  val scope = rememberCoroutineScope()
  var sessionExpiredNotice by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    container.networkClient.unauthorizedEvents.collect {
      sessionExpiredNotice = true
    }
  }

  if (!isInitialized) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator(color = BrandPrimary)
    }
    return
  }

  val navController = rememberNavController()
  val startDestination = if (session.isAuthenticated) ROUTE_WORKSPACE else ROUTE_LOGIN

  LaunchedEffect(session.isAuthenticated) {
    val currentRoute = navController.currentBackStackEntry?.destination?.route
    if (!session.isAuthenticated && currentRoute != ROUTE_LOGIN) {
      navController.navigate(ROUTE_LOGIN) {
        popUpTo(0) { inclusive = true }
      }
    } else if (session.isAuthenticated && currentRoute == ROUTE_LOGIN) {
      sessionExpiredNotice = false
      navController.navigate(ROUTE_WORKSPACE) {
        popUpTo(0) { inclusive = true }
      }
    }
  }

  NavHost(navController = navController, startDestination = startDestination) {
    composable(ROUTE_LOGIN) {
      val authViewModel: AuthViewModel =
        viewModel(factory = AuthViewModel.Factory(container.authRepository))
      LoginScreen(
        viewModel = authViewModel,
        sessionExpiredNotice = sessionExpiredNotice,
        onLoginSuccess = {
          sessionExpiredNotice = false
          val currentRoute = navController.currentBackStackEntry?.destination?.route
          if (currentRoute != ROUTE_WORKSPACE) {
            navController.navigate(ROUTE_WORKSPACE) {
              popUpTo(0) { inclusive = true }
            }
          }
        },
      )
    }

    composable(ROUTE_WORKSPACE) {
      val dashboardViewModel: DashboardViewModel =
        viewModel(
          factory =
            DashboardViewModel.Factory(
              container.tenantRepository,
              container.discountRepository,
              container.syncEngine,
              container.database.dashboardSnapshotDao(),
            )
        )
      val tenantsViewModel: TenantsViewModel =
        viewModel(factory = TenantsViewModel.Factory(container.tenantRepository))
      val discountsViewModel: DiscountsViewModel =
        viewModel(factory = DiscountsViewModel.Factory(container.discountRepository))
      val extrasViewModel: ExtrasViewModel =
        viewModel(factory = ExtrasViewModel.Factory(container.shareRepository))

      MainWorkspaceScreen(
        session = session,
        isDarkTheme = isDarkTheme,
        onToggleTheme = onToggleTheme,
        onLogout = {
          scope.launch {
            sessionExpiredNotice = false
            container.authRepository.logout()
          }
        },
        dashboardViewModel = dashboardViewModel,
        tenantsViewModel = tenantsViewModel,
        discountsViewModel = discountsViewModel,
        extrasViewModel = extrasViewModel,
      )
    }
  }
}
