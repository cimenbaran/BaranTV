package dev.barantv.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import dev.barantv.*
import dev.barantv.core.inputLabel

private const val REFRESH = "inputs.refresh"

// Preserve a way to unpin/reorder a port after the TV provider disappears.
// A saved key alone must never authorize a source change.
internal fun LauncherState.findItem(id: String?): LauncherItem? {
    if (id == null) return null
    if (!id.isHdmiKey()) return apps.firstOrNull { it.id == id }
    return inputs.firstOrNull { it.id == id } ?: if (id in prefs.favorites) {
        val rawId = id.substringAfter(':')
        val name = inputLabel(rawId, null, null)
        HdmiInput(rawId, "$name · Unavailable", InputStatus.UNAVAILABLE)
    } else null
}

internal fun LauncherState.favoriteItems(): List<LauncherItem> {
    val byId = apps.associateBy { it.id }
    return prefs.favorites.distinct().filterNot { it in prefs.hidden }.mapNotNull { key ->
        if (key.isHdmiKey()) findItem(key) else byId[key]
    }
}

internal val InputStatus.description: String
    get() = when (this) {
        InputStatus.CONNECTED -> "Connected"
        InputStatus.STANDBY -> "Standby"
        InputStatus.DISCONNECTED -> "Disconnected"
        InputStatus.UNKNOWN -> "Status unknown"
        InputStatus.UNAVAILABLE -> "Input unavailable"
    }

@Composable
internal fun InputsScreen(state: LauncherState, request: Int, active: Boolean, manage: Manage) {
    val header = LocalHeader.current
    val launcher = LocalLauncher.current
    val tags = remember(state.inputs) { state.inputs.map { "input.${it.id}" } }
    val nav = rememberNavigation(tags.firstOrNull() ?: REFRESH)
    LaunchedEffect(request) { nav.go(fallback(nav.current, tags, REFRESH)) }
    LaunchedEffect(tags) {
        if (active && nav.current.tag !in tags) nav.go(fallback(nav.current, tags, REFRESH))
    }
    Column(Modifier.fillMaxSize()) {
        PageHeading("HDMI inputs", if (tags.isEmpty()) "External devices" else
            "Press OK to switch. Hold OK to add or remove a favorite.")
        if (tags.isEmpty()) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Text(state.inputError ?: "No HDMI inputs detected", fontSize = 19.sp, color = Snow)
                if (state.inputError == null) {
                    Text("You can also use the INPUT button on your TV remote.", fontSize = 14.sp, color = Muted)
                }
                Spacer(Modifier.height(18.dp))
                TvTarget({ launcher.send(Event.RefreshInputs) }, Modifier.destination(nav, REFRESH).arrows {
                    if (it == Direction.UP) header.requestFocus()
                    true
                }) {
                    Text("Refresh inputs", Modifier.padding(horizontal = 22.dp, vertical = 12.dp), fontSize = 16.sp)
                }
            }
        } else {
            Spacer(Modifier.height(20.dp))
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val columns = if (maxWidth / LocalDensity.current.fontScale >= 550.dp) 3 else 2
                val cellHeight = maxOf(146.dp, 86.dp + with(LocalDensity.current) { 42.sp.toDp() })
                val scroll = rememberLazyGridState()
                RevealGrid(scroll, tags.indexOf(nav.pending), columns)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns), state = scroll, contentPadding = PaddingValues(9.dp),
                    horizontalArrangement = Arrangement.spacedBy(17.dp),
                    verticalArrangement = Arrangement.spacedBy(17.dp)
                ) {
                    itemsIndexed(state.inputs, key = { _, port -> port.id }) { index, port ->
                        AppCard(
                            port, Modifier.fillMaxWidth().height(cellHeight).destination(nav, tags[index], index)
                                .arrows {
                                    if (it == Direction.UP && index < columns) header.requestFocus()
                                    else nav.go(tags[neighbor(index, tags.size, columns, it)])
                                    true
                                },
                            manage, markFavorite = true, showSignal = true
                        )
                    }
                }
            }
        }
    }
}
