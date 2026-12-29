package dev.barantv.core

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.barantv.Event
import dev.barantv.Launcher
import dev.barantv.LauncherState
import dev.barantv.TvApp
import dev.barantv.isHdmiKey
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class LauncherModel(application: Application) : AndroidViewModel(application), Launcher {
    private val ownPackage = application.packageName
    private val inputs = TvInputs(application)
    private val refreshInputs = Channel<Unit>(Channel.CONFLATED)
    private val actions = Actions(AndroidActions(application, inputs), ownPackage)
    private val catalog = AppCatalog(application)
    private val icons = IconCache(application.packageManager)
    private val store = PreferenceStore(application)
    private val current = MutableStateFlow(LauncherState())
    private val refresh = Channel<Unit>(Channel.CONFLATED)
    private val mutation = Mutex()
    override val state = current.asStateFlow()

    init {
        viewModelScope.launch {
            networkUpdates(application).collect { link -> current.update { it.copy(network = link) } }
        }
        viewModelScope.launch {
            catalog.changes.collect { refresh.trySend(Unit) }
        }
        viewModelScope.launch {
            inputs.changes.collect { refreshInputs.trySend(Unit) }
        }
        viewModelScope.launch {
            for (request in refreshInputs) {
                val ports = platform { inputs.scan() }
                current.update {
                    it.copy(
                        inputs = ports.orEmpty(),
                        inputError = if (ports == null) INPUT_UNAVAILABLE else null
                    )
                }
            }
        }
        // MainActivity requests the initial scan on resume. Coalesce concurrent refreshes.
        viewModelScope.launch {
            for (request in refresh) refreshCatalog()
        }
    }

    override suspend fun icon(app: TvApp) = icons.load(app)

    override fun send(event: Event) {
        when (event) {
            Event.Refresh -> {
                refresh.trySend(Unit)
                refreshInputs.trySend(Unit)
            }
            Event.RefreshInputs -> refreshInputs.trySend(Unit)
            Event.Dismiss -> current.update { it.copy(message = null) }
            // Recovery and system settings never queue behind a preference read/write.
            is Event.Go, is Event.Info -> viewModelScope.launch { launchTarget(event) }
            else -> viewModelScope.launch {
                mutation.withLock {
                    try {
                        when (event) {
                            is Event.Open -> launchTarget(event)
                            else -> changePreferences(event)
                        }
                    } catch (_: IOException) {
                        feedback(
                            if (event == Event.Reset) "Reset failed. BaranTV preferences were not changed."
                            else "Could not save preferences. Check available storage and retry."
                        )
                    }
                }
            }
        }
    }

    private suspend fun refreshCatalog() {
        current.update { it.copy(loading = true) }
        val available = platform { actions.stockAvailable() } ?: false
        current.update { it.copy(stockAvailable = available) }
        val apps = platform { catalog.scan() }
        // Keep the old display and its focus until both sources have been read.
        mutation.withLock {
            try {
                val snapshot = store.read()
                val reconciled = snapshot.prefs.afterScan(apps)
                val prefs = if (snapshot.recovered || reconciled != snapshot.prefs) {
                    store.update { it.afterScan(apps) }
                } else snapshot.prefs
                current.update {
                    it.copy(
                        apps = apps ?: it.apps,
                        prefs = prefs,
                        loading = false,
                        error = if (apps == null) "Cannot refresh apps. Try again in Settings." else null
                    )
                }
                if (snapshot.recovered) feedback("Damaged launcher preferences were reset to defaults.")
            } catch (_: IOException) {
                current.update {
                    it.copy(loading = false, error = "Cannot read preferences. Retry in Settings.")
                }
            }
        }
    }

    private suspend fun changePreferences(event: Event) {
        val state = current.value
        if (event is Event.Favorite && !state.canToggleFavorite(event.id)) {
            return unavailable(event.id.isHdmiKey())
        }
        if (event is Event.Hide && state.apps.none { it.id == event.id }) {
            return unavailable(event.id.isHdmiKey())
        }
        val prefs = store.update { it.applyEvent(event) }
        current.update { old ->
            if (event == Event.Reset) {
                old.copy(
                    prefs = prefs,
                    resetRevision = old.resetRevision + 1,
                    message = "BaranTV preferences restored."
                )
            } else old.copy(prefs = prefs)
        }
        when (event) {
            Event.Reset -> if (current.value.error != null) refresh.trySend(Unit)
            is Event.Order -> if (prefs.favorites != event.ids) feedback("Favorites changed. Please reorder again.")
            else -> Unit
        }
    }

    private suspend fun launchTarget(event: Event) {
        val target = route(event, current.value, ownPackage)
            ?: return unavailable(event is Event.Open && event.id.isHdmiKey())
        val outcome = platform { actions.dispatch(target) } ?: Outcome.UNAVAILABLE
        if (outcome != Outcome.DISPATCHED) {
            feedback(target.failure(outcome))
            if (target is Target.App || target == Target.Stock) refresh.trySend(Unit)
            if (target is Target.Hdmi) refreshInputs.trySend(Unit)
        } else if (event is Event.Open && target is Target.App) {
            val prefs = store.update { it.opened(event) }
            current.update { it.copy(prefs = prefs) }
        }
    }

    private fun unavailable(hdmi: Boolean) {
        if (hdmi) {
            feedback(INPUT_UNAVAILABLE)
            refreshInputs.trySend(Unit)
        } else {
            feedback("Application no longer available. Refreshing list.")
            refresh.trySend(Unit)
        }
    }

    private fun feedback(text: String) = current.update { it.copy(message = text) }

    // Isolate PackageManager and vendor resource failures, including transient binder death.
    private suspend fun <T> platform(block: () -> T): T? = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: RuntimeException) {
            null
        }
    }
}
