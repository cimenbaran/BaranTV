package dev.barantv

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.barantv.gaming.*
import dev.barantv.ui.BaranTV
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Headless Compose render review using fixtures. Never captures a device, desktop or real catalog. */
@RunWith(AndroidJUnit4::class)
class GamingRenderTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()

    private val launcher = object : Launcher {
        override val state = MutableStateFlow(LauncherState(loading = false))
        override fun send(event: Event) = error("Unexpected launcher action")
        override suspend fun icon(app: TvApp) = null
    }

    private val pc = Host("test", "Test PC", "local.invalid")
    private val games = List(7) { Game("g$it", "Local title ${it + 1}", pc.id) }
    private val gaming = object : Gaming {
        override val state = MutableStateFlow(GamingState(
            library = Library(listOf(pc), pc.id, games, setOf("g1"), listOf("g2", "g0", "g1")),
            loading = false, client = Client.AVAILABLE
        ))
        override fun send(event: GamingEvent) {
            if (event is GamingEvent.Open) {
                state.value = state.value.copy(launch = Launch(1L, event.target, Stage.CHECKING))
            }
        }
    }

    @Test fun standardSize() = render(1f)
    @Test fun doubleText() = render(2f)

    private fun render(scale: Float) {
        val dir = File("build/reports/gaming-render/${scale}x")
        dir.mkdirs()
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
                BaranTV(launcher.state.value, launcher, gaming)
            }
        }
        fun settle() {
            ui.mainClock.advanceTimeBy(220)
            ui.waitForIdle()
        }
        fun press(vararg keys: Int) {
            for (code in keys) {
                ui.runOnIdle {
                    ui.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
                    ui.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
                }
                settle()
            }
        }
        fun back() {
            ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
            settle()
        }
        fun frame(name: String, tag: String) {
            ui.onAllNodes(isFocused()).assertCountEquals(1)
            ui.onNodeWithTag(tag).assertIsDisplayed().assertIsFocused()
            val bitmap = ui.runOnIdle {
                val view = ui.activity.window.decorView
                val pixels = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
                view.draw(Canvas(pixels))
                pixels
            }
            File(dir, "$name.png").outputStream().use {
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
            bitmap.recycle()
        }
        val ok = KeyEvent.KEYCODE_DPAD_CENTER
        val up = KeyEvent.KEYCODE_DPAD_UP
        val down = KeyEvent.KEYCODE_DPAD_DOWN
        val right = KeyEvent.KEYCODE_DPAD_RIGHT
        settle()
        press(up, right, right, ok)
        frame("01_gaming_hub", "game.g0")
        val pcCard = ui.onNodeWithTag("gaming.pc").assertIsDisplayed().fetchSemanticsNode()
        assertTrue("Initial PC card should be in view", pcCard.boundsInRoot.height >= pcCard.size.height - 1)
        press(ok)
        frame("02_game_details", "detail.open")
        val strip = ui.onNodeWithTag("detail.pc").assertIsDisplayed().fetchSemanticsNode()
        assertTrue("Host strip extends below the visible area", strip.boundsInRoot.height >= strip.size.height - 1)
        press(down, right, ok)
        frame("03_pc_connection", "host.test")
        press(right)
        frame("03_pc_action", "host.open")
        back()
        press(KeyEvent.KEYCODE_DPAD_LEFT, ok)
        frame("04_streaming_settings", "profile.PERFORMANCE")
        press(down, down, down, right, down)
        frame("04_validation", "profile.validation")
        back()
        press(up, ok)
        frame("05_launch_status", "launch.cancel")
        ui.runOnIdle {
            val state = gaming.state.value
            gaming.state.value = state.copy(launch = state.launch.copy(
                stage = Stage.FAILED, error = "Could not open Moonlight. Check the client and retry."
            ))
        }
        settle()
        frame("05_error", "launch.retry")
    }
}
