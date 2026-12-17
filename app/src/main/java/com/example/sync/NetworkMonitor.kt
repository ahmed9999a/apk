package com.example.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NetworkMonitor(context: Context) {
  private val connectivityManager =
    context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

  private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
  val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

  private var onConnectedListener: (() -> Unit)? = null

  private val networkCallback =
    object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        val wasOffline = !_isOnline.value
        val online = checkCurrentConnectivity()
        _isOnline.value = online
        if (online && wasOffline) {
          onConnectedListener?.invoke()
        }
      }

      override fun onCapabilitiesChanged(
        network: Network,
        networkCapabilities: NetworkCapabilities,
      ) {
        val wasOffline = !_isOnline.value
        val online =
          networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        _isOnline.value = online
        if (online && wasOffline) {
          onConnectedListener?.invoke()
        }
      }

      override fun onLost(network: Network) {
        _isOnline.value = checkCurrentConnectivity()
      }
    }

  init {
    runCatching {
      val request =
        NetworkRequest.Builder()
          .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
          .build()
      connectivityManager.registerNetworkCallback(request, networkCallback)
    }
  }

  @androidx.annotation.VisibleForTesting
  internal var testConnectivityOverride: Boolean? = null

  @androidx.annotation.VisibleForTesting
  internal fun setOnlineForTesting(online: Boolean?) {
    val prev = _isOnline.value
    testConnectivityOverride = online
    val current = checkCurrentConnectivity()
    _isOnline.value = current
    if (online == true && !prev) {
      onConnectedListener?.invoke()
    }
  }

  fun setOnConnectedListener(listener: () -> Unit) {
    onConnectedListener = listener
  }

  fun checkCurrentConnectivity(): Boolean {
    testConnectivityOverride?.let { return it }
    val activeNetwork = connectivityManager.activeNetwork ?: return false
    val caps = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }
}
