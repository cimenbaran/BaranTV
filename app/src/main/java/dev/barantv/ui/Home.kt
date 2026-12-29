package dev.barantv.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import dev.barantv.LauncherState
import dev.barantv.Sort
import dev.barantv.Toggle
import dev.barantv.TvApp
import dev.barantv.core.visibleApps

private const val ADD = "home.apps"

@Composable
internal fun HomeScreen(
    state: LauncherState,
    request: Int,
    active: Boolean,
    showApps: () -> Unit,
    manage: Manage
) {
    val header = LocalHeader.current
    val favorites = remember(state.apps, state.prefs) { visibleApps(state, Sort.FAVORITES) }
    val recent = remember(state.apps, state.prefs) {
        val apps = state.apps.associateBy(TvApp::id)
        if (Toggle.SHOW_RECENT in state.prefs) {
            state.prefs.recent.filterNot { it in state.prefs.hidden }.distinct().mapNotNull(apps::get)
        } else emptyList()
    }
    val top = favorites.map { "favorite.${it.id}" }
    val bottom = recent.map { "recent.${it.id}" }
    val nav = rememberNavigation(top.firstOrNull() ?: ADD)
    val restore = {
        val old = nav.current
        if (old.tag.startsWith("recent.") && bottom.isNotEmpty()) fallback(old, bottom, ADD)
        else fallback(old, top, ADD)
    }
    LaunchedEffect(request) { nav.go(restore()) }
    var awaitingCatalog by remember { mutableStateOf(state.loading && state.apps.isEmpty()) }
    LaunchedEffect(top, bottom, state.loading) {
        // When Open Apps leaves composition, Android can focus the first header tab
        // before the first asynchronously loaded favorite is placed.
        val initialDelivery = awaitingCatalog && !state.loading
        if (initialDelivery) awaitingCatalog = false
        if ((active || initialDelivery) && nav.current.tag != restore()) nav.go(restore())
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val available = maxHeight
        val hasRecent = recent.isNotEmpty()
        val compact = LocalDensity.current.fontScale > 1.15f || available < 395.dp
        val heroHeight = if (compact && hasRecent) available * .39f else available * .45f
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.height(heroHeight).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                Clock(hero = true)
            }
            Title("Favorites")
            Spacer(Modifier.height(6.dp))
            val laneHeight = (available * .23f).coerceIn(70.dp, 138.dp)
            if (favorites.isEmpty()) {
                Row(
                    Modifier.fillMaxWidth().height(laneHeight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvTarget(
                        onClick = showApps,
                        modifier = Modifier.destination(nav, ADD)
                            .arrows {
                                when (it) {
                                    Direction.UP -> header.requestFocus()
                                    Direction.DOWN -> bottom.firstOrNull()?.let(nav::go)
                                    else -> Unit
                                }
                                true
                            }.widthIn(min = 150.dp).heightIn(min = 54.dp)
                    ) {
                        Text("Open Apps", Modifier.padding(12.dp), color = Snow, fontSize = 16.sp)
                    }
                    Spacer(Modifier.width(19.dp))
                    Text(
                        when {
                            state.loading -> "Finding applications…"
                            state.error != null -> "Open Apps to retry loading your applications."
                            else -> "Hold OK on an app to add it to Favorites."
                        },
                        color = Muted, fontSize = 15.sp
                    )
                }
            } else {
                Lane(favorites, top, nav, Modifier.height(laneHeight), false, manage,
                    up = { header.requestFocus() },
                    down = { if (hasRecent) nav.go(bottom[it.coerceAtMost(bottom.lastIndex)]) })
            }
            if (hasRecent) {
                Spacer(Modifier.weight(1f))
                Title("Recently opened")
                Spacer(Modifier.height(5.dp))
                // Include vertical insets from the lane and the chip around a 14sp label.
                val minHeight = 24.dp + with(LocalDensity.current) { 19.sp.toDp() }
                val recentHeight = maxOf(minHeight, (available * .12f).coerceIn(46.dp, 74.dp))
                Lane(recent, bottom, nav, Modifier.height(recentHeight), true,
                    manage, up = { nav.go(top.getOrNull(it) ?: top.lastOrNull() ?: ADD) }, down = {})
            }
        }
    }
}

@Composable
private fun Lane(
    apps: List<TvApp>,
    tags: List<String>,
    nav: Navigation,
    modifier: Modifier,
    compact: Boolean,
    manage: Manage,
    up: (Int) -> Unit,
    down: (Int) -> Unit
) {
    val scroll = rememberLazyListState()
    RevealRow(scroll, tags.indexOf(nav.pending))
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val gap = 10.dp
        val density = LocalDensity.current
        val visible = when {
            maxWidth >= 840.dp && density.fontScale <= 1.3f -> 6
            maxWidth >= 680.dp && density.fontScale <= 1.6f -> 5
            else -> 4
        }
        val tileWidth = (maxWidth - gap * (visible - 1) - 12.dp) / visible
        // Recent chips share their width between art and a single line of scaled text.
        val width = if (compact) tileWidth * 1.16f else tileWidth
        LazyRow(
            state = scroll, modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(gap), contentPadding = PaddingValues(6.dp)
        ) {
            itemsIndexed(apps, key = { _, app -> app.id }) { index, app ->
                AppCard(app, Modifier.width(width).fillParentMaxHeight()
                    .destination(nav, tags[index], index).arrows {
                        when (it) {
                            Direction.UP -> up(index)
                            Direction.DOWN -> down(index)
                            else -> nav.go(tags[neighbor(index, apps.size, apps.size, it)])
                        }
                        true
                    }, manage, compact = compact)
            }
        }
    }
}
