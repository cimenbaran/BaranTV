package dev.barantv.gaming

import kotlinx.coroutines.flow.StateFlow

data class Host(val id: String, val name: String, val address: String)
data class Game(val id: String, val title: String, val hostId: String? = null)

enum class Profile(val label: String, val width: Int, val height: Int, val mbps: Int) {
    PERFORMANCE("Performance", 1920, 1080, 20),
    BALANCED("Balanced", 2560, 1440, 30),
    QUALITY("Quality", 3840, 2160, 40),
    MAXIMUM("Maximum", 3840, 2160, 80);

    val summary get() = "${if (height == 2160) "4K" else "${height}p"} · 60 FPS · $mbps Mbps"
}

data class Library(
    val hosts: List<Host> = emptyList(),
    val selectedId: String? = null,
    val games: List<Game> = emptyList(),
    val favorites: Set<String> = emptySet(),
    val recent: List<String> = emptyList(), // Game IDs of dispatched client requests only.
    val requested: Profile = Profile.PERFORMANCE
) {
    val host get() = hosts.find { it.id == selectedId }
    fun game(id: String?) = games.find { it.id == id }
}

enum class Reach { UNKNOWN, CHECKING, ONLINE, OFFLINE }
enum class Pairing { UNKNOWN, UNPAIRED, PAIRED }
enum class Client { UNKNOWN, MISSING, AVAILABLE }
enum class Session { UNKNOWN, ACTIVE }
enum class Stage { IDLE, CHECKING, DISPATCHING, FAILED, HANDED_OFF }

sealed interface Target {
    data object Desktop : Target
    data object Steam : Target
    data object ClientOnly : Target
    data class Entry(val id: String) : Target
}

data class Launch(
    val id: Long = 0,
    val target: Target = Target.ClientOnly,
    val stage: Stage = Stage.IDLE,
    val error: String? = null
) {
    val visible get() = stage in setOf(Stage.CHECKING, Stage.DISPATCHING, Stage.FAILED)
}

data class GamingState(
    val library: Library = Library(),
    val loading: Boolean = true,
    val client: Client = Client.UNKNOWN,
    val version: String? = null,
    val reach: Reach = Reach.UNKNOWN, // For the selected host only.
    val pairing: Pairing = Pairing.UNKNOWN,
    val session: Session = Session.UNKNOWN,
    val launch: Launch = Launch(),
    val evidence: Evidence = Evidence(),
    val message: String? = null
)

sealed interface GamingEvent {
    sealed interface Edit : GamingEvent
    data class SaveHost(val id: String?, val name: String, val address: String) : Edit
    data class SelectHost(val id: String) : Edit
    data class RemoveHost(val id: String) : Edit
    data class SaveGame(val id: String?, val title: String, val hostId: String?) : Edit
    data class RemoveGame(val id: String) : Edit
    data class Favorite(val id: String) : Edit
    data class Request(val profile: Profile) : Edit
    data object ClearHistory : Edit
    data object Refresh : GamingEvent
    data object CheckHost : GamingEvent
    data class Open(val target: Target) : GamingEvent
    data object Retry : GamingEvent
    data object Cancel : GamingEvent
    data object Dismiss : GamingEvent
    data object Leave : GamingEvent
    data class Record(val result: Observation) : GamingEvent
}

interface Gaming {
    val state: StateFlow<GamingState>
    fun send(event: GamingEvent)
}

interface GamingStorage {
    suspend fun read(): Library
    suspend fun edit(change: GamingEvent.Edit): Library
    suspend fun handedOff(gameId: String, hostId: String): Library
}
