package dev.barantv.ui.gaming

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import dev.barantv.gaming.*
import dev.barantv.ui.*

private enum class Page { HUB, DETAILS, PROFILES, HOSTS, LAUNCH }
internal typealias Send = (GamingEvent) -> Unit

@Composable
internal fun GamingScreen(state: GamingState, send: Send, request: Int, active: Boolean) {
    // Only supported paths are Hub → [Details] → [Profiles] → [Connection].
    // A transient launch can interrupt any of these without becoming a new history entry.
    var gameId by rememberSaveable { mutableStateOf<String?>(null) }
    var profiles by rememberSaveable { mutableStateOf(false) }
    var hosts by rememberSaveable { mutableStateOf(false) }
    val holder = rememberSaveableStateHolder()
    val page = when {
        state.launch.visible -> Page.LAUNCH
        hosts -> Page.HOSTS
        profiles -> Page.PROFILES
        gameId != null -> Page.DETAILS
        else -> Page.HUB
    }
    fun back() {
        when (page) {
            Page.LAUNCH -> send(GamingEvent.Cancel)
            Page.HOSTS -> {
                if (state.reach == Reach.CHECKING) send(GamingEvent.Cancel)
                hosts = false
            }
            Page.PROFILES -> profiles = false
            Page.DETAILS -> gameId = null
            Page.HUB -> return
        }
        holder.removeState(page.name)
    }
    BackHandler(enabled = page != Page.HUB) { back() }
    if (state.loading && page != Page.LAUNCH) {
        val nav = rememberNavigation("gaming.loading")
        LaunchedEffect(request) { nav.go(nav.current.tag) }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            PageHeading("Gaming", "Loading your saved PCs and games…")
            Spacer(Modifier.height(16.dp))
            val header = LocalHeader.current
            TvTarget({ header.requestFocus() }, Modifier.destination(nav, "gaming.loading")) {
                Text("Return to navigation", Modifier.padding(14.dp))
            }
        }
        return
    }
    val showPc = { hosts = true }
    val showProfiles = { profiles = true }
    holder.SaveableStateProvider(page.name) {
        when (page) {
            Page.HUB -> GamingHub(state, send, request, active, showPc, showProfiles) { gameId = it }
            Page.DETAILS -> GameDetails(
                state, send, request, state.library.game(gameId), showPc, showProfiles, ::back
            )
            Page.HOSTS -> PcConnection(
                state, send, request, active,
                if (profiles) "Streaming settings" else if (gameId != null) "Game details" else "Gaming",
                ::back
            )
            Page.PROFILES -> Profiles(state, send, request, if (gameId != null) "Game details" else "Gaming", ::back)
            Page.LAUNCH -> key(state.launch.id) {
                LaunchFeedback(state, send, request, ::back) {
                    back()
                    showPc()
                }
            }
        }
    }
}

internal const val HEADER = "gaming.header"
internal val Positive = Color(0xFF5DE298)
internal val Negative = Color(0xFFFF969D)

@Composable
internal fun Modifier.position(
    nav: Navigation, tag: String, index: Int = 0,
    left: String? = null, right: String? = null, up: String? = HEADER, down: String? = null
): Modifier {
    val header = LocalHeader.current
    return destination(nav, tag, index).arrows { arrow ->
        val next = when (arrow) {
            Direction.LEFT -> left
            Direction.RIGHT -> right
            Direction.UP -> up
            Direction.DOWN -> down
        }
        if (next == HEADER) header.requestFocus()
        else if (next != null && next != tag) nav.go(next)
        true
    }
}

@Composable
internal fun Option(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    selected: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    TvTarget(onClick, modifier, selected) {
        Row(Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(if (subtitle == null) 22.dp else 30.dp),
                tint = if (danger) Negative else accent())
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f, fill = false)) {
                Text(label, fontSize = if (subtitle == null) 15.sp else 17.sp,
                    color = if (danger) Negative else Snow, fontWeight = FontWeight.SemiBold)
                if (subtitle != null) Text(subtitle, color = Muted, fontSize = 13.sp)
            }
        }
    }
}

@Composable
internal fun ReturnLink(label: String, modifier: Modifier, back: () -> Unit) {
    Control(back, modifier, transparent = true) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text("Back to $label", color = Snow, fontSize = 14.sp)
        }
    }
}

internal val Reach.label get() = when (this) {
    Reach.ONLINE -> "Online"
    Reach.OFFLINE -> "Offline"
    Reach.CHECKING -> "Checking…"
    Reach.UNKNOWN -> "Unknown"
}
internal val Reach.color get() = when (this) {
    Reach.ONLINE -> Positive
    Reach.OFFLINE -> Negative
    else -> Muted
}
internal val Pairing.label get() = when (this) {
    Pairing.PAIRED -> "Paired"
    Pairing.UNPAIRED -> "Unpaired"
    Pairing.UNKNOWN -> "Check in Moonlight"
}

@Composable
internal fun PcCard(state: GamingState, modifier: Modifier, open: () -> Unit) {
    val host = state.library.host
    val compact = LocalDensity.current.fontScale > 1.2f
    val action = if (host == null) "Set up PC" else "PC connection"
    TvTarget(open, modifier) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.DesktopWindows, null, Modifier.size(32.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(host?.name ?: "No PC connected", fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (host != null) Text(state.reach.label, color = state.reach.color, fontSize = 13.sp)
                if (compact) Text(action, color = accent(), fontSize = 13.sp)
            }
            Spacer(Modifier.width(8.dp))
            if (!compact) Text(action, color = accent(), fontSize = 13.sp)
        }
    }
}

@Composable
internal fun DetailPanel(
    modifier: Modifier,
    scroll: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(15.dp)
    Column(
        modifier.background(Panel.copy(alpha = .9f), shape).border(1.dp, Line, shape)
            .verticalScroll(scroll).padding(horizontal = 17.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = content
    )
}

@Composable
internal fun Fact(label: String, value: String, color: Color = Snow) {
    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
        Text(label, Modifier.weight(.43f), fontSize = 13.sp, color = Muted)
        Text(value, Modifier.weight(.57f), fontSize = 13.sp, color = color)
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
}
