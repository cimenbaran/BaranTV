package dev.barantv.core

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.FileDescriptor
import java.io.PrintWriter

/** A persistent escape hatch, independent of the preferences reset and process lifetime. */
internal object HomeRouting {
    // Main thread only. Record our own window's arrival, never keys or another app's content.
    var launcherFocusMs = 0L
        private set

    fun onLauncherFocused() { launcherFocusMs = SystemClock.uptimeMillis() }

    private val bound = MutableStateFlow(false)
    val connected = bound.asStateFlow()

    fun bound(value: Boolean) { bound.value = value }

    private fun settings(context: Context) =
        context.getSharedPreferences("home_routing", Context.MODE_PRIVATE)

    fun paused(context: Context) = settings(context).getBoolean("pause", false)

    fun pause(context: Context, value: Boolean) {
        settings(context).edit { putBoolean("pause", value) }
    }

    fun selected(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 29) return false
        return try {
            context.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_HOME) == true
        } catch (_: SecurityException) {
            false
        }
    }
}

/**
 * Android binds this service only through the Accessibility settings UI.
 * It has no access to view hierarchies, screenshots, key events or gestures.
 * Startup relies on a real stock Home window, never a blind timed launch.
 */
class HomeRedirectService : AccessibilityService() {
    private val policy = HomeRedirectPolicy()
    private var stockWindows = 0
    private var launches = 0
    private var rejected = 0

    override fun onServiceConnected() {
        HomeRouting.bound(true)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        HomeRouting.bound(false)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        HomeRouting.bound(false)
        super.onDestroy()
    }

    override fun onInterrupt() = Unit

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val sourcePackage = event.packageName?.toString()
        val windowClass = event.className?.toString()
        if (sourcePackage != STOCK_PACKAGE || windowClass != STOCK_ID.substringAfter('/')) return
        stockWindows++
        val eligible = policy.shouldRedirect(
            packageName = sourcePackage,
            className = windowClass,
            eventTimeMs = event.eventTime,
            nowMs = SystemClock.uptimeMillis(),
            interactive = getSystemService(PowerManager::class.java)?.isInteractive == true,
            unlocked = getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == false,
            holdsHomeRole = HomeRouting.selected(this),
            paused = HomeRouting.paused(this),
            launcherFocusMs = HomeRouting.launcherFocusMs
        )
        if (!eligible) return

        val request = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .setComponent(ComponentName(packageName, "dev.barantv.HomeEntry"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try {
            startActivity(request)
            launches++
        } catch (_: ActivityNotFoundException) {
            rejected++
        } catch (_: SecurityException) {
            rejected++
        }
    }

    // Diagnostics expose only aggregate counts for the current service instance.
    override fun dump(fd: FileDescriptor, writer: PrintWriter, args: Array<out String>) {
        writer.println("Home routing: stock=$stockWindows attempts=$launches rejected=$rejected")
        writer.println("paused=${HomeRouting.paused(this)} selected=${HomeRouting.selected(this)}")
    }
}
