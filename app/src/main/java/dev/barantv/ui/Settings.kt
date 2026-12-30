package dev.barantv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import dev.barantv.*
import dev.barantv.R
import dev.barantv.core.HomeRouting
import androidx.lifecycle.compose.LifecycleResumeEffect
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import dev.barantv.core.HomeRedirectService

private enum class Section(val label: String, val symbol: ImageVector) {
    APPEARANCE("Appearance", Icons.Outlined.Brush),
    HOME("Home screen", Icons.Outlined.Home),
    APPS("Applications", Icons.Outlined.GridView),
    SEARCH("Search", Icons.Outlined.Search),
    ACCESS("Accessibility", Icons.Outlined.AccessibilityNew),
    SYSTEM("System & recovery", Icons.Outlined.Sync)
}

private enum class Directory(val title: String) {
    ALL("Manage applications"), HIDDEN("Hidden apps"), FAVORITES("Manage favorites")
}

private enum class Editor(val title: String, val options: List<String>, val toggle: Toggle?) {
    THEME("Theme", listOf("Cinematic Ambient", "Pure Dark"), Toggle.PURE_DARK),
    WALLPAPER("Wallpaper", listOf("Solid dark", "Ambient mountains"), Toggle.WALLPAPER),
    ACCENT("Accent color", Accent.entries.map { it.name.lowercase().replaceFirstChar(Char::uppercase) }, null),
    CLOCK("Clock format", listOf("12-hour", "24-hour"), Toggle.CLOCK_24);

    fun index(prefs: Prefs) = when {
        toggle == null -> prefs.accent.ordinal
        toggle in prefs -> 1
        else -> 0
    }
}

private class Setting(
    val label: String,
    val help: String,
    val icon: ImageVector,
    val editor: Editor? = null,
    val toggle: Toggle? = null,
    val activate: () -> Unit
)

