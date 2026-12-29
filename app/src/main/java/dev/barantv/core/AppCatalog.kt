package dev.barantv.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.res.Resources
import androidx.core.content.ContextCompat
import dev.barantv.TvApp
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

internal class AppCatalog(private val context: Context) {
    private val pm = context.packageManager

    /** Runs on IO. Skip transiently unavailable metadata, never invent an install date. */
    fun scan(): List<TvApp> {
        val packages = mutableMapOf<String, PackageInfo?>()
        return pm.queryIntentActivities(leanback(), 0).asSequence().mapNotNull { result ->
            val activity = result.activityInfo ?: return@mapNotNull null
            if (activity.packageName == context.packageName) return@mapNotNull null
            val candidate = activity.asCandidate(context)
            if (!candidate.accessible) return@mapNotNull null
            val info = packages.getOrPut(activity.packageName) {
                try {
                    pm.getPackageInfo(activity.packageName, 0)
                } catch (_: PackageManager.NameNotFoundException) {
                    null
                }
            }
            val label = try {
                result.loadLabel(pm)?.toString()?.trim()?.takeIf(String::isNotEmpty)
            } catch (_: Resources.NotFoundException) {
                null
            }
            TvApp(
                id = candidate.component,
                label = label ?: activity.packageName,
                version = info?.versionName?.takeIf(String::isNotBlank),
                installedAt = info?.firstInstallTime?.takeIf { it > 0L },
                updatedAt = info?.lastUpdateTime ?: 0L,
                system = candidate.system
            )
        }.distinctBy(TvApp::id).sortedWith(alphabetical()).toList()
    }

    val changes = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                // Updates send paired remove/add events. Don't drop preferences mid-update.
                if (intent.action == Intent.ACTION_PACKAGE_REMOVED &&
                    intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
                ) return
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        try {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        } catch (_: SecurityException) {
            // Some firmware restricts dynamic receivers. onResume and Refresh still rescan.
            close()
            return@callbackFlow
        }
        awaitClose { context.unregisterReceiver(receiver) }
    }.conflate()
}
