package dev.barantv.gaming

import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LibraryStoreTest {
    @get:Rule val temp = TemporaryFolder()

    private val pc = UUID(0L, 1L).toString()
    private val entry = UUID(0L, 2L).toString()
    private val missing = UUID(0L, 3L).toString()
    private val address = listOf(172, 19, 4, 2).joinToString(".")

    @Test fun unversionedRowsMigrateWithoutCreatingUnknownHistoryOrChangingIdentity() {
        val raw = mutablePreferencesOf(
            stringPreferencesKey("hosts") to "$pc\t$address\tLocal",
            stringPreferencesKey("selected_id") to pc,
            stringPreferencesKey("games") to "$entry\t$pc\tLocal title",
            stringPreferencesKey("requested") to "old preset",
            stringSetPreferencesKey("favorites") to setOf(entry, missing),
            stringPreferencesKey("handoffs") to "$entry\n$missing\n$entry"
        )
        val library = LibraryCodec.decode(raw)
        assertEquals(listOf(Host(pc, "Local", address)), library.hosts)
        assertEquals(pc, library.selectedId)
        assertEquals(listOf(Game(entry, "Local title", pc)), library.games)
        assertEquals(setOf(entry), library.favorites)
        assertEquals(listOf(entry), library.recent)
        assertEquals(Profile.PERFORMANCE, library.requested)
        LibraryCodec.encode(raw, library)
        assertEquals(1, raw[intPreferencesKey("schema")])
        assertEquals(library, LibraryCodec.decode(raw))
    }

    @Test fun unsupportedOrWronglyTypedSchemasFailClosed() {
        val newer = mutablePreferencesOf(intPreferencesKey("schema") to 99)
        assertThrows(IOException::class.java) { LibraryCodec.decode(newer) }
        assertEquals(99, newer[intPreferencesKey("schema")])
        val wrongType = mutablePreferencesOf(stringPreferencesKey("schema") to "wrong")
        assertThrows(IOException::class.java) { LibraryCodec.decode(wrongType) }
    }

    @Test fun ambiguousOrInvalidPcsCannotBeSelectedEvenWithAnExistingGameMapping() {
        val row = "$pc\t$address\tLiving room"
        val raw = mutablePreferencesOf(
            stringPreferencesKey("hosts") to "$row\n$row\n$missing\tlocalhost\tTest",
            stringPreferencesKey("selected_id") to pc,
            stringPreferencesKey("games") to "invalid\n$entry\t$pc\tOne",
            stringSetPreferencesKey("favorites") to setOf(entry),
            stringPreferencesKey("handoffs") to entry
        )
        val saved = LibraryCodec.decode(raw)
        assertNull(saved.selectedId)
        assertTrue(saved.hosts.isEmpty())
        assertEquals(Game(entry, "One"), saved.game(entry))
        assertEquals(setOf(entry), saved.favorites)
        assertTrue(saved.recent.isEmpty())
        assertEquals(saved, saved.recordHandoff(entry, pc))
    }

    @Test fun multipleReopensPreserveOrderMappingsAndRequestedProfiles() = runBlocking {
        var last = Library()
        withStore { store ->
            assertEquals(last, store.read())
            val host = requireNotNull(store.edit(GamingEvent.SaveHost(null, "Ana PC", address)).host)
            val game = store.edit(GamingEvent.SaveGame(null, "İkinci Dünya", host.id)).games.single()
            store.edit(GamingEvent.SaveGame(null, "手動", null))
            store.edit(GamingEvent.Favorite(game.id))
            last = store.handedOff(game.id, host.id)
            assertEquals(listOf(game.id), last.recent)
            assertEquals(last, store.handedOff(game.id, missing))
        }
        for (profile in Profile.entries) {
            withStore { store ->
                assertEquals(last, store.read())
                val changed = store.edit(GamingEvent.Request(profile))
                assertEquals(last.copy(requested = profile), changed)
                last = changed
            }
        }
        withStore { store ->
            assertEquals(last, store.read())
            last = store.edit(GamingEvent.RemoveHost(requireNotNull(last.selectedId)))
        }
        withStore { store ->
            val saved = store.read()
            assertEquals(last, saved)
            assertTrue(saved.games.all { it.hostId == null })
            assertEquals(setOf(saved.games.first().id), saved.favorites)
            assertTrue(saved.recent.isEmpty())
        }
    }

    @Test fun concurrentEditsAreAtomicAndFailedValidationLeavesFileUntouched() = runBlocking {
        withStore { store ->
            val host = requireNotNull(store.edit(GamingEvent.SaveHost(null, "Main", address)).host)
            coroutineScope {
                repeat(20) { index ->
                    launch(Dispatchers.Default) {
                        store.edit(GamingEvent.SaveGame(null, "Local $index", host.id))
                    }
                }
            }
            val before = store.read()
            assertEquals(20, before.games.map(Game::id).distinct().size)
            val failed = runCatching { store.edit(GamingEvent.SaveGame(null, "local 1", host.id)) }
            assertTrue(failed.exceptionOrNull() is IllegalArgumentException)
            assertEquals(before, store.read())
            coroutineScope {
                before.games.forEach { game ->
                    launch(Dispatchers.Default) {
                        store.edit(GamingEvent.Favorite(game.id))
                        store.handedOff(game.id, host.id)
                    }
                }
            }
        }
        withStore { store ->
            val saved = store.read()
            assertEquals(saved.games.map(Game::id).toSet(), saved.favorites)
            assertEquals(10, saved.recent.distinct().size)
            store.edit(GamingEvent.ClearHistory)
        }
        withStore { assertTrue(it.read().recent.isEmpty()) }
    }

    private suspend fun withStore(block: suspend (LibraryStore) -> Unit) {
        val lifecycle = SupervisorJob()
        // Match the Launcher tests' Windows-compatible atomic file replacement.
        val preferences = PreferenceDataStoreFactory.create(
            storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) {
                File(temp.root, "library.preferences_pb").toOkioPath()
            },
            scope = CoroutineScope(Dispatchers.IO + lifecycle)
        )
        try {
            block(LibraryStore(preferences))
        } finally {
            lifecycle.cancelAndJoin()
        }
    }
}
