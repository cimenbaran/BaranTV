package dev.barantv

import android.graphics.Bitmap
import kotlinx.coroutines.flow.StateFlow

// id is ComponentName.flattenToString(). All collections are immutable snapshots.
data class TvApp(
    val id: String,
    val label: String,
    val version: String? = null,
    val installedAt: Long? = null,
    val system: Boolean = false,
    val updatedAt: Long = 0
)

enum class Network { UNKNOWN, OFFLINE, WIFI, ETHERNET, ONLINE }
enum class Accent { CYAN, PURPLE, BLUE, GREEN, ORANGE, PINK }
enum class Toggle {
    PURE_DARK, WALLPAPER, CLOCK_24, FOCUS_ANIMATION, REDUCE_MOTION, HIGH_VISIBILITY,
    SHOW_DATE, SHOW_RECENT, SEARCH_HISTORY
}
enum class Destination { STOCK, SETTINGS, APP_INFO, SYSTEM_APPS }
enum class Sort { ALPHABETICAL, FAVORITES, INSTALLED }

data class Prefs(
    val favorites: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    val recent: List<String> = emptyList(),
    val searches: List<String> = emptyList(),
    val accent: Accent = Accent.CYAN,
    val enabled: Set<Toggle> = setOf(
        Toggle.WALLPAPER, Toggle.CLOCK_24, Toggle.FOCUS_ANIMATION,
        Toggle.SHOW_DATE, Toggle.SHOW_RECENT, Toggle.SEARCH_HISTORY
    )
) {
    operator fun contains(key: Toggle) = key in enabled
    val animate get() = Toggle.FOCUS_ANIMATION in this && Toggle.REDUCE_MOTION !in this
}

data class LauncherState(
    val apps: List<TvApp> = emptyList(), // Includes hidden, A–Z
    val prefs: Prefs = Prefs(),
    val network: Network = Network.UNKNOWN,
    val loading: Boolean = true,
    val error: String? = null, // refresh/read failure
    val message: String? = null, // actionable feedback, cleared with Dismiss
    val stockAvailable: Boolean = false,
    val resetRevision: Long = 0
)

sealed interface Event {
    data class Open(val id: String, val query: String? = null) : Event
    data class Info(val id: String) : Event
    data class Go(val destination: Destination) : Event
    data class Favorite(val id: String) : Event
    data class Hide(val id: String, val hidden: Boolean) : Event
    data class Order(val ids: List<String>) : Event
    data class SetToggle(val key: Toggle, val value: Boolean) : Event
    data class SetAccent(val accent: Accent) : Event
    data class Submit(val query: String) : Event
    data object ClearRecent : Event
    data object ClearSearches : Event
    data object Reset : Event
    data object Refresh : Event
    data object Dismiss : Event
}

interface Launcher {
    val state: StateFlow<LauncherState>
    fun send(event: Event)
    suspend fun icon(app: TvApp): Bitmap?
}
