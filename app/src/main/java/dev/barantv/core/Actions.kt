package dev.barantv.core

import dev.barantv.Destination
import dev.barantv.Event
import dev.barantv.InputStatus
import dev.barantv.LauncherState
import dev.barantv.isHdmiKey

internal const val STOCK_PACKAGE = "com.google.android.apps.tv.launcherx"
internal const val STOCK_ID = "$STOCK_PACKAGE/$STOCK_PACKAGE.home.HomeActivity"

internal const val TV_PLAYER_PACKAGE = "com.tcl.tv"
internal const val TV_PLAYER_ID = "$TV_PLAYER_PACKAGE/com.tcl.player.TVActivity"

internal sealed interface Target {
    data class Hdmi(val inputId: String) : Target
    data class App(val component: String) : Target
    data class Details(val packageName: String) : Target
    data object Stock : Target
    data object Settings : Target
    data object InstalledApps : Target
}

internal data class Candidate(
    val component: String,
    val system: Boolean,
    val accessible: Boolean
)

internal fun route(event: Event, state: LauncherState, ownPackage: String): Target? = when (event) {
    is Event.Go -> when (event.destination) {
        Destination.SETTINGS -> Target.Settings
        Destination.SYSTEM_APPS -> Target.InstalledApps
        Destination.APP_INFO -> Target.Details(ownPackage)
        Destination.STOCK -> Target.Stock
    }
    is Event.Info -> state.apps.firstOrNull { it.id == event.id }
        ?.let { Target.Details(it.id.substringBefore('/')) }
    is Event.Open -> if (event.id.isHdmiKey()) {
        state.inputs.firstOrNull { it.id == event.id && it.status != InputStatus.UNAVAILABLE }
            ?.let { Target.Hdmi(it.inputId) }
    } else {
        state.apps.firstOrNull { it.id == event.id && it.id !in state.prefs.hidden }
            ?.let { Target.App(it.id) }
    }
    else -> null
}

internal fun Target.accepts(candidate: Candidate, ownPackage: String): Boolean {
    if (!candidate.accessible || candidate.component.substringBefore('/') == ownPackage) return false
    return when (this) {
        is Target.Hdmi -> candidate.system && candidate.component == TV_PLAYER_ID
        is Target.App -> component == candidate.component
        Target.Stock -> candidate.system && candidate.component == STOCK_ID
        else -> candidate.system
    }
}

internal interface ActionDriver {
    fun resolve(target: Target): Candidate?
    fun start(target: Target, component: String): Boolean
}

internal enum class Outcome { DISPATCHED, UNAVAILABLE, DENIED }

internal class Actions(private val driver: ActionDriver, private val ownPackage: String) {
    fun stockAvailable() = try {
        driver.resolve(Target.Stock)?.let { Target.Stock.accepts(it, ownPackage) } == true
    } catch (_: SecurityException) {
        false
    }

    fun dispatch(target: Target): Outcome {
        return try {
            val found = driver.resolve(target)
            when {
                found == null || !target.accepts(found, ownPackage) -> Outcome.UNAVAILABLE
                driver.start(target, found.component) -> Outcome.DISPATCHED
                else -> Outcome.UNAVAILABLE
            }
        } catch (_: SecurityException) {
            Outcome.DENIED
        }
    }
}

internal fun Target.failure(outcome: Outcome): String {
    val prefix = if (outcome == Outcome.DENIED) "Access denied." else "Unavailable."
    val next = when (this) {
        Target.Stock -> "Open Android Settings, then Apps. Check the default Home app if offered."
        Target.Settings -> "Use your remote’s Settings button."
        Target.InstalledApps, is Target.Details -> "Open Android Settings, then Apps."
        is Target.App -> "Refresh the app list in Settings → Applications."
        is Target.Hdmi -> "Select HDMI with the INPUT button on your TV remote."
    }
    return "$prefix $next"
}
