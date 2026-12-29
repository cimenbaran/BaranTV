package dev.barantv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.barantv.core.LauncherModel
import dev.barantv.gaming.GamingModel
import dev.barantv.ui.BaranTV

class MainActivity : ComponentActivity() {
    private val launcher by viewModels<LauncherModel>()

    private val gaming by viewModels<GamingModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val state by launcher.state.collectAsStateWithLifecycle()
            BaranTV(state, launcher, gaming)
        }
    }

    override fun onResume() {
        super.onResume()
        launcher.send(Event.Refresh)
    }
}
