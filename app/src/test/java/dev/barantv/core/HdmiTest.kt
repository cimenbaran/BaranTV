package dev.barantv.core

import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import androidx.datastore.preferences.core.mutablePreferencesOf
import dev.barantv.Event
import dev.barantv.HdmiInput
import dev.barantv.InputStatus
import dev.barantv.LauncherState
import dev.barantv.Prefs
import dev.barantv.Sort
import dev.barantv.TvApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HdmiTest {
    private val app = TvApp("app/Activity", "App")
    private val port = HdmiInput("service/Input/HW0", "Input", InputStatus.CONNECTED)
    private val state = LauncherState(apps = listOf(app), inputs = listOf(port))

    @Test fun onlyVisiblePhysicalHdmiPortsAppear() {
        val hdmi = TvInputInfo.TYPE_HDMI
        assertTrue(isPort(hdmi, true, null, false))
        assertFalse(isPort(hdmi, true, "parent/HW15", false))
        assertFalse(isPort(hdmi, true, null, true))
        assertFalse(isPort(hdmi, false, null, false))
        assertFalse(isPort(TvInputInfo.TYPE_TUNER, true, null, false))
    }

    @Test fun portNumbersRequireVerifiedServiceAndModelAndPreserveCustomLabels() {
        val service = "com.tcl.tvinput/.TvPassThroughService"
        for (number in 1..3) {
            val id = "$service/HW${number + 14}"
            assertEquals("HDMI $number · Console", inputLabel(id, " Console ", "HDMI", true))
            assertEquals("HDMI $number", inputLabel(id, " ", "TV input service", true))
            assertEquals("Console", inputLabel(id, " Console ", "HDMI", false))
            assertEquals("Living room", inputLabel(id, " ", "Living room", false))
            assertEquals("HDMI $number", inputLabel(id, null, "HDMI", true))
            assertEquals("HDMI $number", inputLabel(id, "", null, true))
            assertEquals("HDMI", inputLabel(id, null, null, false))
        }
        assertEquals("HDMI", inputLabel("other/HW15", null, null, true))
        assertEquals("HDMI", inputLabel("$service/HW18", null, null, true))
    }

    @Test fun statusIsIndependentOfWhetherThePortStillExists() {
        assertEquals(InputStatus.CONNECTED, inputStatus(TvInputManager.INPUT_STATE_CONNECTED))
        assertEquals(InputStatus.STANDBY, inputStatus(TvInputManager.INPUT_STATE_CONNECTED_STANDBY))
        assertEquals(InputStatus.DISCONNECTED, inputStatus(TvInputManager.INPUT_STATE_DISCONNECTED))
        assertEquals(InputStatus.UNKNOWN, inputStatus(null))
        assertEquals(InputStatus.UNKNOWN, inputStatus(-99))
        val open = Event.Open(port.id)
        for (status in InputStatus.entries - InputStatus.UNAVAILABLE) {
            val model = state.copy(inputs = listOf(port.copy(status = status)))
            assertEquals(Target.Hdmi(port.inputId), route(open, model, "own"))
        }
        val stale = state.copy(inputs = listOf(port.copy(status = InputStatus.UNAVAILABLE)))
        assertNull(route(open, stale, "own"))
        assertNull(route(open, state.copy(inputs = emptyList()), "own"))
        assertNull(route(Event.Info(port.id), state, "own"))
        assertNull(route(Event.RefreshInputs, state, "own"))
    }

    @Test fun persistedMixedOrderSurvivesAppScansAndAllowsUnpinWithoutHardware() {
        assertTrue(state.canToggleFavorite(port.id))
        val mixed = Prefs().applyEvent(Event.Favorite(app.id))
            .applyEvent(Event.Favorite(port.id))
            .applyEvent(Event.Order(listOf(port.id, app.id)))
        val stored = mutablePreferencesOf()
        PreferenceCodec.encode(stored, mixed)
        val restored = PreferenceCodec.decode(stored).afterScan(state.apps)
        assertEquals(listOf(port.id, app.id), restored.favorites)
        val absent = state.copy(prefs = restored, inputs = emptyList())
        assertEquals(listOf(app), visibleApps(absent, Sort.FAVORITES))
        assertTrue(absent.canToggleFavorite(port.id))
        val unpinned = restored.applyEvent(Event.Favorite(port.id))
        assertEquals(listOf(app.id), unpinned.favorites)
        assertFalse(absent.copy(prefs = unpinned).canToggleFavorite(port.id))
        assertEquals(Prefs(), restored.applyEvent(Event.Reset))
    }

    @Test fun appOnlyHistoryAndHidingNeverIncludeAnInput() {
        val prefs = Prefs(favorites = listOf(port.id, app.id), recent = listOf(app.id))
        assertEquals(prefs, prefs.opened(Event.Open(port.id, "HDMI")))
        assertEquals(prefs, prefs.applyEvent(Event.Hide(port.id, true)))
        assertEquals(prefs, prefs.copy(hidden = setOf(port.id), recent = prefs.favorites).reconciled())
        assertEquals(listOf(port.id), prefs.applyEvent(Event.Hide(app.id, true)).favorites)
    }

    @Test fun passthroughRejectsBrowserOtherTvComponentsAndThirdPartyHandlers() {
        val target = Target.Hdmi(port.inputId)
        val trusted = Candidate(TV_PLAYER_ID, system = true, accessible = true)
        assertTrue(target.accepts(trusted, "own"))
        assertFalse(target.accepts(trusted.copy(system = false), "own"))
        assertFalse(target.accepts(trusted.copy(accessible = false), "own"))
        assertFalse(target.accepts(trusted.copy(component = "browser/Main"), "own"))
        assertFalse(target.accepts(trusted.copy(component = "$TV_PLAYER_PACKAGE/Other"), "own"))
        val denied = object : ActionDriver {
            override fun resolve(target: Target) = trusted
            override fun start(target: Target, component: String): Boolean = throw SecurityException()
        }
        val result = Actions(denied, "own").dispatch(target)
        assertEquals(Outcome.DENIED, result)
        assertTrue(target.failure(result).contains("INPUT"))
        assertTrue(target.failure(Outcome.UNAVAILABLE).contains("INPUT"))
    }
}
