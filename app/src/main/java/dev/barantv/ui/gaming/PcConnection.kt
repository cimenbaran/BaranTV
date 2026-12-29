package dev.barantv.ui.gaming

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import dev.barantv.gaming.*
import dev.barantv.gaming.Target
import dev.barantv.ui.*
import kotlinx.coroutines.launch

private const val ADD = "host.add"
private const val CHECK = "host.check"
private const val BACK = "host.back"
private const val OPEN = "host.open"
private const val HELP = "host.help"
private const val EDIT = "host.edit"
private const val REMOVE = "host.remove"

private enum class Editor { ADD, EDIT, REMOVE, HELP }

@Composable
internal fun PcConnection(
    state: GamingState, send: Send, request: Int, active: Boolean, origin: String, back: () -> Unit
) {
    val info = rememberScrollState()
    val library = state.library
    val host = library.host
    val hostTags = library.hosts.map { "host.${it.id}" }
    val left = hostTags + if (host == null) listOf(ADD, BACK) else listOf(CHECK, ADD, BACK)
    val actions = if (host == null) listOf(OPEN, HELP) else listOf(OPEN, HELP, EDIT, REMOVE)
    val selected = host?.let { "host.${it.id}" } ?: left.first()
    val nav = rememberNavigation(selected)
    LaunchedEffect(nav.current.tag in left, host?.id) {
        if (nav.current.tag in left) info.scrollTo(0)
    }
    var modal by remember(host?.id) { mutableStateOf<Editor?>(null) }
    fun entry(): String = nav.current.tag.takeIf { it in left || it in actions } ?: selected
    LaunchedEffect(request) { nav.go(entry()) }
    LaunchedEffect(left, actions) {
        if (active && nav.current.tag != entry()) nav.go(entry())
    }
    Column(Modifier.fillMaxSize().padding(top = 9.dp)) {
        PageHeading("PC connection", "Manage your local streaming connection")
        Spacer(Modifier.height(21.dp))
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(17.dp)) {
            Column(Modifier.fillMaxWidth(.38f)) {
                Title("Available PCs")
                Spacer(Modifier.height(6.dp))
                if (library.hosts.isEmpty()) {
                    Text("No saved PCs. Find a PC in Moonlight or add a trusted PC here.",
                        Modifier.padding(8.dp), fontSize = 14.sp, color = Muted)
                }
                val scroll = rememberLazyListState()
                RevealRow(scroll, left.indexOf(nav.pending))
                LazyColumn(Modifier.fillMaxSize(), state = scroll, contentPadding = PaddingValues(7.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(left, key = { _, tag -> tag }) { i, tag ->
                        val cell = Modifier.fillMaxWidth().position(
                            nav, tag, i, right = OPEN, up = left.getOrNull(i - 1) ?: HEADER,
                            down = left.getOrNull(i + 1)
                        )
                        when (tag) {
                            ADD -> Option("Add PC manually", Icons.Outlined.Add, cell.heightIn(min = 45.dp)) {
                                modal = Editor.ADD
                            }
                            CHECK -> Option(
                                if (state.reach == Reach.CHECKING) "Cancel check" else "Check connection",
                                Icons.Outlined.Sync, cell.heightIn(min = 45.dp)
                            ) { send(if (state.reach == Reach.CHECKING) GamingEvent.Cancel else GamingEvent.CheckHost) }
                            BACK -> ReturnLink(origin, cell, back)
                            else -> {
                                val item = library.hosts[i]
                                val current = host == item
                                val reach = if (current) state.reach else Reach.UNKNOWN
                                TvTarget(
                                    { send(GamingEvent.SelectHost(item.id)) },
                                    cell.heightIn(min = 66.dp), current
                                ) {
                                    Row(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.DesktopWindows, null, Modifier.size(31.dp))
                                        Spacer(Modifier.width(14.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(item.name, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text(reach.label + " · " +
                                                (if (current) state.pairing else Pairing.UNKNOWN).label,
                                                fontSize = 13.sp, color = Muted)
                                        }
                                        if (current) Icon(Icons.Outlined.Check, "Selected PC", tint = accent())
                                    }
                                }
                            }
                        }
                    }
                }
            }
            DetailPanel(Modifier.weight(1f).fillMaxHeight(), info) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 5.dp)) {
                    Icon(Icons.Outlined.DesktopWindows, null, Modifier.size(31.dp), tint = accent())
                    Spacer(Modifier.width(13.dp))
                    Text(host?.name ?: "Connect a PC", fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                val reach = if (host != null) state.reach else Reach.UNKNOWN
                Fact("Connection status", reach.label, reach.color)
                Fact("Pairing status", (if (host == null) Pairing.UNKNOWN else state.pairing).label)
                Fact("Streaming client", when (state.client) {
                    Client.AVAILABLE -> "Moonlight" + (state.version?.let { " · $it" } ?: "")
                    Client.MISSING -> "Moonlight unavailable"
                    Client.UNKNOWN -> "Unknown"
                })
                Fact("Wake-on-LAN", "Not configured")
                Text(
                    if (state.client == Client.MISSING) "Install Moonlight Game Streaming from Google Play."
                    else "Pair in Moonlight. Check connection tests only the selected PC’s local port.",
                    fontSize = 13.sp, color = Muted
                )
                Option("Open Moonlight", Icons.Outlined.PlayArrow,
                    Modifier.fillMaxWidth().heightIn(min = 39.dp).position(nav, OPEN, left = selected, down = HELP)
                ) { send(GamingEvent.Open(Target.ClientOnly)) }
                Option("Discovery, pairing & wake help", Icons.AutoMirrored.Outlined.HelpOutline,
                    Modifier.fillMaxWidth().heightIn(min = 39.dp)
                        .position(nav, HELP, left = selected, up = OPEN, down = EDIT.takeIf { host != null })
                ) { modal = Editor.HELP }
                if (host != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Option("Edit PC", Icons.Outlined.Edit,
                            Modifier.weight(1f).position(nav, EDIT, left = selected, right = REMOVE, up = HELP,
                                down = REMOVE)) { modal = Editor.EDIT }
                        Option("Remove PC", Icons.Outlined.DeleteOutline,
                            Modifier.weight(1f).position(nav, REMOVE, left = EDIT, up = EDIT)
                        ) { modal = Editor.REMOVE }
                    }
                }
            }
        }
    }
    when (modal) {
        Editor.ADD -> LibraryEditor(library, send, addingPc = true) { modal = null }
        Editor.EDIT -> if (host != null) LibraryEditor(library, send, host = host) { modal = null }
        Editor.REMOVE -> if (host != null) ConfirmAction(
            "Remove PC?",
            "Remove ${host.name} from BaranTV? Its games will stay here without a PC assignment. " +
                "Their request history will be cleared. Moonlight pairing is unchanged.",
            "Remove", cancel = { modal = null }
        ) {
            modal = null
            send(GamingEvent.RemoveHost(host.id))
        }
        Editor.HELP -> PairingHelp { modal = null }
        null -> Unit
    }
}

