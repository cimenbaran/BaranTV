package dev.barantv.gaming

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

// This file is private to the app and independent of the Launcher's reset and histories.
private val Context.gamingLibrary by preferencesDataStore(name = "gaming_library")

class LibraryStore(private val store: DataStore<Preferences>) : GamingStorage {
    constructor(context: Context) : this(context.applicationContext.gamingLibrary)

    override suspend fun read(): Library = withContext(Dispatchers.IO) {
        LibraryCodec.decode(store.data.first())
    }

    override suspend fun edit(change: GamingEvent.Edit): Library = update { it.applyEdit(change) }

    override suspend fun handedOff(gameId: String, hostId: String): Library =
        update { it.recordHandoff(gameId, hostId) }

    private suspend fun update(transform: (Library) -> Library): Library = withContext(Dispatchers.IO) {
        val saved = store.edit { data ->
            // Validation, ID allocation and dependent record changes share one transaction.
            val next = transform(LibraryCodec.decode(data))
            LibraryCodec.encode(data, next)
        }
        LibraryCodec.decode(saved)
    }
}

internal object LibraryCodec {
    private const val VERSION = 1
    private val schema = intPreferencesKey("schema")
    private val hosts = stringPreferencesKey("hosts")
    private val games = stringPreferencesKey("games")
    private val selected = stringPreferencesKey("selected_id")
    private val favorites = stringSetPreferencesKey("favorites")
    private val history = stringPreferencesKey("handoffs")
    private val profile = stringPreferencesKey("requested")
    private val uuid = Regex("[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}")

    // IDs, addresses and validated single-line labels cannot contain either delimiter.
    // Malformed or ambiguous identifiers never authorize a PC selection or game handoff.
    private fun rows(value: String?, limit: Int): List<List<String>> {
        val parsed = value.orEmpty().lineSequence().take(limit).map { it.split('\t', limit = 3) }
            .filter { it.size == 3 && uuid.matches(it[0]) }.toList()
        val counts = parsed.groupingBy { it[0] }.eachCount()
        return parsed.filter { counts[it[0]] == 1 }
    }

    fun decode(data: Preferences): Library = try {
        // Unversioned data uses current defaults for absent keys and upgrades on the next edit.
        if ((data[schema] ?: 0) !in 0..VERSION) throw IOException("Unsupported gaming library version.")
        val pcs = buildList<Host> {
            for ((id, address, name) in rows(data[hosts], HOST_LIMIT)) {
                if (!isPrivateAddress(address) || !name.validLibraryLabel(HOST_NAME_LIMIT)) continue
                if (any { it.address == address || it.name.equals(name.trim(), ignoreCase = true) }) continue
                add(Host(id, name.trim(), address))
            }
        }
        val pcIds = pcs.mapTo(mutableSetOf(), Host::id)
        val entries = rows(data[games], GAME_LIMIT).mapNotNull { (id, host, title) ->
            if (id in pcIds || !title.validLibraryLabel(GAME_TITLE_LIMIT)) null
            else Game(id, title.trim(), host.takeIf { it in pcIds })
        }
        val valid = entries.mapTo(mutableSetOf(), Game::id)
        val mapped = entries.filter { it.hostId != null }.mapTo(mutableSetOf(), Game::id)
        Library(
            hosts = pcs,
            selectedId = data[selected]?.takeIf { it in pcIds },
            games = entries,
            favorites = valid.intersect(data[favorites].orEmpty()),
            recent = data[history].orEmpty().lineSequence().filter { it in mapped }
                .distinct().take(HANDOFF_LIMIT).toList(),
            requested = Profile.entries.firstOrNull { it.name == data[profile] } ?: Profile.PERFORMANCE
        )
    } catch (_: ClassCastException) {
        // Protect an unreadable file from being overwritten with defaults.
        throw IOException("Unreadable gaming library.")
    }

    fun encode(data: MutablePreferences, library: Library) {
        data[schema] = VERSION
        data[hosts] = library.hosts.joinToString("\n") { "${it.id}\t${it.address}\t${it.name}" }
        data[games] = library.games.joinToString("\n") { "${it.id}\t${it.hostId.orEmpty()}\t${it.title}" }
        val pc = library.selectedId
        if (pc == null) data.remove(selected) else data[selected] = pc
        data[favorites] = library.favorites
        data[history] = library.recent.joinToString("\n")
        data[profile] = library.requested.name
    }
}
