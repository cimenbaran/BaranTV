package dev.barantv.ui.gaming

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import dev.barantv.gaming.*
import dev.barantv.gaming.Target
import dev.barantv.ui.*

private const val PC = "gaming.pc"
private const val DESKTOP = "gaming.desktop"
private const val STEAM = "gaming.steam"
private const val SETTINGS = "gaming.settings"
private const val ADD = "gaming.add"
private const val CLEAR = "gaming.clear"

@Composable
internal fun GamingHub(
    state: GamingState,
    send: Send,
    request: Int,
    active: Boolean,
    pc: () -> Unit,
    settings: () -> Unit,
    details: (String) -> Unit
) {
    val library = state.library
    val games = library.games
    val recent = remember(library) { library.recent.mapNotNull(library::game).distinctBy(Game::id) }
    val covers = games.map { "game.${it.id}" } + ADD
    val requests = if (recent.isEmpty()) emptyList() else recent.map { "requests.${it.id}" } + CLEAR
    val shortcuts = listOf(DESKTOP, STEAM, SETTINGS)
    val nav = rememberNavigation(when {
        library.host == null -> PC
        games.isEmpty() -> DESKTOP
        else -> covers.first()
    })
    var editing by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    fun restore(): String {
        val last = nav.current
        return when {
            last.tag in shortcuts || last.tag == PC -> last.tag
            last.tag == CLEAR && requests.isEmpty() -> covers.first()
            last.tag in covers || last.tag in requests -> last.tag
            last.tag.startsWith("requests.") && recent.isNotEmpty() -> fallback(last, requests.dropLast(1), covers.first())
            else -> fallback(last, covers.dropLast(1), ADD)
        }
    }
    LaunchedEffect(request) { nav.go(restore()) }
    LaunchedEffect(covers, requests) {
        if (active && restore() != nav.current.tag) nav.go(restore())
    }
    val setup = library.host == null
    val large = LocalDensity.current.fontScale > 1.3f
    val action = when {
        setup -> "Set up a PC"
        large -> "Open Moonlight"
        else -> "Open Moonlight to choose"
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = if (large) 5.dp else 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(.61f)) { PageHeading("Gaming", "Play from your PC") }
            PcCard(state, Modifier.weight(.39f).heightIn(min = 61.dp)
                .position(nav, PC, down = DESKTOP), pc)
        }
        Spacer(Modifier.height(if (large) 9.dp else 17.dp))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            val quick = Modifier.heightIn(min = 65.dp).fillMaxHeight()
            Option("Desktop", Icons.Outlined.DesktopWindows,
                quick.weight(1f).position(nav, DESKTOP, up = PC, right = STEAM, down = covers.first()), action) {
                if (setup) pc() else send(GamingEvent.Open(Target.Desktop))
            }
            Option("Steam Big Picture", Icons.Outlined.SportsEsports,
                quick.weight(if (large) 1.31f else 1f).position(nav, STEAM, up = PC, left = DESKTOP, right = SETTINGS, down = covers.first()),
                action) {
                if (setup) pc() else send(GamingEvent.Open(Target.Steam))
            }
            Option("Streaming settings", Icons.Outlined.Tune,
                quick.weight(if (large) 1f else .84f).position(nav, SETTINGS, up = PC, left = STEAM, down = covers.first()),
                onClick = settings)
        }
        Spacer(Modifier.height(if (large) 8.dp else 18.dp))
        Title("Your games")
        Spacer(Modifier.height(6.dp))
        if (games.isEmpty()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Option("Add game", Icons.Outlined.Add, Modifier.widthIn(min = 160.dp).heightIn(min = 72.dp)
                    .position(nav, ADD, up = DESKTOP)) { editing = true }
                Spacer(Modifier.width(20.dp))
                Text("Build a local library of titles you can choose in Moonlight.",
                    color = Muted, fontSize = 15.sp)
            }
        } else {
            Covers(games, library.favorites, covers, nav, false, shortcuts, requests, details) { editing = true }
        }
        if (recent.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Title("Moonlight requests")
            Spacer(Modifier.height(5.dp))
            Covers(recent, library.favorites, requests, nav, true, covers, emptyList(), details) { clearing = true }
        }
    }
    if (editing) LibraryEditor(library, send, addingPc = false) { editing = false }
    if (clearing) ConfirmAction(
        "Clear Moonlight requests?", "Remove the game request history saved on this TV.", "Clear",
        cancel = { clearing = false }
    ) {
        clearing = false
        send(GamingEvent.ClearHistory)
    }
}

@Composable
private fun Covers(
    games: List<Game>, favorites: Set<String>, tags: List<String>, nav: Navigation, compact: Boolean,
    above: List<String>, below: List<String>, details: (String) -> Unit, action: () -> Unit
) {
    val row = rememberLazyListState()
    RevealRow(row, tags.indexOf(nav.pending))
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth / LocalDensity.current.fontScale > 760.dp
        val capacity = if (wide) 5 else 4
        val gap = 10.dp
        val cardWidth = (maxWidth - 12.dp - gap * (capacity - 1)) / capacity
        val cell = Modifier.width(if (compact) cardWidth * 1.1f else cardWidth)
            .height(if (compact) (if (wide) 44.dp else 62.dp) else (if (wide) 115.dp else 128.dp))
        LazyRow(
            Modifier.fillMaxWidth(), state = row, contentPadding = PaddingValues(6.dp),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            itemsIndexed(tags, key = { _, tag -> tag }) { i, tag ->
                val target = cell.position(
                    nav, tag, i,
                    left = tags.getOrNull(i - 1), right = tags.getOrNull(i + 1),
                    up = above[i.coerceAtMost(above.lastIndex)],
                    down = if (below.isEmpty()) null else below[i.coerceAtMost(below.lastIndex - 1)]
                )
                val game = games.getOrNull(i)
                if (game != null) {
                    GameTile(game, game.id in favorites, compact, target) { details(game.id) }
                } else if (compact) {
                    Option("Clear history", Icons.Outlined.DeleteOutline, target, onClick = action)
                } else Option("Add game", Icons.Outlined.Add, target, onClick = action)
            }
        }
    }
}

@Composable
private fun GameTile(game: Game, favorite: Boolean, compact: Boolean, modifier: Modifier, open: () -> Unit) {
    TvTarget(open, modifier) {
        val glyph = Icons.Outlined.SportsEsports
        if (compact) {
            Row(Modifier.fillMaxSize().padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(glyph, null, Modifier.size(24.dp), tint = accent())
                Spacer(Modifier.width(9.dp))
                Text(game.title, Modifier.weight(1f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (favorite) Icon(Icons.Filled.Star, "Favorite", Modifier.size(14.dp), tint = accent())
            }
        } else {
            // No catalog art is bundled. Use an original tonal treatment and the real title.
            val wash = Brush.linearGradient(listOf(accent().copy(alpha = .16f), Ink.copy(alpha = .52f)))
            Box(Modifier.matchParentSize().padding(4.dp).background(wash, RoundedCornerShape(7.dp)))
            Column(Modifier.fillMaxSize().padding(12.dp)) {
                Row(Modifier.fillMaxWidth().weight(1f)) {
                    Icon(glyph, null, Modifier.size(37.dp), tint = accent())
                    Spacer(Modifier.weight(1f))
                    if (favorite) Icon(Icons.Filled.Star, "Favorite", Modifier.size(19.dp), tint = accent())
                }
                Text(game.title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, color = Snow)
            }
        }
    }
}
