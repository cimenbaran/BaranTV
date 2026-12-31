package dev.barantv.gaming

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

class GamingModel(app: Application) : AndroidViewModel(app), Gaming {
    private val controller = GamingController(viewModelScope, LibraryStore(app), AndroidGaming(app))
    override val state = controller.state
    override fun send(event: GamingEvent) = controller.send(event)
}

private const val PREFLIGHT_MS = 3500L
private const val REACH_TTL_MS = 30_000L
private const val EVIDENCE_TTL_MS = 60 * 60_000L
private const val HANDOFF_NOTICE = "Moonlight request sent. Choose the PC and item in Moonlight."

/** All events and state transitions run on Main. Storage and platform I/O suspend off Main. */
internal class GamingController(
    private val scope: CoroutineScope,
    private val store: GamingStorage,
    private val platform: GamingPlatform
) : Gaming {
    private val mutable = MutableStateFlow(GamingState())
    override val state = mutable.asStateFlow()
    private var view: GamingState
        get() = mutable.value
        set(value) { mutable.value = value }

    private val writes = Mutex()
    private var visible = false
    private var snapshot: ClientSnapshot? = null
    private var inspection: Job? = null
    private var validation: Job? = null
    private var work: Job? = null
    private var stale: Job? = null
    private var expiry: Job? = null
    private var serial = 0L
    private var edits = 0
    private var loaded = false

    override fun send(event: GamingEvent) {
        when (event) {
            GamingEvent.Refresh -> refresh()
            GamingEvent.Leave -> {
                visible = false
                inspection?.cancel()
                validation?.cancel()
                cancelWork()
                setReach(Reach.UNKNOWN)
            }
            GamingEvent.Cancel -> cancelWork()
            GamingEvent.Dismiss -> view = view.copy(message = null)
            is GamingEvent.Request -> {
                if (event.profile == Profile.MAXIMUM && view.evidence.canRequest(event.profile)) {
                    whenContextMatches { edit(event) }
                } else edit(event)
            }
            is GamingEvent.Edit -> edit(event)
            is GamingEvent.Record -> if (event.result.finding == Finding.CLEAR) {
                validation?.cancel()
                clearEvidence()
            } else whenContextMatches { record(event.result) }
            is GamingEvent.Open -> if (view.launch.stage == Stage.IDLE) start(event.target)
            GamingEvent.Retry -> if (view.launch.stage == Stage.FAILED) start(view.launch.target)
            GamingEvent.CheckHost -> if (view.launch.stage == Stage.IDLE) start(null)
        }
    }

    private fun refresh() {
        visible = true
        val returned = view.launch.stage == Stage.HANDED_OFF
        if (returned) view = view.copy(launch = Launch(), message = HANDOFF_NOTICE)
        if (!loaded && edits == 0) {
            view = view.copy(loading = true)
            persist { store.read() }
        }
        if (work?.isActive == true) return
        inspection?.cancel()
        inspection = scope.launch {
            val result = bounded { platform.inspect() }
            currentCoroutineContext().ensureActive()
            observe(result ?: ClientSnapshot())
        }
    }

    private fun observe(value: ClientSnapshot) {
        if (snapshot != value) {
            setReach(Reach.UNKNOWN)
            clearEvidence()
        }
        snapshot = value
        view = view.copy(client = value.client, version = value.version)
    }

    private fun edit(change: GamingEvent.Edit) {
        if (view.loading) return
        if (change is GamingEvent.Request && !view.evidence.canRequest(change.profile)) {
            notice("Validate each step through 4K60 at 60 Mbps before requesting Maximum.")
            return
        }
        view.library.validate(change)?.let { notice(it); return }
        if (view.launch.stage != Stage.HANDED_OFF) cancelWork()
        persist { store.edit(change) }
    }

    private fun persist(action: suspend () -> Library) {
        edits++
        scope.launch {
            try {
                writes.withLock {
                    val library = action()
                    loaded = true
                    if (library.host != view.library.host) {
                        clearEvidence()
                        setReach(Reach.UNKNOWN)
                    }
                    view = view.copy(library = library)
                }
            } catch (_: IOException) {
                notice("Could not access the local Gaming library. Check storage and reopen Gaming.")
            } catch (_: IllegalArgumentException) {
                notice("This entry changed. Check the library and try again.")
            } finally {
                edits--
                view = view.copy(loading = false)
            }
        }
    }

    private fun notice(text: String) { view = view.copy(message = text) }

    private fun setReach(value: Reach) {
        stale?.cancel()
        view = view.copy(reach = value)
        if (value == Reach.ONLINE || value == Reach.OFFLINE) {
            stale = scope.launch {
                delay(REACH_TTL_MS)
                view = view.copy(reach = Reach.UNKNOWN)
            }
        }
    }

    private fun cancelWork() {
        serial++
        work?.cancel()
        work = null
        if (view.reach == Reach.CHECKING) setReach(Reach.UNKNOWN)
        if (view.launch.stage != Stage.HANDED_OFF) view = view.copy(launch = Launch())
    }

    private fun clearEvidence() {
        expiry?.cancel()
        view = view.copy(evidence = Evidence())
    }

    private fun whenContextMatches(commit: () -> Unit) {
        val host = view.library.host
        val before = snapshot
        val previous = view.evidence
        if (!visible || host == null || before?.client != Client.AVAILABLE ||
            before.network == null || before.version == null || edits > 0
        ) {
            notice("Select a PC and verify Moonlight on the same local network first.")
            return
        }
        validation?.cancel()
        validation = scope.launch {
            val current = bounded { platform.inspect() } ?: ClientSnapshot()
            currentCoroutineContext().ensureActive()
            if (host != view.library.host || previous != view.evidence || edits > 0) return@launch
            if (before != current || before != snapshot) {
                observe(current)
                notice("The client or network changed. Start validation again.")
            } else commit()
        }
    }

    private fun record(result: Observation) {
        val updated = view.evidence.record(result)
        if (updated == view.evidence) return
        view = view.copy(evidence = updated)
        expiry?.cancel()
        expiry = scope.launch {
            delay(EVIDENCE_TTL_MS)
            view = view.copy(evidence = Evidence())
        }
    }

    private suspend fun <T> bounded(action: suspend () -> T): T? = try {
        withTimeoutOrNull(PREFLIGHT_MS) { action() }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    }

    // Null denotes a manual host check. It can never dispatch the external activity.
    private fun start(target: Target?) {
        if (!visible || view.loading) return
        if (work?.isActive == true) {
            if (target == null || view.launch.stage != Stage.IDLE) return
            cancelWork() // An explicit launch supersedes a manual port check.
        }
        if (edits > 0) {
            notice("Please wait for the library to save and try again.")
            return
        }
        val host = view.library.host
        val check = target != Target.ClientOnly
        val id = ++serial
        inspection?.cancel()
        view = view.copy(message = null, launch = if (target == null) Launch() else Launch(id, target, Stage.CHECKING))

        fun fail(reason: String) {
            if (view.reach == Reach.CHECKING) setReach(Reach.UNKNOWN)
            if (target == null) notice(reason)
            else view = view.copy(launch = Launch(id, target, Stage.FAILED, reason))
        }
        if (target != null) view.preflight(target)?.let { fail(it); return }
        if (check && host == null) return fail("Add a trusted PC first.")

        work = scope.launch {
            val failure = bounded {
                val client = platform.inspect()
                currentCoroutineContext().ensureActive()
                observe(client)
                if (target != null && client.client != Client.AVAILABLE) {
                    return@bounded "Moonlight unavailable. Install the official Moonlight client from Google Play."
                }
                if (check && host != null) {
                    val network = client.network
                        ?: return@bounded "Connect to your trusted Wi-Fi or Ethernet and try again."
                    setReach(Reach.CHECKING)
                    val result = platform.probe(host, network)
                    currentCoroutineContext().ensureActive()
                    setReach(result)
                    when (result) {
                        Reach.ONLINE -> Unit
                        Reach.OFFLINE -> return@bounded "PC endpoint offline. Check Sunshine and the default port, or open Moonlight from PC connection."
                        else -> return@bounded "Cannot check this local address. Use Moonlight from PC connection."
                    }
                    if (target != null && platform.inspect() != client) {
                        observe(ClientSnapshot())
                        return@bounded "Client or network changed. Check PC connection and try again."
                    }
                }
                ""
            }
            currentCoroutineContext().ensureActive()
            if (!visible || serial != id || view.library.host != host) return@launch
            when {
                failure == null -> fail("Check timed out or access was denied. Check the PC and Moonlight.")
                failure.isNotEmpty() -> fail(failure)
                target == null -> notice("PC port reachable. Check pairing in Moonlight.")
                else -> {
                    view.preflight(target)?.let { fail(it); return@launch }
                    view = view.copy(launch = Launch(id, target, Stage.DISPATCHING))
                    // No suspension between the last eligibility check and actual dispatch.
                    val opened = try { platform.openClient() } catch (_: SecurityException) { false }
                    if (!opened) {
                        observe(ClientSnapshot())
                        fail("Could not open Moonlight. Check the client and retry.")
                        return@launch
                    }
                    view = view.copy(launch = Launch(id, target, Stage.HANDED_OFF), message = HANDOFF_NOTICE)
                    if (target is Target.Entry && host != null) {
                        persist { store.handedOff(target.id, host.id) }
                    }
                    // Some firmware accepts an intent without moving this activity to the background.
                    delay(PREFLIGHT_MS)
                    if (visible && serial == id) view = view.copy(launch = Launch())
                }
            }
        }
    }
}
