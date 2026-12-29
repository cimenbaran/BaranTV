package dev.barantv.core

import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.PreferencesSerializer
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import dev.barantv.Accent
import dev.barantv.Event
import dev.barantv.Prefs
import dev.barantv.Toggle
import java.io.File
import java.io.IOException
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
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PreferenceStoreTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun versionZeroMigratesWithoutLosingOrderedIdsOrInventingValues() {
        val prefs = mutablePreferencesOf(
            stringPreferencesKey("favorites") to "a/A\nb/B\na/A",
            stringPreferencesKey("accent") to "retired"
        )
        val decoded = PreferenceCodec.decode(prefs)
        assertEquals(Prefs(favorites = listOf("a/A", "b/B")), decoded)
        PreferenceCodec.encode(prefs, decoded)
        assertEquals(1, prefs[intPreferencesKey("schema")])
        assertEquals(decoded, PreferenceCodec.decode(prefs))
    }

    @Test fun newerSchemaIsProtectedFromDowngrade() {
        val data = mutablePreferencesOf(intPreferencesKey("schema") to 9)
        assertThrows(IOException::class.java) { PreferenceCodec.decode(data) }
        assertEquals(9, data[intPreferencesKey("schema")])
    }

    @Test fun damagedFileRestoresDefaultsAndSignalsRecoveryOnce() = runBlocking {
        // Truncated length-delimited preference entry.
        File(temp.root, "test.preferences_pb").writeBytes(byteArrayOf(0x0a, 0x20, 0x77))
        withStore { store ->
            assertEquals(PreferenceStore.Snapshot(Prefs(), recovered = true), store.read())
            store.update { it }
        }
        withStore { store ->
            assertEquals(PreferenceStore.Snapshot(Prefs(), recovered = false), store.read())
        }
    }

    @Test fun reopenAfterConcurrentEditsAndReset() = runBlocking {
        val initial = Prefs(
            favorites = listOf("b/B", "a/A"),
            hidden = setOf("h/H"),
            recent = listOf("a/A", "b/B"),
            searches = listOf("My TV", "こんにちは"),
            accent = Accent.ORANGE,
            enabled = setOf(Toggle.CLOCK_24, Toggle.REDUCE_MOTION, Toggle.HIGH_VISIBILITY)
        )
        withStore { store ->
            assertEquals(Prefs(), store.read().prefs)
            store.update { initial }
        }
        withStore { store ->
            assertEquals(initial, store.read().prefs)
            coroutineScope {
                repeat(12) { index ->
                    launch(Dispatchers.Default) {
                        store.update { it.applyEvent(Event.Favorite("app/$index")) }
                    }
                }
            }
        }
        withStore { store ->
            assertEquals(14, store.read().prefs.favorites.distinct().size)
            store.update { it.applyEvent(Event.Reset) }
        }
        withStore { assertEquals(Prefs(), it.read().prefs) }
    }

    private suspend fun withStore(block: suspend (PreferenceStore) -> Unit) {
        val parent = SupervisorJob()
        // File.renameTo cannot atomically replace an existing file on Windows.
        // Keep DataStore and its protobuf format, with Okio's NIO atomic move for JVM tests.
        val store = PreferenceDataStoreFactory.create(
            storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) {
                File(temp.root, "test.preferences_pb").toOkioPath()
            },
            corruptionHandler = recoverCorruption(),
            scope = CoroutineScope(Dispatchers.IO + parent)
        )
        try {
            block(PreferenceStore(store))
        } finally {
            parent.cancelAndJoin()
        }
    }
}
