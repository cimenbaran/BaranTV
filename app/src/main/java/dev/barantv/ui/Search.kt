package dev.barantv.ui

import android.view.KeyEvent as AndroidKey
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import dev.barantv.Event
import dev.barantv.LauncherState
import dev.barantv.Toggle
import dev.barantv.TvApp
import dev.barantv.core.SearchIndex

private const val FIELD = "query"
private const val CLEAR = "clear"
private const val FIRST = "key.q"
private val inputSaver = listSaver<Edit, Any>(
    save = { listOf(it.text, it.caret) },
    restore = { Edit(it[0] as String, it[1] as Int) }
)

@Composable
internal fun SearchScreen(state: LauncherState, request: Int, active: Boolean, manage: Manage) {
    val launcher = LocalLauncher.current
    val largeText = LocalDensity.current.fontScale > 1.25f
    val nav = rememberNavigation(FIRST)
    var edit by rememberSaveable(stateSaver = inputSaver) { mutableStateOf(Edit()) }
    var shift by rememberSaveable { mutableStateOf(false) }
    var numberMode by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    val index = remember(state.apps, LocalConfiguration.current.locales) { SearchIndex(state.apps) }
    val matches = remember(index, state.prefs.hidden, edit.text) { index.find(edit.text, state.prefs.hidden) }
    val history = if (Toggle.SEARCH_HISTORY in state.prefs) state.prefs.searches else emptyList()
    val results = remember(matches) { matches.map { "search.${it.id}" } }
    val suggestions = remember(history) { history.map { "history.$it" } }
    val origin = nav.current
    fun restore() = when {
        origin.tag.startsWith("search.") -> fallback(origin, results, FIRST)
        origin.tag.startsWith("history.") -> fallback(origin, suggestions, FIRST)
        origin.tag == CLEAR && edit.text.isEmpty() -> FIRST
        else -> origin.tag
    }
    LaunchedEffect(request) { nav.go(restore()) }
    LaunchedEffect(results, suggestions, edit.text) {
        if (active && restore() != origin.tag) nav.go(restore())
    }

    fun accept() {
        if (edit.text.isNotBlank()) launcher.send(Event.Submit(edit.text))
        editing = false
        nav.go(results.firstOrNull() ?: FIRST)
    }
    fun clear() {
        edit = Edit()
        editing = false
        nav.go(FIRST)
    }
    fun keyPress(key: String) {
        editing = false
        when (key) {
            "Backspace" -> edit = edit.backspace()
            "Space" -> edit = edit.insert(" ")
            "Symbols" -> {
                numberMode = !numberMode
                shift = false
            }
            "Shift" -> if (numberMode) numberMode = false else shift = !shift
            "Left", "Right" -> edit = edit.move(key == "Left")
            else -> {
                edit = edit.insert(keyLabel(key, numberMode, shift))
                shift = false
            }
        }
    }
    BackHandler(enabled = editing && active) {
        editing = false
        nav.go(FIRST)
    }
    Column(
        Modifier.fillMaxSize().onPreviewKeyEvent {
            val key = it.nativeKeyEvent
            if (key.action != AndroidKey.ACTION_DOWN || key.isCtrlPressed || key.isMetaPressed) {
                return@onPreviewKeyEvent false
            }
            when (key.keyCode) {
                AndroidKey.KEYCODE_DEL -> edit = edit.backspace()
                AndroidKey.KEYCODE_FORWARD_DEL -> edit = edit.delete()
                AndroidKey.KEYCODE_ENTER, AndroidKey.KEYCODE_NUMPAD_ENTER -> {
                    if (nav.current.tag != FIELD) return@onPreviewKeyEvent false
                    if (key.repeatCount == 0) accept()
                    return@onPreviewKeyEvent true
                }
                else -> {
                    val char = key.unicodeChar
                    if (char < 32 || !Character.isValidCodePoint(char) ||
                        Character.isISOControl(char)) return@onPreviewKeyEvent false
                    edit = edit.insert(String(Character.toChars(char)))
                }
            }
            editing = true
            nav.go(FIELD)
            true
        }
    ) {
        if (!largeText) Spacer(Modifier.height(10.dp))
        PageHeading("Search", "Find and open your applications")
        Spacer(Modifier.height(if (largeText) 9.dp else 19.dp))
        SearchField(nav, edit, editing, { editing = false }, { edit = edit.move(it) }, ::accept, ::clear)
        Spacer(Modifier.height(if (largeText) 12.dp else 28.dp))
        Row(
            Modifier.fillMaxWidth().weight(1f).padding(bottom = if (largeText) 0.dp else 18.dp),
            horizontalArrangement = Arrangement.spacedBy(21.dp)
        ) {
            Keyboard(
                Modifier.weight(1.04f), nav, numberMode, shift, ::keyPress,
                onRight = { row ->
                    val historyFirst = row >= 2 && suggestions.isNotEmpty()
                    val entry = if (historyFirst) suggestions.first()
                    else results.firstOrNull() ?: suggestions.firstOrNull()
                    nav.go(entry ?: if (edit.text.isEmpty()) FIELD else CLEAR)
                }
            )
            ResultPane(
                Modifier.weight(1f), nav, state, edit.text, matches, results, history,
                suggestions, manage
            ) {
                edit = Edit(it)
                launcher.send(Event.Submit(it))
                nav.go(FIRST)
            }
        }
    }
}

