package dev.barantv.gaming

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import dev.barantv.core.asCandidate
import dev.barantv.core.leanback
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

private const val DEFAULT_SUNSHINE_PORT = 47989
private const val CONNECT_TIMEOUT_MS = 1800

internal class AndroidGaming(private val context: Context) : GamingPlatform {
    private val manager = context.getSystemService(ConnectivityManager::class.java)
    private val pm = context.packageManager

    private fun lan(): Network? {
        val service = manager ?: return null
        val active = service.activeNetwork ?: return null
        val caps = service.getNetworkCapabilities(active) ?: return null
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)) return null
        return active.takeIf {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        }
    }

    override suspend fun inspect(): ClientSnapshot = withContext(Dispatchers.IO) {
        val network = lan()?.networkHandle
        val request = leanback().setPackage(CLIENT_PACKAGE)
        val found = pm.queryIntentActivities(request, 0).any {
            val info = it.activityInfo ?: return@any false
            acceptsClient(info.packageName, info.name, info.asCandidate(context).accessible)
        }
        if (!found) return@withContext ClientSnapshot(Client.MISSING, network = network)
        try {
            val info = pm.getPackageInfo(CLIENT_PACKAGE, 0)
            ClientSnapshot(Client.AVAILABLE, info.versionName, network, info.lastUpdateTime)
        } catch (_: PackageManager.NameNotFoundException) {
            ClientSnapshot(Client.MISSING, network = network)
        }
    }

    override suspend fun probe(host: Host, expectedNetwork: Long): Reach = withContext(Dispatchers.IO) {
        val network = lan()?.takeIf { it.networkHandle == expectedNetwork } ?: return@withContext Reach.UNKNOWN
        val bytes = manager?.getLinkProperties(network)?.linkAddresses?.firstNotNullOfOrNull {
            lanPeer(it.address.address, it.prefixLength, host.address)
        } ?: return@withContext Reach.UNKNOWN
        val destination = InetSocketAddress(InetAddress.getByAddress(bytes), DEFAULT_SUNSHINE_PORT)
        // Network-bound socket. No protocol bytes, TLS changes, name resolution or authentication.
        val socket = network.socketFactory.createSocket()
        suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation {
                try { socket.close() } catch (_: IOException) { /* Already closing. */ }
            }
            val result = try {
                socket.use { it.connect(destination, CONNECT_TIMEOUT_MS) }
                Reach.ONLINE
            } catch (_: IOException) {
                Reach.OFFLINE
            }
            continuation.resume(if (lan() == network) result else Reach.UNKNOWN)
        }
    }

    // The Main dispatcher owns the cancellation/dispatch boundary. Never call
    // ShortcutTrampoline, request a wake, attach host extras or automate the client.
    override fun openClient(): Boolean = try {
        val request = leanback().setComponent(ComponentName(CLIENT_PACKAGE, CLIENT_ENTRY))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        context.startActivity(request)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
