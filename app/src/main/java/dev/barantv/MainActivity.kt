package dev.barantv

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.barantv.core.HomeRouting
import dev.barantv.core.LauncherModel
import dev.barantv.gaming.GamingModel
import dev.barantv.ui.BaranTV

class MainActivity : ComponentActivity() {
    private val launcher by viewModels<LauncherModel>()
    private val gaming by viewModels<GamingModel>()
    private val homeRequest = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val state by launcher.state.collectAsStateWithLifecycle()
            BaranTV(state, launcher, gaming, homeRequest = homeRequest.intValue)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Back from an external app restores focus. A fresh Home intent goes to the first tab.
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeRequest.intValue++
        }
    }

    override fun onResume() {
        super.onResume()
        launcher.send(Event.Refresh)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) HomeRouting.onLauncherFocused()
    }
}
