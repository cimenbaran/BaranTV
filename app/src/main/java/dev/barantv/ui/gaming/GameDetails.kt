package dev.barantv.ui.gaming

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import dev.barantv.gaming.*
import dev.barantv.gaming.Target
import dev.barantv.ui.*

private const val OPEN = "detail.open"
private const val FAVORITE = "detail.favorite"
private const val EDIT = "detail.edit"
private const val REMOVE = "detail.remove"
private const val PROFILES = "detail.settings"
private const val PC = "detail.pc"
private const val BACK = "detail.back"

@Composable
internal fun GameDetails(
    state: GamingState, send: Send, request: Int, game: Game?,
    pc: () -> Unit, settings: () -> Unit, back: () -> Unit
) {
    val nav = rememberNavigation(OPEN)
    LaunchedEffect(request, game?.id) {
        nav.go(if (game == null) BACK else nav.current.tag)
    }
    if (game == null) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            PageHeading("Game unavailable", "This title has been removed from your library.")
            Spacer(Modifier.height(15.dp))
            ReturnLink("games", Modifier.position(nav, BACK), back)
        }
        return
    }
    val library = state.library
    val favorite = game.id in library.favorites
    val bound = library.hosts.find { it.id == game.hostId }
    val selected = library.host
    var editing by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    val needsSetup = selected == null || bound != selected || state.reach == Reach.OFFLINE ||
        state.pairing == Pairing.UNPAIRED || state.client == Client.MISSING
    val assign = bound == null && library.hosts.isNotEmpty()
    val hint = when {
        assign -> "Edit this title and assign the PC that hosts it."
        selected == null -> "Add or select a trusted PC, then assign it to this title."
        bound != selected -> "Select ${bound?.name} in PC connection, or edit this game to change its PC."
        state.client == Client.MISSING -> "Get Moonlight Game Streaming from Google Play on this TV."
        state.reach == Reach.OFFLINE -> "The selected PC did not respond. Check the connection and retry."
        state.pairing == Pairing.UNPAIRED -> "Pair this PC in Moonlight before starting a session."
        else -> "Choose ${selected.name} and this game in Moonlight. Pair there if prompted."
    }
    val large = LocalDensity.current.fontScale > 1.2f
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = if (large) 10.dp else 23.dp)) {
        Title("Gaming  /  Your games")
        Spacer(Modifier.height(if (large) 14.dp else 31.dp))
        Text(
            game.title, fontSize = if (large) 34.sp else 46.sp, fontWeight = FontWeight.SemiBold,
            color = Snow, maxLines = 2, overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(12.dp))
        Text(hint, Modifier.fillMaxWidth(.84f), color = Snow, fontSize = 16.sp)
        Spacer(Modifier.height(if (large) 22.dp else 52.dp))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            val cell = Modifier.heightIn(min = 55.dp).fillMaxHeight()
            Option(
                when {
                    assign -> "Assign PC"
                    needsSetup -> "PC connection"
                    else -> "Open Moonlight"
                }, Icons.Outlined.PlayArrow,
                cell.weight(1.3f).position(nav, OPEN, right = FAVORITE, down = PROFILES)
            ) {
                when {
                    assign -> editing = true
                    needsSetup -> pc()
                    else -> send(GamingEvent.Open(Target.Entry(game.id)))
                }
            }
            Option(
                if (favorite) "Remove from favorites" else "Add to favorites",
                if (favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                cell.weight(1.58f).position(nav, FAVORITE, left = OPEN, right = EDIT, down = PROFILES),
                selected = favorite
            ) { send(GamingEvent.Favorite(game.id)) }
            Option("Edit game", Icons.Outlined.Edit,
                cell.weight(.96f).position(nav, EDIT, left = FAVORITE, right = REMOVE, down = PC)) {
                editing = true
            }
            Option("Remove", Icons.Outlined.DeleteOutline,
                cell.weight(if (large) 1.08f else .88f).position(nav, REMOVE, left = EDIT, down = PC)) { removing = true }
        }
        Spacer(Modifier.height(if (large) 14.dp else 34.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Option(
                "Streaming settings", Icons.Outlined.Tune,
                Modifier.weight(.6f).heightIn(min = 61.dp)
                    .position(nav, PROFILES, right = PC, up = OPEN, down = BACK),
                "Requested · ${library.requested.summary}", onClick = settings
            )
            Spacer(Modifier.width(32.dp))
            PcCard(state, Modifier.weight(.4f).heightIn(min = 61.dp)
                .position(nav, PC, left = PROFILES, up = EDIT, down = BACK), pc)
        }
        Spacer(Modifier.height(if (large) 12.dp else 28.dp))
        ReturnLink("games", Modifier.position(nav, BACK, up = PROFILES), back)
    }
    if (editing) LibraryEditor(library, send, game = game) { editing = false }
    if (removing) ConfirmAction(
        "Remove game?", "Remove ${game.title} from this TV’s catalog, favorites and request history. " +
            "The PC and Moonlight will stay unchanged.",
        "Remove", cancel = { removing = false }
    ) {
        removing = false
        send(GamingEvent.RemoveGame(game.id))
        back()
    }
}
