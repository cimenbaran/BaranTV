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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.barantv.ui.BaranTV
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Keys stay in the test activity. Nothing in this suite should launch or modify a real app. */
@RunWith(AndroidJUnit4::class)
class LauncherNavigationTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private val apps = List(11) { n ->
        val label = ('A' + n) + " TV"
        TvApp("test.app$n/test.app$n.Entry", label, installedAt = n.toLong())
    }
    private val events = mutableListOf<Event>()
    private val fake = object : Launcher {
        override val state = MutableStateFlow(LauncherState())
        override fun send(event: Event) {
            events += event
        }
        fun commitReset() {
            require(events.last() == Event.Reset)
            val previous = state.value
            state.value = previous.copy(prefs = Prefs(), resetRevision = previous.resetRevision + 1)
        }
        override suspend fun icon(app: TvApp) = null
    }

    private fun render(
        prefs: Prefs = Prefs(),
        catalog: List<TvApp> = apps,
        stock: Boolean = true
    ) {
        fake.state.value = LauncherState(
            apps = catalog, prefs = prefs, network = Network.OFFLINE,
            loading = false, stockAvailable = stock
        )
        ui.setContent { BaranTV(fake.state.collectAsState().value, fake, UnusedGaming) }
        settle()
    }

    private fun settle() {
        // Navigation waits for destinations to be composed and placed, including lazy cells.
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

    private fun back() {
        ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
        settle()
    }

    private fun focus(tag: String) {
        ui.onAllNodes(isFocused()).assertCountEquals(1)
        ui.onNodeWithTag(tag).assertIsDisplayed().assertIsFocused()
    }

    @Test fun largeTextKeepsRecentNameCategoryAndRecoveryCardVisible() {
        val app = apps.first().copy(label = "BaranTV")
        val state = LauncherState(
            apps = listOf(app), prefs = Prefs(recent = listOf(app.id)), loading = false
        )
        ui.setContent {
            val scaled = Density(LocalDensity.current.density, fontScale = 2f)
            CompositionLocalProvider(LocalDensity provides scaled) { BaranTV(state, fake, UnusedGaming) }
        }
        settle()

        fun checkLabel(label: String) {
            val results = mutableListOf<TextLayoutResult>()
            ui.onNodeWithText(label, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            val layout = results.single()
            assertEquals(label, 1, layout.lineCount)
            assertTrue("$label truncated at ${layout.size} (line bottom ${layout.getLineBottom(0)})",
                !layout.isLineEllipsized(0) && !layout.hasVisualOverflow)
        }

        press(DOWN)
        focus("recent." + app.id)
        checkLabel("BaranTV")
        press(UP, UP, RIGHT, RIGHT, RIGHT, RIGHT, OK)
        repeat(4) { press(DOWN) }
        ui.onNodeWithText("Accessibility").assertIsFocused()
        checkLabel("Accessibility")
        press(DOWN, RIGHT, OK)
        val card = ui.onNodeWithText("Open Stock Launcher").assertIsFocused().fetchSemanticsNode()
        assertTrue("Recovery focus border clipped", card.boundsInRoot.height >= card.size.height - 1)
        press(RIGHT, RIGHT, RIGHT, OK)
        ui.onNodeWithText("Cancel").assertIsDisplayed().assertIsFocused()
        ui.runOnIdle { assertTrue(events.isEmpty()) }
    }

    @Test fun coldStartReplacesLoadingActionWithFirstPersistedFavorite() {
        fake.state.value = LauncherState()
        ui.setContent { BaranTV(fake.state.collectAsState().value, fake, UnusedGaming) }
        settle()
        ui.onNodeWithText("Open Apps").assertIsFocused()
        ui.runOnIdle {
            fake.state.value = LauncherState(
                apps = apps, prefs = Prefs(favorites = listOf(apps.last().id)), loading = false
            )
        }
        settle()
        focus("favorite." + apps.last().id)
    }

    @Test fun emptyHomeAndHeaderKeepSelectionSeparateFromFocus() {
        render(catalog = emptyList())
        ui.onNodeWithText("Open Apps").assertIsFocused()
        ui.onNodeWithContentDescription("Offline").assertIsDisplayed()
        press(UP, RIGHT)
        focus("nav.Apps")
        ui.onNodeWithTag("nav.Home").assertIsSelected()
        press(OK)
        ui.onNodeWithTag("nav.Apps").assertIsSelected()
        ui.onNodeWithText("All apps").assertIsDisplayed()
        ui.onAllNodes(isFocused()).assertCountEquals(1)
        back()
        ui.onNodeWithText("Open Apps").assertIsFocused()
    }

    @Test fun appsFilterReturnsToTheSelectedActivityAndOffersRecoveryFromAnEmptyList() {
        render()
        press(OK)
        focus("app." + apps.first().id)
        press(RIGHT, UP)
        focus("filter.ALPHABETICAL")
        press(RIGHT, OK, DOWN)
        ui.onNodeWithText("Show all apps").assertIsFocused()
        press(UP, RIGHT, OK, DOWN)
        // The same activity remains reachable after the install-time sort moves it.
        focus("app." + apps[1].id)
        press(OK)
        ui.runOnIdle { assertEquals(listOf(Event.Open(apps[1].id)), events) }
    }

    @Test fun refreshingAnEmptyCatalogRetainsAUsableActionOnFailure() {
        render(catalog = emptyList())
        press(OK)
        ui.onNodeWithText("Refresh apps").assertIsFocused()
        press(OK)
        ui.runOnIdle {
            assertEquals(listOf(Event.Refresh), events)
            fake.state.value = fake.state.value.copy(error = "Refresh failed")
        }
        settle()
        ui.onNodeWithText("Refresh apps").assertIsFocused()
        ui.runOnIdle { fake.state.value = fake.state.value.copy(apps = apps, error = null) }
        settle()
        focus("app." + apps.first().id)
    }

    @Test fun favoritesScrollRestoreAndClampWhenTheSelectedAppDisappears() {
        render(Prefs(favorites = apps.map { it.id }, recent = listOf(apps.first().id)))
        focus("favorite." + apps.first().id)
        for (index in 1..apps.lastIndex) {
            press(RIGHT)
            focus("favorite." + apps[index].id)
        }
        focus("favorite." + apps.last().id)
        press(RIGHT, UP)
        focus("nav.Home")
        press(DOWN)
        focus("favorite." + apps.last().id)
        ui.runOnIdle { fake.state.value = fake.state.value.copy(apps = apps.dropLast(1)) }
        settle()
        focus("favorite." + apps[apps.lastIndex - 1].id)
        press(DOWN)
        focus("recent." + apps.first().id)
        press(OK)
        ui.runOnIdle { assertEquals(listOf(Event.Open(apps.first().id)), events) }
    }

    @Test fun leavingACardCancelsAnUnfinishedHold() {
        render(Prefs(favorites = apps.take(2).map { it.id }))
        val start = SystemClock.uptimeMillis()
        ui.runOnIdle {
            ui.activity.dispatchKeyEvent(KeyEvent(start, start, KeyEvent.ACTION_DOWN, OK, 0))
        }
        press(RIGHT)
        ui.mainClock.advanceTimeBy(650)
        ui.runOnIdle {
            ui.activity.dispatchKeyEvent(KeyEvent(start, start + 850, KeyEvent.ACTION_UP, OK, 0))
            assertTrue(events.isEmpty())
        }
        settle()
        ui.onNodeWithText("Open application").assertDoesNotExist()
        focus("favorite." + apps[1].id)
    }

    @Test fun controllerSelectAndCancelReturnToHome() {
        render()
        press(KeyEvent.KEYCODE_BUTTON_A)
        focus("app." + apps.first().id)
        press(KeyEvent.KEYCODE_BUTTON_B)
        ui.onNodeWithText("Open Apps").assertIsFocused()
        ui.runOnIdle { assertTrue(events.isEmpty()) }
    }

    @Test fun controllerCancelClosesThePanelBeforeLeavingApps() {
        render()
        press(OK)
        val now = SystemClock.uptimeMillis()
        ui.runOnIdle {
            ui.activity.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, OK, 0))
            ui.activity.dispatchKeyEvent(KeyEvent(now, now + 600, KeyEvent.ACTION_UP, OK, 0))
        }
        settle()
        val dialogRoot = ui.onNodeWithText("Open application").fetchSemanticsNode().root as ViewRootForTest
        ui.runOnIdle {
            val decor = dialogRoot.testWindow()
            check(decor !== ui.activity.window.decorView)
            decor.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BUTTON_B))
            decor.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BUTTON_B))
        }
        settle()
        ui.onNodeWithText("Open application").assertDoesNotExist()
        focus("app." + apps.first().id)
        ui.runOnIdle { assertTrue(events.isEmpty()) }
    }

    @Test fun holdOpensManagementWithoutLaunchingAndDismissesOnRemoval() {
        val app = apps.first()
        render(Prefs(favorites = listOf(app.id)))
        focus("favorite." + app.id)
        val start = SystemClock.uptimeMillis()
        ui.runOnIdle {
            ui.activity.dispatchKeyEvent(KeyEvent(start, start, KeyEvent.ACTION_DOWN, OK, 0))
        }
        ui.mainClock.advanceTimeBy(650)
        ui.onNodeWithText("Open application").assertIsDisplayed()
        ui.runOnIdle {
            ui.activity.dispatchKeyEvent(KeyEvent(start, start + 650, KeyEvent.ACTION_UP, OK, 0))
            assertTrue(events.isEmpty())
        }
        ui.onNodeWithText("Remove from favorites").assertIsDisplayed()
        ui.onNodeWithText("Reorder").assertIsDisplayed()
        ui.runOnIdle { fake.state.value = fake.state.value.copy(apps = apps.drop(1)) }
        settle()
        ui.onNodeWithText("Open application").assertDoesNotExist()
        ui.onNodeWithText("Open Apps").assertIsFocused()
    }

    @Test fun searchUsesTheOnScreenKeyboardAndExcludesHiddenApps() {
        val visible = TvApp("test.quiz/test.quiz.Entry", "Quiz")
        val hidden = TvApp("test.quiet/test.quiet.Entry", "Quiet")
        render(Prefs(hidden = setOf(hidden.id)), listOf(visible, hidden))
        press(UP, RIGHT, RIGHT, RIGHT, OK)
        focus("key.q")
        press(OK)
        ui.onNodeWithTag("search." + visible.id).assertIsDisplayed()
        ui.onNodeWithTag("search." + hidden.id).assertDoesNotExist()
        ui.onNodeWithText("Search results (1)").assertIsDisplayed()
        press(RIGHT, OK)
        ui.onNodeWithText("No applications found").assertIsDisplayed()
        ui.runOnIdle { assertTrue(events.isEmpty()) }
    }

    @Test fun unhideLastItemReturnsFocusToTheEmptyDirectoryAction() {
        val hidden = apps.first()
        render(Prefs(hidden = setOf(hidden.id)))
        press(UP, RIGHT, RIGHT, RIGHT, RIGHT, OK, DOWN, DOWN, RIGHT, DOWN, OK)
        ui.onNodeWithText(hidden.label).assertIsFocused()
        press(OK)
        ui.onNodeWithText("Open application").assertDoesNotExist()
        ui.onNodeWithText("Unhide").assertIsFocused().performClick()
        settle()
        // Publish the persisted change after the management dialog has closed.
        ui.runOnIdle {
            assertEquals(listOf(Event.Hide(hidden.id, false)), events)
            fake.state.value = fake.state.value.copy(prefs = Prefs())
        }
        settle()
        ui.onNodeWithText("No hidden apps · Go back").assertIsFocused()
        press(OK)
        ui.onNodeWithText("Hidden apps").assertIsFocused()
    }

    @Test fun hardwareSearchEditsAndSubmitsOnlyTheFinalQuery() {
        render(catalog = listOf(TvApp("test.q/test.q.Entry", "Quiz")))
        press(UP, RIGHT, RIGHT, RIGHT, OK)
        press(KeyEvent.KEYCODE_Q, KeyEvent.KEYCODE_Z, LEFT, KeyEvent.KEYCODE_U, KeyEvent.KEYCODE_FORWARD_DEL)
        focus("query")
        ui.runOnIdle { assertTrue(events.isEmpty()) }
        press(KeyEvent.KEYCODE_ENTER)
        focus("search.test.q/test.q.Entry")
        ui.runOnIdle { assertEquals(listOf(Event.Submit("qu")), events) }
    }

    @Test fun gridReachesPartialLastRowAndReturnsByColumn() {
        val catalog = List(43) { index ->
            TvApp("test.grid$index/test.grid$index.Entry", "Tile " + index.toString().padStart(2, '0'))
        }
        fun tag(index: Int) = "app." + catalog[index].id
        render(catalog = catalog)
        press(OK)
        focus(tag(0))
        // Identify the actual responsive row using on-screen geometry.
        val first = ui.onNodeWithTag(tag(0)).fetchSemanticsNode().boundsInRoot
        val columns = (1..5).first { index ->
            ui.onNodeWithTag(tag(index)).fetchSemanticsNode().boundsInRoot.center.y > first.bottom
        }
        assertTrue(columns in 3..5)
        repeat(columns - 1) { press(RIGHT) }
        var position = columns - 1
        while (position < catalog.lastIndex) {
            press(DOWN)
            position = (position + columns).coerceAtMost(catalog.lastIndex)
            focus(tag(position))
        }
        press(RIGHT, DOWN)
        focus(tag(catalog.lastIndex))
        while (position >= columns) {
            press(UP)
            position -= columns
            focus(tag(position))
        }
        press(UP)
        focus("filter.ALPHABETICAL")
        press(DOWN)
        focus(tag(position))
    }

    @Test fun accentEditorSelectsAnActualPreferenceAndReturnsToTheSetting() {
        render()
        ui.onNodeWithTag("nav.Settings").performClick()
        settle()
        ui.onNodeWithText("Accent color").performClick()
        settle()
        ui.onNodeWithText("Cyan").assertIsSelected()
        ui.onNodeWithText("Purple").performClick()
        settle()
        ui.runOnIdle {
            assertEquals(listOf(Event.SetAccent(Accent.PURPLE)), events)
            fake.state.value = fake.state.value.copy(prefs = Prefs(accent = Accent.PURPLE))
        }
        settle()
        ui.onNodeWithText("Accent color").performClick()
        settle()
        ui.onNodeWithText("Purple").assertIsSelected().assertIsFocused()
    }

    @Test fun reorderDraftCancelsOnBackAndOnlyCommitsOnOk() {
        val pinned = apps.take(3).map { it.id }
        render(Prefs(favorites = pinned))
        val now = SystemClock.uptimeMillis()
        ui.runOnIdle {
            ui.activity.dispatchKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, OK, 0))
            ui.activity.dispatchKeyEvent(KeyEvent(now, now + 600, KeyEvent.ACTION_UP, OK, 0))
        }
        settle()
        ui.onNodeWithText("Open application").assertIsFocused()
        // Compose Dialog owns a separate Android window. Send input to its host only.
        val dialogRoot = ui.onNodeWithTag("ORDER").fetchSemanticsNode().root as ViewRootForTest
        fun dialogPress(vararg keys: Int) {
            keys.forEach { key ->
                ui.runOnIdle {
                    val decor = dialogRoot.testWindow()
                    check(decor !== ui.activity.window.decorView)
                    decor.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, key))
                    decor.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, key))
                }
                settle()
            }
        }
        dialogPress(DOWN, DOWN, OK, RIGHT)
        ui.onNodeWithText("Position 2 of 3").assertIsFocused()
        ui.runOnIdle {
            val owner = checkNotNull(dialogRoot.view.findViewTreeOnBackPressedDispatcherOwner())
            check(owner !== ui.activity)
            owner.onBackPressedDispatcher.onBackPressed()
        }
        settle()
        ui.onNodeWithText("Reorder").assertIsFocused()
        ui.runOnIdle { assertTrue(events.isEmpty()) }
        dialogPress(OK, RIGHT, RIGHT, OK)
        ui.runOnIdle {
            val reordered = listOf(pinned[1], pinned[2], pinned.first())
            assertEquals(listOf(Event.Order(reordered)), events)
        }
    }

    private fun recovery(stock: Boolean = true) {
        render(stock = stock)
        press(UP, RIGHT, RIGHT, RIGHT, RIGHT, OK)
        ui.onNodeWithTag("nav.Settings").assertIsSelected()
        press(RIGHT)
        ui.onNodeWithText("Theme").assertIsFocused()
        press(LEFT)
        repeat(5) { press(DOWN) }
        ui.onNodeWithText("System & recovery").assertIsFocused()
        press(RIGHT, OK)
        ui.onNodeWithText("Open Stock Launcher").assertIsFocused()
        ui.onNodeWithText("Theme").assertDoesNotExist()
    }

    @Test fun standaloneRecoveryMapsEveryCardAndRequiresConfirmation() {
        recovery()
        press(OK, RIGHT, OK, RIGHT, OK)
        val expected = listOf(
            Event.Go(Destination.STOCK), Event.Go(Destination.SETTINGS), Event.Go(Destination.APP_INFO)
        )
        ui.runOnIdle { assertEquals(expected, events) }
        press(RIGHT, OK)
        ui.onNodeWithText("Cancel").assertIsFocused().performClick()
        settle()
        ui.runOnIdle { assertEquals(expected, events) }
        ui.onNodeWithText("Restore Preferences").assertIsFocused()
        press(OK)
        ui.onNodeWithText("Restore").performClick()
        settle()
        ui.runOnIdle { assertEquals(expected + Event.Reset, events) }
        ui.onNodeWithText("Recovery & System").assertIsDisplayed()
        ui.runOnIdle { fake.commitReset() }
        settle()
        ui.onNodeWithTag("nav.Home").assertIsSelected()
    }

    @Test fun unavailableStockRouteOffersSettingsAndBackRestoresCategory() {
        recovery(stock = false)
        press(OK)
        ui.onNodeWithText("Cancel").assertIsFocused()
        ui.onNodeWithText("Open settings").performClick()
        settle()
        ui.runOnIdle { assertEquals(listOf(Event.Go(Destination.SETTINGS)), events) }
        back()
        ui.onNodeWithTag("nav.Settings").assertIsSelected()
        ui.onNodeWithText("Recovery & System").assertIsDisplayed()
    }
}
