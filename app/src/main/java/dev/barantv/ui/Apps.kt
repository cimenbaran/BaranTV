package dev.barantv.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import dev.barantv.Event
import dev.barantv.LauncherState
import dev.barantv.Sort
import dev.barantv.core.visibleApps

private const val EMPTY = "apps.empty"

@Composable
internal fun AppsScreen(state: LauncherState, request: Int, active: Boolean, manage: Manage) {
    val launcher = LocalLauncher.current
    val header = LocalHeader.current
    val filters = remember(state.apps) {
        Sort.entries.filter { sort -> sort != Sort.INSTALLED || state.apps.any { it.installedAt != null } }
    }
    var preference by rememberSaveable { mutableStateOf(Sort.ALPHABETICAL) }
    val sort = preference.takeIf { it in filters } ?: Sort.ALPHABETICAL
    val apps = remember(state.apps, state.inputs, state.prefs, sort) {
        if (sort == Sort.FAVORITES) state.favoriteItems() else visibleApps(state, sort)
    }
    val tags = remember(apps) { apps.map { "app.${it.id}" } }
    val chips = filters.map { "filter.$it" }
    val nav = rememberNavigation(tags.firstOrNull() ?: EMPTY)
    var lastApp by rememberSaveable { mutableStateOf("") }
    var lastIndex by rememberSaveable { mutableIntStateOf(0) }
    // Remember the last app without recomposing the screen on every focus move.
    LaunchedEffect(nav) {
        snapshotFlow { nav.current }.collect { place ->
            if (place.tag.startsWith("app.")) {
                lastApp = place.tag
                lastIndex = place.index
            }
        }
    }
    fun gridEntry() = fallback(Place(lastApp, lastIndex), tags, EMPTY)
    fun restore(): String = when {
        nav.current.tag in chips -> nav.current.tag
        nav.current.tag.startsWith("filter.") -> "filter.$sort"
        else -> gridEntry()
    }
    LaunchedEffect(request) { nav.go(restore()) }
    LaunchedEffect(tags, chips) {
        if (active && nav.current.tag != restore()) nav.go(restore())
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(top = 19.dp, bottom = 22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Title("All apps", large = true, modifier = Modifier.weight(1f))
            filters.forEachIndexed { index, filter ->
                Spacer(Modifier.width(10.dp))
                Control(
                    onClick = { preference = filter },
                    modifier = Modifier.destination(nav, chips[index], index)
                        .arrows {
                            when (it) {
                                Direction.UP -> header.requestFocus()
                                Direction.DOWN -> nav.go(gridEntry())
                                else -> nav.go(chips[neighbor(index, chips.size, chips.size, it)])
                            }
                            true
                        },
                    selected = sort == filter, radius = 22.dp
                ) {
                    Row(
                        Modifier.padding(horizontal = 17.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (filter != Sort.ALPHABETICAL) {
                            val icon = if (filter == Sort.FAVORITES) Icons.Outlined.StarBorder else Icons.Outlined.Schedule
                            Icon(icon, null, Modifier.size(17.dp))
                            Spacer(Modifier.width(7.dp))
                        }
                        val label = when (filter) {
                            Sort.ALPHABETICAL -> "A–Z"
                            Sort.FAVORITES -> "Favorites"
                            Sort.INSTALLED -> "Recently installed"
                        }
                        Text(label, fontSize = 14.sp, color = if (sort == filter) accent() else Snow)
                    }
                }
            }
        }
        if (apps.isEmpty()) {
            val favorites = sort == Sort.FAVORITES
            Column(
                Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    when {
                        state.loading -> "Finding applications…"
                        state.error != null -> state.error
                        favorites -> "Hold OK on an app to add it to Favorites."
                        state.prefs.hidden.isNotEmpty() -> "Manage hidden apps in Settings → Applications."
                        else -> "No TV applications available"
                    }, color = Muted, fontSize = 17.sp
                )
                Spacer(Modifier.height(16.dp))
                TvTarget({
                    if (favorites) preference = Sort.ALPHABETICAL else launcher.send(Event.Refresh)
                }, Modifier.destination(nav, EMPTY).arrows {
                    if (it == Direction.UP) nav.go("filter.$sort")
                    true
                }) {
                    Text(if (favorites) "Show all apps" else "Refresh apps",
                        Modifier.padding(horizontal = 22.dp, vertical = 13.dp), fontSize = 15.sp)
                }
            }
        } else {
            val scroll = rememberLazyGridState()
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val scaledWidth = maxWidth / LocalDensity.current.fontScale
                val columns = if (scaledWidth >= 790.dp) 5 else if (scaledWidth >= 605.dp) 4 else 3
                val gap = 10.dp
                val rows = if (maxHeight < 335.dp || LocalDensity.current.fontScale > 1.2f) 3 else 4
                val cellHeight = ((maxHeight - 12.dp - gap * (rows - 1)) / rows).coerceAtLeast(72.dp)
                RevealGrid(scroll, tags, nav, columns)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns), modifier = Modifier.fillMaxSize(), state = scroll,
                    contentPadding = PaddingValues(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    itemsIndexed(apps, key = { _, app -> app.id }) { index, app ->
                        AppCard(
                            app, Modifier.fillMaxWidth().height(cellHeight)
                                .destination(nav, tags[index], index)
                                .arrows {
                                    if (it == Direction.UP && index < columns) nav.go("filter.$sort")
                                    else nav.go(tags[neighbor(index, apps.size, columns, it)])
                                    true
                                },
                            manage, markFavorite = true
                        )
                    }
                }
            }
        }
    }
}
