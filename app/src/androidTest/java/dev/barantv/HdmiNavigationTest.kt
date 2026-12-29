package dev.barantv

import android.os.SystemClock
import android.view.KeyEvent
import android.view.KeyEvent.KEYCODE_DPAD_CENTER as OK
import android.view.KeyEvent.KEYCODE_DPAD_DOWN as DOWN
import android.view.KeyEvent.KEYCODE_DPAD_LEFT as LEFT
import android.view.KeyEvent.KEYCODE_DPAD_RIGHT as RIGHT
import android.view.KeyEvent.KEYCODE_DPAD_UP as UP
import androidx.activity.ComponentActivity
import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.barantv.ui.BaranTV
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Only the fake receives switch requests. No system TV inputs or external activities are used. */
@RunWith(AndroidJUnit4::class)
class HdmiNavigationTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private val app = TvApp("test.player/test.player.Entry", "Player")
    private val port = HdmiInput("test.provider/.InputService/HW1", "HDMI 1", InputStatus.CONNECTED)
    private val events = mutableListOf<Event>()
    private val fake = object : Launcher {
        override val state = MutableStateFlow(LauncherState())
        override suspend fun icon(app: TvApp) = null

        override fun send(event: Event) {
            events += event
            val current = state.value
            val favorites = current.prefs.favorites
            val order = when (event) {
                is Event.Favorite -> if (event.id in favorites) favorites - event.id else favorites + event.id
                is Event.Order -> event.ids
                else -> return
            }
            state.value = current.copy(prefs = current.prefs.copy(favorites = order))
        }
    }

    private fun render(inputs: List<HdmiInput> = listOf(port), pinned: List<String> = emptyList()) {
        fake.state.value = LauncherState(
            apps = listOf(app), inputs = inputs, loading = false, prefs = Prefs(favorites = pinned)
        )
        ui.setContent { BaranTV(fake.state.collectAsState().value, fake, UnusedGaming) }
        settle()
    }

    private fun settle() {
        ui.mainClock.advanceTimeBy(160)
        ui.waitForIdle()
    }

    private fun focus(tag: String) {
        ui.onAllNodes(isFocused()).assertCountEquals(1)
        ui.onNodeWithTag(tag).assertIsDisplayed().assertIsFocused()
    }

    private fun press(vararg keys: Int) {
        keys.forEach { code ->
            // A dialog owns its own window. Dispatch inside the active test host only.
            val panel = ui.onAllNodesWithText("Switch input").fetchSemanticsNodes().singleOrNull()
            ui.runOnIdle {
                val root = (panel?.root as? ViewRootForTest)?.testWindow() ?: ui.activity.window.decorView
                root.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
                root.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
            }
            settle()
        }
    }

    private fun inputs() {
        press(UP, RIGHT, RIGHT, RIGHT, RIGHT, RIGHT)
        focus("nav.Inputs")
        press(OK)
        ui.onNodeWithTag("nav.Inputs").assertIsSelected()
    }

    private fun manage() {
        val now = SystemClock.uptimeMillis()
        ui.runOnIdle {
            ui.activity.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, OK, 0))
            ui.activity.dispatchKeyEvent(KeyEvent(now, now + 600, KeyEvent.ACTION_UP, OK, 0))
        }
        settle()
        ui.onNodeWithText("Switch input").assertIsFocused()
        ui.onNodeWithText("Hide from launcher").assertDoesNotExist()
        ui.onNodeWithText("Application information").assertDoesNotExist()
    }

    private fun closePanelIfOpen() {
        val panel = ui.onAllNodesWithText("Switch input").fetchSemanticsNodes().singleOrNull() ?: return
        val root = panel.root as ViewRootForTest
        ui.runOnIdle {
            val owner = checkNotNull(root.view.findViewTreeOnBackPressedDispatcherOwner())
            owner.onBackPressedDispatcher.onBackPressed()
        }
        settle()
        ui.onNodeWithText("Switch input").assertDoesNotExist()
    }

    private fun expectActions(vararg expected: Event) {
        ui.runOnIdle { assertEquals(expected.toList(), events.filterNot { it == Event.RefreshInputs }) }
    }

    @Test fun emptyInputsKeepsRefreshReachableAndReconcilesDetectedPort() {
        render(inputs = emptyList())
        inputs()
        ui.onNodeWithText("No HDMI inputs detected").assertIsDisplayed()
        ui.onNodeWithText("Refresh inputs").assertIsFocused()
        val before = ui.runOnIdle { events.size }
        press(OK)
        ui.runOnIdle {
            assertEquals(listOf(Event.RefreshInputs), events.drop(before))
            fake.state.value = fake.state.value.copy(inputs = listOf(port))
        }
        settle()
        focus("input." + port.id)
        expectActions()
    }

    @Test fun changingSignalDoesNotSwitchInputsUntilOk() {
        render()
        inputs()
        for (status in listOf(InputStatus.STANDBY, InputStatus.DISCONNECTED, InputStatus.CONNECTED)) {
            ui.runOnIdle { fake.state.value = fake.state.value.copy(inputs = listOf(port.copy(status = status))) }
            settle()
            focus("input." + port.id)
            expectActions()
        }
        press(OK)
        expectActions(Event.Open(port.id))
    }

    @Test fun pinFromInputsOpenFromHomeAndUnpinLastFavorite() {
        render()
        inputs()
        focus("input." + port.id)
        manage()
        ui.onNodeWithText("Reorder").assertDoesNotExist()
        press(DOWN)
        ui.onNodeWithText("Add to favorites").assertIsFocused()
        press(OK)
        expectActions(Event.Favorite(port.id))
        closePanelIfOpen()
        ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
        settle()
        focus("favorite." + port.id)
        press(OK)
        expectActions(Event.Favorite(port.id), Event.Open(port.id))
        manage()
        press(DOWN)
        ui.onNodeWithText("Remove from favorites").assertIsFocused()
        press(OK)
        closePanelIfOpen()
        expectActions(Event.Favorite(port.id), Event.Open(port.id), Event.Favorite(port.id))
        ui.onNodeWithTag("favorite." + port.id).assertDoesNotExist()
        ui.onNodeWithText("Open Apps").assertIsFocused()
    }

    @Test fun missingFavoriteCanBeRemovedWithoutSwitchingOrLosingTheApp() {
        render(pinned = listOf(port.id, app.id))
        focus("favorite." + port.id)
        ui.runOnIdle { fake.state.value = fake.state.value.copy(inputs = emptyList()) }
        settle()
        focus("favorite." + port.id)
        press(OK)
        ui.onNodeWithText("Switch input").assertDoesNotExist()
        ui.onNodeWithText("Remove from favorites").assertIsFocused().performClick()
        settle()
        focus("favorite." + app.id)
        expectActions(Event.Favorite(port.id))
    }

    @Test fun preferencesProvideAnAlternativeToHoldingOk() {
        render()
        press(UP, RIGHT, RIGHT, RIGHT, RIGHT, OK, DOWN, RIGHT, DOWN, DOWN, DOWN)
        ui.onNodeWithText("Manage favorites").assertIsFocused()
        press(OK)
        ui.onNodeWithText("HDMI 1").assertIsFocused()
        press(OK)
        ui.onNodeWithText("Switch input").assertIsFocused()
        press(DOWN, OK)
        closePanelIfOpen()
        expectActions(Event.Favorite(port.id))
    }

    @Test fun reorderAcrossApplicationUsesOneMixedFavoritesLane() {
        render(pinned = listOf(app.id, port.id))
        focus("favorite." + app.id)
        press(RIGHT)
        focus("favorite." + port.id)
        manage()
        press(DOWN, DOWN)
        ui.onNodeWithText("Reorder").assertIsFocused()
        press(OK, LEFT)
        expectActions()
        press(OK)
        closePanelIfOpen()
        val reordered = Event.Order(listOf(port.id, app.id))
        expectActions(reordered)
        focus("favorite." + port.id)
        press(RIGHT)
        focus("favorite." + app.id)
        press(OK)
        expectActions(reordered, Event.Open(app.id))
    }
}
