package dev.barantv

import android.view.KeyEvent
import android.view.KeyEvent.KEYCODE_DPAD_CENTER as OK
import android.view.KeyEvent.KEYCODE_DPAD_DOWN as DOWN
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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.barantv.gaming.*
import dev.barantv.gaming.Target
import dev.barantv.ui.BaranTV
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Activity-local keys, an in-memory library and explicit simulated client transitions.
 * No discovery, sockets, persistence, package launches or device-level input. */
@RunWith(AndroidJUnit4::class)
class GamingNavigationTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private val pc = Host("alpha", "First PC", "one.invalid")
    private val other = Host("beta", "Second PC", "two.invalid")
    private val games = List(9) { Game("g$it", "Sample $it", pc.id) }
    private val populated = Library(hosts = listOf(pc, other), selectedId = pc.id, games = games)
    private val launcher = object : Launcher {
        override val state = MutableStateFlow(LauncherState(loading = false))
        override suspend fun icon(app: TvApp) = null
        override fun send(event: Event) = error("Unexpected Launcher action $event")
    }
    private val events = mutableListOf<GamingEvent>()
    private val gaming = object : Gaming {
        override val state = MutableStateFlow(GamingState())
        override fun send(event: GamingEvent) {
            events += event
            val current = state.value
            val launch = current.launch
            state.value = when (event) {
                is GamingEvent.Edit -> current.copy(library = current.library.applyEdit(event))
                is GamingEvent.Record -> current.copy(evidence = current.evidence.record(event.result))
                is GamingEvent.Open -> current.copy(launch = Launch(launch.id + 1, event.target, Stage.CHECKING))
                GamingEvent.Retry -> current.copy(launch = Launch(launch.id + 1, launch.target, Stage.CHECKING))
                GamingEvent.Cancel -> current.copy(launch = Launch())
                else -> current
            }
        }
    }

    private fun settle() {
        ui.mainClock.advanceTimeBy(160)
        ui.waitForIdle()
    }

    private fun press(vararg keys: Int) {
        keys.forEach { code ->
            ui.runOnIdle {
                ui.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
                ui.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
            }
            settle()
        }
    }

    private fun dialogPress(root: ViewRootForTest, vararg keys: Int) {
        keys.forEach { code ->
            ui.runOnIdle {
                val decor = root.testWindow()
                check(decor !== ui.activity.window.decorView)
                decor.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
                decor.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
            }
            settle()
        }
    }

    private fun back() {
        ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
        settle()
    }

    private fun focus(tag: String) {
        ui.onAllNodes(isFocused()).assertCountEquals(1)
        ui.onNodeWithTag(tag).assertIsDisplayed().assertIsFocused()
    }

    private fun render(library: Library = populated, client: Client = Client.AVAILABLE) {
        gaming.state.value = GamingState(library = library, loading = false, client = client)
        ui.setContent { BaranTV(launcher.state.collectAsState().value, launcher, gaming) }
        settle()
        press(UP, RIGHT, RIGHT)
        focus("nav.Gaming")
        ui.onNodeWithTag("nav.Home").assertIsSelected()
        press(OK)
        ui.onNodeWithTag("nav.Gaming").assertIsSelected()
    }

    private fun transition(transform: (GamingState) -> GamingState) {
        ui.runOnIdle { gaming.state.value = transform(gaming.state.value) }
        settle()
    }

    private fun actions(vararg expected: GamingEvent) {
        ui.runOnIdle {
            assertEquals(expected.toList(), events.filterNot { it == GamingEvent.Refresh })
        }
    }

    @Test fun offscreenGameDetailsReturnToTheSameFavoriteAndBackToHome() {
        render()
        focus("game.g0")
        for (game in games.drop(1)) {
            press(RIGHT)
            focus("game.${game.id}")
        }
        press(OK)
        focus("detail.open")
        press(RIGHT, OK)
        focus("detail.favorite")
        ui.onNodeWithTag("detail.favorite").assertIsSelected()
        actions(GamingEvent.Favorite("g8"))
        back()
        focus("game.g8")
        press(RIGHT)
        focus("gaming.add")
        back()
        ui.onNodeWithTag("nav.Home").assertIsSelected()
    }

    @Test fun gameEditorSavesTheExistingIdentityAndMapping() {
        render()
        press(OK, RIGHT, RIGHT)
        focus("detail.edit")
        press(OK)
        ui.onNodeWithTag("editor.name").performTextReplacement("Renamed")
        settle()
        ui.onNodeWithTag("editor.save").performClick()
        settle()
        ui.onNodeWithTag("editor.save").assertDoesNotExist()
        actions(GamingEvent.SaveGame("g0", "Renamed", pc.id))
        ui.onNodeWithText("Renamed").assertIsDisplayed()
        back()
        focus("game.g0")
    }

    @Test fun firstRunNeedsSetupAndInvalidHostCannotEscapeTheEditor() {
        render(Library(), Client.MISSING)
        focus("gaming.pc")
        press(DOWN, OK)
        focus("host.add")
        press(OK)
        val name = ui.onNodeWithTag("editor.name")
        val dialog = name.assertIsFocused().fetchSemanticsNode().root as ViewRootForTest
        name.performTextReplacement("Desk")
        settle()
        dialogPress(dialog, DOWN)
        ui.onNodeWithTag("editor.address").assertIsFocused().performTextReplacement("1")
        settle()
        dialogPress(dialog, DOWN, OK)
        ui.onNodeWithTag("editor.save").assertIsFocused()
        ui.onNodeWithText("private IPv4", substring = true).assertExists()
        ui.runOnIdle {
            val owner = checkNotNull(dialog.view.findViewTreeOnBackPressedDispatcherOwner())
            check(owner !== ui.activity)
            owner.onBackPressedDispatcher.onBackPressed()
        }
        settle()
        ui.onNodeWithTag("editor.name").assertDoesNotExist()
        focus("host.add")
        back()
        focus("gaming.desktop")
        actions()
    }

    @Test fun pcFocusSelectionAndExplicitReachabilityCheckAreSeparate() {
        render()
        press(UP, UP, OK)
        focus("host.alpha")
        press(DOWN)
        focus("host.beta")
        actions()
        press(OK)
        actions(GamingEvent.SelectHost(other.id))
        press(DOWN)
        focus("host.check")
        press(OK)
        transition { it.copy(reach = Reach.OFFLINE) }
        focus("host.check")
        back()
        focus("gaming.pc")
        actions(GamingEvent.SelectHost(other.id), GamingEvent.CheckHost)
    }

    @Test fun profilePreviewAndLockedMaximumDoNotApplyOrLaunchAnything() {
        render()
        press(UP, RIGHT, RIGHT, OK)
        focus("profile.PERFORMANCE")
        press(DOWN)
        focus("profile.BALANCED")
        actions()
        ui.onNodeWithTag("profile.PERFORMANCE").assertIsSelected()
        ui.onNodeWithText("Preview · Balanced").assertExists()
        press(OK, DOWN, DOWN)
        focus("profile.MAXIMUM")
        press(OK)
        ui.onNodeWithTag("profile.BALANCED").assertIsSelected()
        ui.onNodeWithText("First validate", substring = true).assertExists()
        ui.onNodeWithText("Unconfirmed").assertExists()
        actions(GamingEvent.Request(Profile.BALANCED))
        back()
        focus("gaming.settings")
    }

    @Test fun validationRequiresSeparateOwnerReportsAndReturnsToGameSettings() {
        render()
        press(OK, DOWN, OK)
        focus("profile.PERFORMANCE")
        press(RIGHT, DOWN)
        focus("profile.validation")
        press(OK)
        ui.onNodeWithText("Back").assertIsFocused()
        ui.onNodeWithTag("validation.stable").assertDoesNotExist()
        ui.onNodeWithTag("validation.applied").performClick()
        settle()
        val applied = GamingEvent.Record(Observation(Trial.BASELINE, Finding.APPLIED))
        actions(applied)
        focus("profile.validation")
        press(OK)
        ui.onNodeWithTag("validation.applied").assertDoesNotExist()
        ui.onNodeWithTag("validation.stable").performClick()
        settle()
        actions(applied, GamingEvent.Record(Observation(Trial.BASELINE, Finding.STABLE)))
        ui.onNodeWithText("Next ${Trial.QHD.label}", substring = true).assertExists()
        back()
        focus("detail.settings")
        back()
        focus("game.g0")
    }

    @Test fun switchedOrMissingPcCannotOpenTheWrongGame() {
        render(populated.copy(selectedId = other.id))
        press(OK, OK)
        focus("host.beta")
        back()
        focus("detail.open")
        transition {
            it.copy(library = it.library.applyEdit(GamingEvent.RemoveHost(pc.id)))
        }
        ui.onNodeWithText("Assign PC").assertIsDisplayed()
        press(OK)
        ui.onNodeWithTag("editor.name").assertIsFocused()
        ui.onNodeWithTag("editor.cancel").performClick()
        settle()
        focus("detail.open")
        actions()
    }

    @Test fun emptyCatalogQuickActionsHaveDistinctTargetsAndRestoreTheirOwnFocus() {
        render(populated.copy(games = emptyList()))
        focus("gaming.desktop")
        press(OK)
        focus("launch.cancel")
        press(OK)
        focus("gaming.desktop")
        press(RIGHT, OK)
        focus("launch.cancel")
        back()
        focus("gaming.steam")
        actions(
            GamingEvent.Open(Target.Desktop), GamingEvent.Cancel,
            GamingEvent.Open(Target.Steam), GamingEvent.Cancel
        )
    }

    @Test fun failedOpenSupportsRetryThenCancellationWithoutHistory() {
        render()
        press(OK, OK)
        val open = GamingEvent.Open(Target.Entry("g0"))
        focus("launch.cancel")
        actions(open)
        transition { it.copy(launch = it.launch.copy(stage = Stage.FAILED, error = "Client unavailable")) }
        focus("launch.retry")
        ui.onNodeWithText("Client unavailable", substring = true).assertIsDisplayed()
        press(OK)
        focus("launch.cancel")
        back()
        focus("detail.open")
        actions(open, GamingEvent.Retry, GamingEvent.Cancel)
        back()
        focus("game.g0")
        ui.onNodeWithText("Moonlight requests").assertDoesNotExist()
    }

    @Test fun handedOffRequestReturnsToDetailsAndHistoryClearRequiresConfirmation() {
        render(populated.copy(games = games.take(1)))
        press(OK, OK)
        val open = GamingEvent.Open(Target.Entry("g0"))
        transition { it.copy(launch = it.launch.copy(stage = Stage.DISPATCHING)) }
        transition {
            it.copy(
                launch = it.launch.copy(stage = Stage.HANDED_OFF),
                library = it.library.recordHandoff("g0", pc.id)
            )
        }
        focus("detail.open")
        transition { it.copy(launch = Launch()) }
        back()
        focus("game.g0")
        press(DOWN)
        focus("requests.g0")
        press(OK)
        focus("detail.open")
        back()
        focus("requests.g0")
        press(RIGHT, OK)
        ui.onNodeWithText("Cancel").assertIsFocused().performClick()
        settle()
        focus("gaming.clear")
        actions(open)
        press(OK)
        ui.onNodeWithText("Clear").performClick()
        settle()
        actions(open, GamingEvent.ClearHistory)
        ui.onNodeWithText("Moonlight requests").assertDoesNotExist()
        focus("game.g0")
    }
}
