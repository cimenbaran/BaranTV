package dev.barantv.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.barantv.Accent
import dev.barantv.Prefs
import dev.barantv.Toggle
import java.io.IOException
import kotlinx.coroutines.flow.first

private val recovered = booleanPreferencesKey("recovered")
internal fun recoverCorruption() = ReplaceFileCorruptionHandler<Preferences> {
    mutablePreferencesOf(recovered to true)
}

private val Context.launcherPreferences by preferencesDataStore(
    name = "launcher",
    corruptionHandler = recoverCorruption()
)

internal class PreferenceStore(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.launcherPreferences)

    internal data class Snapshot(val prefs: Prefs, val recovered: Boolean)

    suspend fun read(): Snapshot {
        val value = store.data.first()
        return Snapshot(PreferenceCodec.decode(value), value[recovered] == true)
    }

    suspend fun update(transform: (Prefs) -> Prefs): Prefs {
        // DataStore serializes the complete read/modify/write, including history and order.
        val result = store.edit { values ->
            val next = transform(PreferenceCodec.decode(values))
            PreferenceCodec.encode(values, next)
        }
        return PreferenceCodec.decode(result)
    }
}

internal object PreferenceCodec {
    private const val CURRENT = 1
    private val version = intPreferencesKey("schema")
    private val favorites = stringPreferencesKey("favorites")
    private val recent = stringPreferencesKey("recent")
    private val searches = stringPreferencesKey("searches")
    private val hidden = stringSetPreferencesKey("hidden")
    private val accent = stringPreferencesKey("accent")
    private val toggles = Toggle.entries.associateWith { booleanPreferencesKey("toggle_${it.name}") }

    fun decode(values: Preferences): Prefs {
        // An unversioned store migrates by filling missing fields from current defaults.
        // Refuse to overwrite a newer format after a downgrade.
        if ((values[version] ?: 0) > CURRENT) throw IOException("Newer launcher data")
        val defaults = Prefs()
        return Prefs(
            favorites = values[favorites].orEmpty().lines(),
            recent = values[recent].orEmpty().lines(),
            searches = values[searches].orEmpty().lines(),
            hidden = values[hidden].orEmpty().toSet(),
            accent = Accent.entries.firstOrNull { it.name == values[accent] } ?: defaults.accent,
            enabled = toggles.mapNotNull { (toggle, key) ->
                toggle.takeIf { values[key] ?: (toggle in defaults) }
            }.toSet()
        ).reconciled()
    }

    fun encode(values: MutablePreferences, prefs: Prefs) {
        val clean = prefs.reconciled()
        values.clear()
        values[version] = CURRENT
        // Component names cannot contain line breaks and cleanQuery normalizes whitespace.
        values[favorites] = clean.favorites.joinToString("\n")
        values[recent] = clean.recent.joinToString("\n")
        values[searches] = clean.searches.joinToString("\n")
        values[hidden] = clean.hidden
        values[accent] = clean.accent.name
        for ((toggle, key) in toggles) values[key] = toggle in clean
    }
}