@Composable
private fun SearchField(
    nav: Navigation, edit: Edit, editing: Boolean, exitEdit: () -> Unit,
    move: (Boolean) -> Unit, accept: () -> Unit, clear: () -> Unit
) {
    val header = LocalHeader.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp)
            .background(Panel, RoundedCornerShape(12.dp)).border(1.dp, Line, RoundedCornerShape(12.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Cursor input never creates an Android IME, avoiding a second overlapping keyboard.
        Control(
            onClick = accept, transparent = true,
            modifier = Modifier.weight(1f).destination(nav, FIELD).arrows {
                when (it) {
                    Direction.UP -> {
                        exitEdit()
                        header.requestFocus()
                    }
                    Direction.DOWN -> {
                        exitEdit()
                        nav.go(FIRST)
                    }
                    Direction.LEFT, Direction.RIGHT -> if (editing) move(it == Direction.LEFT)
                        else if (it == Direction.RIGHT && edit.text.isNotEmpty()) nav.go(CLEAR)
                }
                true
            }
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Search, null, Modifier.size(26.dp), tint = Muted)
                Spacer(Modifier.width(14.dp))
                val before = edit.text.substring(0, edit.caret)
                val after = edit.text.substring(edit.caret)
                Text(before.takeLast(26), color = Snow, fontSize = 21.sp, maxLines = 1)
                Box(Modifier.size(2.dp, 24.dp).background(accent()))
                Text(
                    if (edit.text.isEmpty()) " Search apps" else after,
                    color = if (edit.text.isEmpty()) Muted else Snow, fontSize = 21.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (edit.text.isNotEmpty()) {
            TvTarget(clear, Modifier.padding(end = 9.dp).size(38.dp).destination(nav, CLEAR).arrows {
                when (it) {
                    Direction.UP -> header.requestFocus()
                    Direction.LEFT -> nav.go(FIELD)
                    Direction.DOWN -> nav.go("key.p")
                    else -> Unit
                }
                true
            }) {
                Icon(Icons.Outlined.Close, "Clear search", Modifier.size(20.dp), tint = Snow)
            }
        }
    }
}

@Composable
private fun Keyboard(
    modifier: Modifier, nav: Navigation, numbers: Boolean, shift: Boolean,
    onPress: (String) -> Unit, onRight: (Int) -> Unit
) {
    val largeText = LocalDensity.current.fontScale > 1.25f
    Column(
        modifier.fillMaxHeight().background(Ink.copy(.84f), RoundedCornerShape(14.dp))
            .border(1.dp, Line, RoundedCornerShape(14.dp)).padding(horizontal = 11.dp, vertical = if (largeText) 6.dp else 15.dp),
        verticalArrangement = Arrangement.spacedBy(if (largeText) 5.dp else 9.dp)
    ) {
        keys.forEachIndexed { y, row ->
            Row(
                Modifier.fillMaxWidth().weight(1f).padding(horizontal = if (y == 1) 13.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEachIndexed { x, key ->
                    val label = keyLabel(key, numbers, shift)
                    val size = when (key) {
                        "Space" -> 5f
                        "Symbols", "Backspace", "Shift" -> 1.45f
                        else -> 1f
                    }
                    Control(
                        onClick = { onPress(key) },
                        modifier = Modifier.weight(size).fillMaxHeight().destination(nav, "key.$key").arrows {
                            when (it) {
                                Direction.LEFT -> if (x > 0) nav.go("key.${row[x - 1]}")
                                Direction.RIGHT -> if (x == row.lastIndex) onRight(y)
                                    else nav.go("key.${row[x + 1]}")
                                Direction.UP, Direction.DOWN -> {
                                    val dest = y + if (it == Direction.UP) -1 else 1
                                    if (dest < 0) nav.go(FIELD)
                                    else if (dest in keys.indices) {
                                        nav.go("key.${keys[dest][keyboardColumn(y, x, dest)]}")
                                    }
                                }
                            }
                            true
                        },
                        selected = key == "Shift" && shift, radius = 6.dp
                    ) {
                        val icon = when (label) {
                            "Shift" -> Icons.Outlined.KeyboardCapslock
                            "Backspace" -> Icons.AutoMirrored.Outlined.Backspace
                            "Left" -> Icons.Outlined.ChevronLeft
                            "Right" -> Icons.Outlined.ChevronRight
                            else -> null
                        }
                        if (icon != null) Icon(icon, label, Modifier.size(21.dp), tint = Snow)
                        else Text(label, fontSize = when {
                            label.length > 1 && largeText -> 11.sp
                            label.length > 1 -> 14.sp
                            largeText -> 15.sp
                            else -> 18.sp
                        },
                            fontWeight = FontWeight.Medium, color = Snow, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultPane(
    modifier: Modifier,
    nav: Navigation,
    state: LauncherState,
    text: String,
    matches: List<TvApp>,
    results: List<String>,
    history: List<String>,
    suggestions: List<String>,
    manage: Manage,
    recall: (String) -> Unit
) {
    val columns = if (LocalDensity.current.fontScale > 1.25f) 1 else 2
    Column(modifier.fillMaxHeight()) {
        Title("Search results (${matches.size})")
        Spacer(Modifier.height(7.dp))
        if (matches.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                Text(
                    when {
                        state.loading -> "Finding applications…"
                        state.error != null -> state.error
                        text.isBlank() -> "Type an app name to search"
                        else -> "No applications found"
                    }, color = Muted, fontSize = 15.sp
                )
            }
        } else {
            val scroll = rememberLazyGridState()
            RevealGrid(scroll, results.indexOf(nav.pending), columns)
            LazyVerticalGrid(
                GridCells.Fixed(columns), Modifier.weight(1f), state = scroll,
                contentPadding = PaddingValues(6.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(matches, key = { _, app -> app.id }) { i, app ->
                    AppCard(
                        app,
                        Modifier.height(70.dp).destination(nav, results[i], i)
                            .arrows {
                                val next = neighbor(i, results.size, columns, it)
                                when {
                                    it == Direction.UP && i < columns -> nav.go(CLEAR)
                                    it == Direction.LEFT && i % columns == 0 -> nav.go("key.p")
                                    it == Direction.DOWN && next == i && suggestions.isNotEmpty() ->
                                        nav.go(suggestions.first())
                                    else -> nav.go(results[next])
                                }
                                true
                            },
                        manage, compact = true, query = text
                    )
                }
            }
        }
        if (history.isNotEmpty()) {
            Spacer(Modifier.height(9.dp))
            Title("Recent searches")
            val scroll = rememberLazyGridState()
            RevealGrid(scroll, suggestions.indexOf(nav.pending), columns)
            LazyVerticalGrid(
                GridCells.Fixed(columns), Modifier.weight(.74f), state = scroll,
                contentPadding = PaddingValues(6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(history, key = { _, query -> query }) { i, query ->
                    TvTarget(
                        { recall(query) },
                        Modifier.heightIn(min = 44.dp).destination(nav, suggestions[i], i)
                            .arrows {
                                when {
                                    it == Direction.LEFT && i % columns == 0 -> nav.go("key.Right")
                                    it == Direction.UP && i < columns -> nav.go(results.lastOrNull() ?: FIELD)
                                    else -> nav.go(suggestions[neighbor(i, history.size, columns, it)])
                                }
                                true
                            }
                    ) {
                        Row(
                            Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(query, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                fontSize = 14.sp, color = Snow)
                            Icon(Icons.Outlined.History, null, Modifier.size(17.dp), tint = Muted)
                        }
                    }
                }
            }
        }
    }
}