@Composable
fun SettingsScreen(
    state: LauncherState, launcher: Launcher, returnRequest: Int, active: Boolean,
    onRecovery: () -> Unit, manage: (LauncherItem) -> Unit
) {
    val entry = remember { FocusRequester() }
    var category by rememberSaveable { mutableStateOf(Section.APPEARANCE) }
    var directory by rememberSaveable { mutableStateOf<Directory?>(null) }
    var detail by rememberSaveable { mutableStateOf(false) }
    var categoryIndex by rememberSaveable { mutableIntStateOf(0) }
    var rowIndex by rememberSaveable { mutableIntStateOf(0) }
    var editor by rememberSaveable { mutableStateOf<Editor?>(null) }
    var clearSearch by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val homeRouting = rememberHomeRoutingRow()
    var request by remember { mutableIntStateOf(0) }
    val header = LocalHeader.current
    val prefs = state.prefs
    fun enter(section: Section) {
        if (category != section) rowIndex = 0
        directory = null
        category = section
        detail = true
        request++
    }
    fun leave() {
        if (directory != null) directory = null else detail = false
        request++
    }
    fun browse(dir: Directory) {
        directory = dir
        request++
    }
    BackHandler(enabled = detail) { leave() }
    LaunchedEffect(request, returnRequest) {
        if (directory == null) {
            withFrameNanos { }
            entry.requestFocus()
        }
    }
    fun switch(key: Toggle, label: String, help: String, icon: ImageVector) =
        Setting(label, help, icon, toggle = key) { launcher.send(Event.SetToggle(key, key !in prefs)) }
    fun choice(option: Editor, help: String, icon: ImageVector) =
        Setting(option.title, help, icon, editor = option) { editor = option }
    val motion = switch(Toggle.REDUCE_MOTION, "Reduce motion", "Use static focus and skip transitions", Icons.Outlined.MotionPhotosOff)
    val rows = when (category) {
        Section.APPEARANCE -> listOf(
            choice(Editor.THEME, "Choose the overall look of BaranTV", Icons.Outlined.DarkMode),
            choice(Editor.WALLPAPER, "Set the Home screen background", Icons.Outlined.Wallpaper),
            choice(Editor.ACCENT, "Choose the highlight and focus color", Icons.Outlined.Palette),
            choice(Editor.CLOCK, "Set how time is displayed on your TV", Icons.Outlined.Schedule),
            switch(Toggle.FOCUS_ANIMATION, "Focus animation",
                when {
                    Toggle.REDUCE_MOTION in prefs -> "Paused by Reduce motion"
                    Toggle.HIGH_VISIBILITY in prefs -> "Paused by high visibility focus"
                    else -> "Scale the selected control"
                }, Icons.Outlined.CropFree),
            motion
        )
        Section.HOME -> listOf(
            switch(Toggle.SHOW_DATE, "Show date", "Display the date below the Home clock", Icons.Outlined.DateRange),
            switch(Toggle.SHOW_RECENT, "Recently opened", "Show apps opened through BaranTV", Icons.Outlined.History),
            Setting("Clear recent launches", "Remove all entries from Recently opened", Icons.Outlined.DeleteOutline) { clearSearch = false },
            Setting("Manage favorites", "Pin or reorder apps and HDMI inputs", Icons.Outlined.StarOutline) { browse(Directory.FAVORITES) }
        )
        Section.APPS -> listOf(
            Setting("Manage applications", "Open, hide or add apps to favorites", Icons.Outlined.Apps) { browse(Directory.ALL) },
            Setting("Hidden apps", "Review and unhide applications", Icons.Outlined.VisibilityOff) { browse(Directory.HIDDEN) },
            Setting("Refresh applications", "Scan for installed TV apps", Icons.Outlined.Refresh) { launcher.send(Event.Refresh) },
            Setting("Android app settings", "Open the system application manager", Icons.Outlined.Settings) {
                launcher.send(Event.Go(Destination.SYSTEM_APPS))
            }
        )
        Section.SEARCH -> listOf(
            switch(Toggle.SEARCH_HISTORY, "Recent searches", "Save completed searches on this TV", Icons.Outlined.History),
            Setting("Clear search history", "Delete all saved searches", Icons.Outlined.DeleteOutline) { clearSearch = true }
        )
        Section.ACCESS -> listOf(
            motion,
            switch(Toggle.HIGH_VISIBILITY, "High visibility focus", "Use a thicker static outline", Icons.Outlined.Contrast)
        )
        Section.SYSTEM -> listOfNotNull(
            Setting("Recovery & System", "Google TV, Android settings, app info and reset", Icons.Outlined.Sync, activate = onRecovery),
            homeRouting
        )
    }

    Column(Modifier.fillMaxSize()) {
        PageHeading("Settings", "Customize your BaranTV experience")
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().weight(1f)) {
            val categoryWidth = if (LocalDensity.current.fontScale > 1.6f) .32f else .287f
            Column(
                Modifier.fillMaxWidth(categoryWidth).fillMaxHeight().padding(top = 25.dp)
                    .verticalScroll(rememberScrollState()).padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Section.entries.forEachIndexed { i, section ->
                    TvTarget(
                        { enter(section) },
                        Modifier.fillMaxWidth().heightIn(min = 46.dp)
                            .then(if (!detail && i == categoryIndex) Modifier.focusRequester(entry) else Modifier)
                            .onFocusChanged { if (it.isFocused) { categoryIndex = i; detail = false } }
                            .arrows { arrow ->
                                when (arrow) {
                                    Direction.LEFT -> true
                                    Direction.RIGHT -> { enter(section); true }
                                    Direction.UP -> if (i == 0) { header.requestFocus(); true } else false
                                    Direction.DOWN -> i == Section.entries.lastIndex
                                }
                            },
                        selected = section == category
                    ) {
                        Row(Modifier.padding(horizontal = 13.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(section.symbol, null, Modifier.size(21.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(section.label, Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(19.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Box(Modifier.width(1.dp).fillMaxHeight().background(Line))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                val folder = directory
                Title(folder?.title ?: category.label, modifier = Modifier.padding(start = 9.dp))
                if (folder != null) {
                    key(folder) { AppDirectory(state, folder, returnRequest, active, manage, ::leave) }
                } else {
                    key(category) {
                        Column(
                            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rows.forEachIndexed { i, row ->
                                SettingRow(row, prefs, Modifier
                                    .then(if (detail && rowIndex == i) Modifier.focusRequester(entry) else Modifier)
                                    .onFocusChanged { if (it.isFocused) { rowIndex = i; detail = true } }
                                    .arrows { arrow ->
                                        when (arrow) {
                                            Direction.LEFT -> { leave(); true }
                                            Direction.RIGHT -> true
                                            Direction.UP -> if (i == 0) { header.requestFocus(); true } else false
                                            Direction.DOWN -> i == rows.lastIndex
                                        }
                                    }
                                )
                            }
                            if (category == Section.SYSTEM) {
                                Spacer(Modifier.height(12.dp))
                                Title("About BaranTV")
                                Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${BuildConfig.BUILD_TYPE}",
                                    color = Muted, fontSize = 14.sp)
                                Text("Android ${android.os.Build.VERSION.RELEASE} · ${android.os.Build.MODEL}",
                                    color = Muted, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }
    }
    editor?.let { option ->
        ChoiceDialog(option, prefs, { editor = null }) { index ->
            launcher.send(option.toggle?.let { Event.SetToggle(it, index == 1) }
                ?: Event.SetAccent(Accent.entries[index]))
            editor = null
        }
    }
    clearSearch?.let { search ->
        ConfirmAction(
            if (search) "Clear search history?" else "Clear recent launches?",
            if (search) "Remove every saved search from BaranTV on this TV?"
            else "Remove all recently opened entries from BaranTV? Your favorites will stay in place.",
            "Clear", { clearSearch = null }
        ) {
            launcher.send(if (search) Event.ClearSearches else Event.ClearRecent)
            clearSearch = null
        }
    }
}

@Composable
private fun rememberHomeRoutingRow(): Setting? {
    val context = LocalContext.current
    val available = remember(context) {
        try {
            context.packageManager.getServiceInfo(
                ComponentName(context, HomeRedirectService::class.java), 0
            ).enabled
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }
    if (!available) return null
    val connected by HomeRouting.connected.collectAsState()
    var paused by remember { mutableStateOf(HomeRouting.paused(context)) }
    var selected by remember { mutableStateOf(HomeRouting.selected(context)) }
    var confirm by remember { mutableStateOf(false) }
    var unavailable by remember { mutableStateOf(false) }
    LifecycleResumeEffect(context) {
        selected = HomeRouting.selected(context)
        paused = HomeRouting.paused(context)
        onPauseOrDispose { }
    }
    val openSettings = !selected || !connected
    val description = when {
        unavailable -> "Open Android Settings manually → Accessibility → BaranTV Home"
        !selected -> "Select BaranTV in Android Home settings first"
        !connected -> "Off · Requires the BaranTV Home accessibility service"
        paused -> "Paused · Press OK to resume"
        else -> "On · Press OK to pause"
    }
    if (confirm) {
        ConfirmAction(
            "Home routing",
            when {
                !selected -> "Select BaranTV in Android Home settings. Google TV stays installed."
                !connected -> "Enable BaranTV Home in Android Accessibility to return when Google TV Home opens. Only the Google TV window type is checked. No screen content or keys are read. You can turn it off in Android Accessibility."
                paused -> "Return to BaranTV when Google TV Home opens, including after startup. You can pause here or open Stock Launcher in Recovery."
                else -> "Let Google TV Home open normally. You can resume here or turn off BaranTV Home in Android Accessibility."
            },
            when {
                openSettings -> "Open settings"
                paused -> "Resume"
                else -> "Pause"
            }, { confirm = false }
        ) {
            confirm = false
            if (openSettings) {
                val intent = Intent(if (!selected) Settings.ACTION_HOME_SETTINGS else Settings.ACTION_ACCESSIBILITY_SETTINGS)
                try {
                    context.startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    unavailable = true
                } catch (_: SecurityException) {
                    unavailable = true
                }
            } else {
                paused = !paused
                HomeRouting.pause(context, paused)
            }
        }
    }
    return Setting("Home routing", description, Icons.Outlined.Home) { confirm = true }
}

@Composable
private fun SettingRow(item: Setting, prefs: Prefs, modifier: Modifier) {
    val option = item.editor
    val on = item.toggle?.let { it in prefs }
    val value = when {
        option != null -> option.options[option.index(prefs)]
        on == true -> "On"
        on == false -> "Off"
        else -> ""
    }
    TvTarget(item.activate, modifier.fillMaxWidth().heightIn(min = 49.dp)
        .semantics { if (value.isNotEmpty()) stateDescription = value }) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(item.icon, null, Modifier.size(23.dp))
            Spacer(Modifier.width(15.dp))
            Column(Modifier.weight(1f)) {
                Text(item.label, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Snow)
                Text(item.help, fontSize = 12.sp, color = Muted)
            }
            Spacer(Modifier.width(8.dp))
            when {
                on != null -> {
                    Box(Modifier.size(38.dp, 21.dp).background(if (on) accent() else Line, CircleShape)
                        .padding(2.dp), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
                        Box(Modifier.size(17.dp).background(Color.White, CircleShape))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(value, Modifier.widthIn(min = 25.dp), fontSize = 13.sp)
                }
                option == Editor.ACCENT -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Accent.entries.forEach { color ->
                        val border = if (prefs.accent == color) Modifier.border(2.dp, color.tint(), CircleShape) else Modifier
                        Box(Modifier.size(25.dp).then(border).padding(4.dp).background(color.tint(), CircleShape))
                    }
                }
                option == Editor.WALLPAPER -> {
                    if (Toggle.WALLPAPER in prefs) {
                        Image(painterResource(R.drawable.ambient_preview), null,
                            Modifier.size(139.dp, 32.dp).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop)
                    } else Text(value, color = Muted, fontSize = 13.sp)
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null)
                }
                option != null -> Row(Modifier.background(Line, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(value, fontSize = 13.sp)
                    Spacer(Modifier.width(10.dp))
                    Icon(Icons.Outlined.KeyboardArrowDown, null, Modifier.size(18.dp))
                }
                else -> Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null)
            }
        }
    }
}

@Composable
private fun ChoiceDialog(option: Editor, prefs: Prefs, cancel: () -> Unit, select: (Int) -> Unit) {
    val current = remember { FocusRequester() }
    Dialog(onDismissRequest = cancel) {
        Column(Modifier.width(350.dp).background(Ink, RoundedCornerShape(16.dp))
            .border(1.dp, Line, RoundedCornerShape(16.dp)).verticalScroll(rememberScrollState())
            .padding(20.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Title(option.title)
            option.options.forEachIndexed { i, name ->
                val chosen = i == option.index(prefs)
                TvTarget({ select(i) }, Modifier.fillMaxWidth().heightIn(min = 44.dp)
                    .then(if (chosen) Modifier.focusRequester(current) else Modifier), selected = chosen) {
                    Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (option == Editor.ACCENT) {
                            Box(Modifier.size(20.dp).background(Accent.entries[i].tint(), CircleShape))
                            Spacer(Modifier.width(12.dp))
                        }
                        Text(name, Modifier.weight(1f), fontSize = 15.sp)
                        if (chosen) Icon(Icons.Outlined.Check, "Selected", tint = accent())
                    }
                }
            }
        }
        LaunchedEffect(Unit) { current.requestFocus() }
    }
}

@Composable
private fun AppDirectory(
    state: LauncherState, folder: Directory, returnRequest: Int, active: Boolean,
    manage: (LauncherItem) -> Unit, leave: () -> Unit
) {
    val list = rememberLazyListState()
    val header = LocalHeader.current
    val apps = remember(state.apps, state.inputs, state.prefs.hidden, state.prefs.favorites, folder) {
        val hidden = folder == Directory.HIDDEN
        val visible = state.apps.filter { (it.id in state.prefs.hidden) == hidden }
        if (folder != Directory.FAVORITES) visible else {
            val pins = state.prefs.favorites.toSet()
            state.favoriteItems() + (state.inputs + visible).filterNot { it.id in pins }
        }
    }
    if (apps.isEmpty()) {
        val entry = remember { FocusRequester() }
        LaunchedEffect(returnRequest) {
            withFrameNanos { }
            entry.requestFocus()
        }
        TvTarget(leave, Modifier.fillMaxWidth().padding(12.dp).heightIn(min = 56.dp).focusRequester(entry)) {
            Text(if (folder == Directory.HIDDEN) "No hidden apps · Go back" else "No applications · Go back")
        }
        return
    }
    val nav = rememberNavigation(apps.first().id)
    val ids = apps.map { it.id }
    val target = fallback(nav.current, ids, ids.first())
    RevealRow(list, ids.indexOf(nav.pending ?: target))
    LaunchedEffect(returnRequest) { nav.go(target) }
    LaunchedEffect(ids, active) {
        if (active && (nav.current.tag !in ids || (nav.pending != null && nav.pending !in ids))) {
            nav.go(target)
        }
    }
    LazyColumn(state = list, contentPadding = PaddingValues(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        itemsIndexed(apps, key = { _, app -> app.id }) { index, app ->
            TvTarget({ manage(app) }, Modifier.fillMaxWidth().heightIn(min = 46.dp)
                .destination(nav, app.id, index).arrows { direction ->
                    when (direction) {
                        Direction.LEFT -> leave()
                        Direction.RIGHT -> manage(app)
                        Direction.UP -> if (index == 0) header.requestFocus() else nav.go(ids[index - 1])
                        Direction.DOWN -> ids.getOrNull(index + 1)?.let(nav::go)
                    }
                    true
                }
            ) {
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(app.label, Modifier.weight(1f), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (app.id in state.prefs.favorites) Icon(Icons.Outlined.Star, "Favorite", tint = accent())
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null)
                }
            }
        }
    }
}
