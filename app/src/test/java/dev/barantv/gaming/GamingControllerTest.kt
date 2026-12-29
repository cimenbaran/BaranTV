package dev.barantv.gaming

import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GamingControllerTest {
    private val sample = Library(
        hosts = listOf(Host("a", "A", "first.invalid"), Host("b", "B", "second.invalid")),
        selectedId = "a",
        games = listOf(Game("1", "First", "a"), Game("2", "Second", "b"), Game("3", "Third"))
    )
    private val open = GamingEvent.Open(Target.Entry("1"))
    private class FakeStore(var data: Library) : GamingStorage {
        var broken = false
        override suspend fun read(): Library = if (broken) throw IOException() else data
        override suspend fun edit(change: GamingEvent.Edit) = data.applyEdit(change).also { data = it }
        override suspend fun handedOff(gameId: String, hostId: String) =
            data.recordHandoff(gameId, hostId).also { data = it }
    }

    private class FakeClient : GamingPlatform {
        var client = ClientSnapshot(Client.AVAILABLE, "test", network = 1L)
        var check = Reach.ONLINE
        var time = 0L
        var ignoreCancel = false
        var starts = 0
        var probes = 0
        var allowed = true
        var denied = false
        var changed = false
        override suspend fun inspect() = client
        override suspend fun probe(host: Host, expectedNetwork: Long): Reach {
            probes++
            if (ignoreCancel) withContext(NonCancellable) { delay(time) } else delay(time)
            if (changed) client = client.copy(network = 2L)
            return check
        }
        override fun openClient(): Boolean {
            if (denied) throw SecurityException()
            starts++
            return allowed
        }
    }

    private val store = FakeStore(sample)
    private val client = FakeClient()
    private lateinit var controller: GamingController
    private val view get() = controller.state.value
    private fun TestScope.boot() {
        controller = GamingController(backgroundScope, store, client)
        fire(GamingEvent.Refresh)
    }

    private fun TestScope.fire(event: GamingEvent) {
        controller.send(event)
        runCurrent()
    }

    @Test fun doubleOkDispatchesOnceAndResumeDoesNotReplayOrInventAStream() = runTest {
        client.time = 150
        boot()
        assertEquals(0, client.probes)
        fire(open)
        val first = view.launch.id
        assertEquals(Stage.CHECKING, view.launch.stage)
        fire(open)
        fire(GamingEvent.Retry)
        advanceTimeBy(200)
        fire(open)
        assertEquals(1, client.starts)
        assertEquals(1, client.probes)
        assertEquals(Stage.HANDED_OFF, view.launch.stage)
        assertEquals(Session.UNKNOWN, view.session)
        assertEquals(Pairing.UNKNOWN, view.pairing)
        assertEquals(listOf("1"), store.data.recent)
        fire(GamingEvent.Leave)
        fire(GamingEvent.Refresh)
        assertEquals(Stage.IDLE, view.launch.stage)
        assertEquals(Reach.UNKNOWN, view.reach)
        assertEquals(1, client.starts)
        fire(open)
        assertTrue(view.launch.id > first)
        fire(GamingEvent.Cancel)
    }

    @Test fun leaveCancelOrChangingHostSuppressLateCallbacksAndHistory() = runTest {
        client.time = 300
        client.ignoreCancel = true
        boot()
        for (event in listOf(GamingEvent.Cancel, GamingEvent.Leave, GamingEvent.SelectHost("b"))) {
            fire(open)
            assertEquals(Stage.CHECKING, view.launch.stage)
            fire(event)
            advanceTimeBy(500)
            runCurrent()
            assertEquals(Stage.IDLE, view.launch.stage)
            assertEquals(Reach.UNKNOWN, view.reach)
            assertEquals(0, client.starts)
            assertTrue(view.library.recent.isEmpty())
            fire(GamingEvent.Refresh)
        }
        assertEquals("b", view.library.selectedId)
    }

    @Test fun timeoutThenRetryChecksAgainAndDoesNotOverlap() = runTest {
        boot()
        client.time = 5000
        fire(open)
        val first = view.launch.id
        advanceTimeBy(3700)
        runCurrent()
        assertEquals(Stage.FAILED, view.launch.stage)
        assertEquals(Reach.UNKNOWN, view.reach)
        assertEquals(0, client.starts)
        client.time = 5
        fire(GamingEvent.Retry)
        fire(GamingEvent.Retry)
        advanceTimeBy(100)
        assertTrue(view.launch.id > first)
        assertEquals(Stage.HANDED_OFF, view.launch.stage)
        assertEquals(1, client.starts)
        assertEquals(2, client.probes)
    }

    @Test fun offlineMissingAndDeniedPathsHaveNoHistoryAndCanRecover() = runTest {
        client.client = ClientSnapshot(Client.MISSING)
        boot()
        fire(open)
        assertEquals(Stage.FAILED, view.launch.stage)
        assertEquals(0, client.probes)
        client.client = ClientSnapshot(Client.AVAILABLE, "test", 2L)
        client.check = Reach.OFFLINE
        fire(GamingEvent.Retry)
        assertEquals(Reach.OFFLINE, view.reach)
        assertEquals(Stage.FAILED, view.launch.stage)
        client.check = Reach.ONLINE
        client.denied = true
        fire(GamingEvent.Retry)
        assertEquals(Stage.FAILED, view.launch.stage)
        client.denied = false
        client.allowed = false
        fire(GamingEvent.Retry)
        assertEquals(Stage.FAILED, view.launch.stage)
        assertTrue(view.library.recent.isEmpty())
        client.allowed = true
        fire(GamingEvent.Retry)
        assertEquals(Stage.HANDED_OFF, view.launch.stage)
    }

    @Test fun staleMappingsAndUnpairedStateCannotStartRequests() = runTest {
        boot()
        for (id in listOf("2", "3", "gone")) {
            fire(GamingEvent.Open(Target.Entry(id)))
            assertEquals(Stage.FAILED, view.launch.stage)
            fire(GamingEvent.Cancel)
        }
        assertNotNull(view.copy(pairing = Pairing.UNPAIRED).preflight(open.target))
        assertNull(view.copy(pairing = Pairing.UNPAIRED).preflight(Target.ClientOnly))
        assertEquals(0, client.starts)
        assertEquals(0, client.probes)
    }

    @Test fun clientOnlyWorksWithoutSelectedPcOrProbeAndNeverRecordsAGame() = runTest {
        store.data = Library()
        client.client = client.client.copy(network = null)
        boot()
        fire(GamingEvent.Open(Target.Desktop))
        assertEquals(Stage.FAILED, view.launch.stage)
        fire(GamingEvent.Cancel)
        fire(GamingEvent.Open(Target.ClientOnly))
        assertEquals(Stage.HANDED_OFF, view.launch.stage)
        assertEquals(0, client.probes)
        assertEquals(1, client.starts)
        assertTrue(view.library.recent.isEmpty())
        advanceTimeBy(4000)
        assertEquals(Stage.IDLE, view.launch.stage)
    }

    @Test fun manualEndpointCheckExpiresAndNeverDispatches() = runTest {
        boot()
        fire(GamingEvent.CheckHost)
        assertEquals(Reach.ONLINE, view.reach)
        assertEquals(Pairing.UNKNOWN, view.pairing)
        advanceTimeBy(31000)
        assertEquals(Reach.UNKNOWN, view.reach)
        client.check = Reach.UNKNOWN
        fire(GamingEvent.CheckHost)
        assertEquals(Reach.UNKNOWN, view.reach)
        assertEquals(0, client.starts)
    }

    @Test fun explicitClientActionCancelsAnOlderManualCheckWithoutItsResultLeaking() = runTest {
        boot()
        client.time = 400
        client.ignoreCancel = true
        fire(GamingEvent.CheckHost)
        assertEquals(Reach.CHECKING, view.reach)
        fire(GamingEvent.Open(Target.ClientOnly))
        advanceTimeBy(500)
        assertEquals(1, client.starts)
        assertEquals(Reach.UNKNOWN, view.reach)
        assertEquals(Stage.HANDED_OFF, view.launch.stage)
        assertTrue(view.library.recent.isEmpty())
    }

    @Test fun noLanOrDisconnectedClientDoesNotCarryOverPriorObservation() = runTest {
        boot()
        fire(GamingEvent.Record(Observation(Trial.BASELINE, Finding.APPLIED)))
        fire(GamingEvent.Leave)
        fire(open)
        assertEquals(0, client.probes)
        client.client = client.client.copy(network = null)
        fire(GamingEvent.Refresh)
        assertEquals(Evidence(), view.evidence)
        fire(GamingEvent.Record(Observation(Trial.BASELINE, Finding.APPLIED)))
        assertNull(view.evidence.applied)
        fire(open)
        assertEquals(Stage.FAILED, view.launch.stage)
        assertEquals(Reach.UNKNOWN, view.reach)
        assertEquals(0, client.starts)
    }

    @Test fun networkChangeDuringPreflightBlocksHandoff() = runTest {
        boot()
        client.changed = true
        fire(GamingEvent.Open(Target.Steam))
        assertEquals(Stage.FAILED, view.launch.stage)
        assertEquals(Reach.UNKNOWN, view.reach)
        assertEquals(0, client.starts)
    }

    @Test fun contextChangedWhileOpenRejectsAnOldManualConfirmation() = runTest {
        boot()
        fire(GamingEvent.Record(Observation(Trial.BASELINE, Finding.APPLIED)))
        assertEquals(Trial.BASELINE, view.evidence.applied)
        client.client = client.client.copy(network = 9L)
        fire(GamingEvent.Record(Observation(Trial.BASELINE, Finding.STABLE)))
        assertEquals(Evidence(), view.evidence)
        assertTrue(view.message.orEmpty().contains("network changed"))
        assertEquals(0, client.probes)
    }

    @Test fun maximumRequiresProgressionAndEvidenceIsEphemeral() = runTest {
        boot()
        val maximum = GamingEvent.Request(Profile.MAXIMUM)
        fire(maximum)
        assertEquals(Profile.PERFORMANCE, view.library.requested)
        for (trial in Trial.entries.take(4)) {
            fire(GamingEvent.Record(Observation(trial, Finding.APPLIED)))
            fire(GamingEvent.Record(Observation(trial, Finding.STABLE)))
        }
        fire(maximum)
        assertEquals(Profile.MAXIMUM, view.library.requested)
        assertTrue(view.evidence.canRequest(Profile.MAXIMUM))
        fire(GamingEvent.Leave)
        client.client = client.client.copy(updateTime = 44L)
        fire(GamingEvent.Refresh)
        assertEquals(Evidence(), view.evidence)
        assertEquals(Profile.MAXIMUM, view.library.requested)
        val applied = GamingEvent.Record(Observation(Trial.BASELINE, Finding.APPLIED))
        fire(applied)
        assertEquals(Trial.BASELINE, view.evidence.applied)
        fire(GamingEvent.SelectHost("b"))
        assertEquals(Evidence(), view.evidence)
        fire(applied)
        advanceTimeBy(3_601_000L)
        assertEquals(Evidence(), view.evidence)
    }

    @Test fun failedReadRetriesOnResume() = runTest {
        store.broken = true
        boot()
        assertFalse(view.loading)
        assertNotNull(view.message)
        store.broken = false
        fire(GamingEvent.Leave)
        fire(GamingEvent.Refresh)
        assertEquals(sample, view.library)
    }

    @Test fun onlyOfficialAccessibleTvEntryAndDirectUnicastPeerAreEligible() {
        assertTrue(acceptsClient(CLIENT_PACKAGE, CLIENT_ENTRY, true))
        assertFalse(acceptsClient(CLIENT_PACKAGE, CLIENT_ENTRY, false))
        assertFalse(acceptsClient(CLIENT_PACKAGE, "com.limelight.ShortcutTrampoline", true))
        assertFalse(acceptsClient("another.app", CLIENT_ENTRY, true))
        fun peer(last: Int, subnet: Int = 2) = listOf(10, 1, subnet, last).joinToString(".")
        val local = byteArrayOf(10, 1, 2, 10)
        assertArrayEquals(byteArrayOf(10, 1, 2, 11), lanPeer(local, 24, peer(11)))
        assertNull(lanPeer(local, 24, peer(10)))
        assertNull(lanPeer(local, 24, peer(11, 3)))
        assertNull(lanPeer(local, 25, peer(127)))
        assertNull(lanPeer(local, 25, peer(128)))
        assertNull(lanPeer(local, 0, peer(11)))
        assertNull(lanPeer(local, 31, peer(11)))
        assertNull(lanPeer(ByteArray(16), 24, peer(11)))
        assertNull(lanPeer(local, 24, "pc.invalid"))
    }
}