@Composable
private fun PairingHelp(close: () -> Unit) {
    Dialog(onDismissRequest = close) {
        val focus = remember { FocusRequester() }
        val scroll = rememberScrollState()
        val scope = rememberCoroutineScope()
        Column(Modifier.width(520.dp).background(Ink, RoundedCornerShape(16.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Title("Connection help")
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Start Sunshine on your PC. Open Moonlight on this TV and choose your PC. " +
                    "If it is missing, use Add PC Manually in Moonlight and enter the PC’s private IPv4 address.",
                    color = Snow, fontSize = 15.sp)
                Text("Enter the PIN shown by Moonlight only in Sunshine on the trusted PC. " +
                    "Saving a PC here does not pair it.", color = Snow, fontSize = 15.sp)
                Text("To wake a PC, first verify its network and wake settings with its owner. " +
                    "Use Moonlight’s wake action only if configured. BaranTV sends no wake packets.",
                    color = Muted, fontSize = 14.sp)
            }
            if (scroll.canScrollForward || scroll.canScrollBackward) {
                Text("↑ ↓   Scroll instructions", fontSize = 13.sp, color = Muted)
            }
            Option("Close", Icons.Outlined.Close, Modifier.fillMaxWidth().focusRequester(focus)
                .testTag("host.help.close").arrows {
                    if (it == Direction.UP || it == Direction.DOWN) {
                        val delta = if (it == Direction.UP) -.75f else .75f
                        scope.launch { scroll.scrollBy(scroll.viewportSize * delta) }
                    }
                    true
                }, onClick = close)
        }
        LaunchedEffect(Unit) { focus.requestFocus() }
    }
}
