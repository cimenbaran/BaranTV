package dev.barantv.ui

import android.view.KeyEvent as AndroidKey
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalWindowInfo

internal enum class Direction { LEFT, RIGHT, UP, DOWN }

internal fun Modifier.arrows(move: (Direction) -> Boolean): Modifier = onPreviewKeyEvent {
    val native = it.nativeKeyEvent
    if (native.action != AndroidKey.ACTION_DOWN) return@onPreviewKeyEvent false
    when (native.keyCode) {
        AndroidKey.KEYCODE_DPAD_LEFT -> move(Direction.LEFT)
        AndroidKey.KEYCODE_DPAD_RIGHT -> move(Direction.RIGHT)
        AndroidKey.KEYCODE_DPAD_UP -> move(Direction.UP)
        AndroidKey.KEYCODE_DPAD_DOWN -> move(Direction.DOWN)
        else -> false
    }
}

// Save both a stable identity and an ordinal. The latter is only a deletion fallback.
internal data class Place(val tag: String, val index: Int = 0)

@Stable
internal class Navigation(initial: Place) {
    var current by mutableStateOf(initial)
        private set
    var pending by mutableStateOf<String?>(null)
        private set

    fun go(tag: String) {
        pending = tag
    }

    fun landed(place: Place) {
        current = place
        if (pending == place.tag) pending = null
    }
}

private val navigationSaver = listSaver<Navigation, Any>(
    save = { listOf(it.current.tag, it.current.index) },
    restore = { Navigation(Place(it[0] as String, it[1] as Int)) }
)

@Composable
internal fun rememberNavigation(initial: String) = rememberSaveable(saver = navigationSaver) {
    Navigation(Place(initial))
}

/**
 * Wait for the destination to be in composition. FocusRequester is owned by this
 * concrete node, so a removed or recycled cell never receives a stale request.
 */
@Composable
internal fun Modifier.destination(nav: Navigation, tag: String, index: Int = 0): Modifier {
    val target = remember(tag) { FocusRequester() }
    val requested by remember(nav, tag) { derivedStateOf { nav.pending == tag } }
    if (requested && LocalWindowInfo.current.isWindowFocused) {
        LaunchedEffect(tag) {
            withFrameNanos { }
            if (nav.pending == tag) {
                // A request to an already focused node has no focus change callback.
                if (target.requestFocus() && nav.pending == tag) nav.landed(Place(tag, index))
            }
        }
    }
    return testTag(tag).focusRequester(target).onFocusChanged {
        if (it.isFocused) nav.landed(Place(tag, index))
    }
}

@Composable
internal fun RevealRow(state: LazyListState, index: Int) {
    LaunchedEffect(state, index) {
        if (index < 0) return@LaunchedEffect
        val layout = state.layoutInfo
        // visibleItemsInfo includes edge slivers and padding. Count complete cells only.
        val full = layout.visibleItemsInfo.filter {
            it.offset >= 0 && it.offset + it.size <= layout.viewportEndOffset
        }
        if (full.none { it.index == index }) {
            val first = full.firstOrNull()?.index ?: state.firstVisibleItemIndex
            state.scrollToItem(scrollOrigin(index, first, full.size))
        }
    }
}

@Composable
internal fun RevealGrid(state: LazyGridState, index: Int, columns: Int) {
    LaunchedEffect(state, index, columns) {
        if (index < 0) return@LaunchedEffect
        val layout = state.layoutInfo
        val full = layout.visibleItemsInfo.filter {
            it.offset.y >= 0 && it.offset.y + it.size.height <= layout.viewportEndOffset
        }
        if (full.none { it.index == index }) {
            val first = (full.firstOrNull()?.index ?: state.firstVisibleItemIndex) / columns
            val rows = full.distinctBy { it.index / columns }.size
            state.scrollToItem(scrollOrigin(index / columns, first, rows) * columns)
        }
    }
}

internal fun scrollOrigin(target: Int, first: Int, complete: Int): Int = when {
    target < first || complete == 0 -> target
    else -> (target - complete + 1).coerceAtLeast(0)
}

/** Bound moves to the same row. In a partial final row use its last reachable cell. */
internal fun neighbor(index: Int, count: Int, columns: Int, direction: Direction): Int {
    require(index in 0 until count && columns > 0)
    return when (direction) {
        Direction.LEFT -> if (index % columns > 0) index - 1 else index
        Direction.RIGHT -> if (index % columns + 1 < columns && index + 1 < count) index + 1 else index
        Direction.UP -> if (index >= columns) index - columns else index
        Direction.DOWN -> if (index / columns == (count - 1) / columns) index
            else (index + columns).coerceAtMost(count - 1)
    }
}

internal fun fallback(place: Place, options: List<String>, empty: String): String {
    if (options.isEmpty()) return empty
    return if (place.tag in options) place.tag else options[place.index.coerceIn(options.indices)]
}
