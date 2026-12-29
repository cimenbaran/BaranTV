package dev.barantv.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Network as DeviceNetwork
import dev.barantv.Network
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

internal fun networkUpdates(context: Context) = callbackFlow {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    if (manager == null) {
        trySend(Network.UNKNOWN)
        close()
        return@callbackFlow
    }
    val callback = object : ConnectivityManager.NetworkCallback() {
        private var current: DeviceNetwork? = null

        override fun onCapabilitiesChanged(network: DeviceNetwork, caps: NetworkCapabilities) {
            current = network
            trySend(
                when {
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Network.ETHERNET
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Network.WIFI
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) -> Network.ONLINE
                    else -> Network.UNKNOWN
                }
            )
        }

        override fun onLost(network: DeviceNetwork) {
            if (network == current || current == null) {
                current = null
                trySend(Network.OFFLINE)
            }
        }
    }
    try {
        // A default callback does not emit an initial event when disconnected.
        if (manager.activeNetwork == null) trySend(Network.OFFLINE)
        manager.registerDefaultNetworkCallback(callback)
    } catch (_: SecurityException) {
        trySend(Network.UNKNOWN)
        close()
        return@callbackFlow
    }
    awaitClose { manager.unregisterNetworkCallback(callback) }
}.distinctUntilChanged()
