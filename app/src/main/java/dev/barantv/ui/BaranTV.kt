package dev.barantv.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.tv.material3.darkColorScheme
import dev.barantv.*
import dev.barantv.R
import dev.barantv.gaming.Gaming
import dev.barantv.gaming.GamingEvent
import dev.barantv.ui.gaming.GamingScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private enum class Route(val title: String) {
    HOME("Home"), APPS("Apps"), GAMING("Gaming"), SEARCH("Search"), SETTINGS("Settings"), INPUTS("Inputs"), RECOVERY("Recovery")
}

internal typealias Manage = (item: LauncherItem, query: String?) -> Unit

@Composable
fun BaranTV(state: LauncherState, launcher: Launcher, gaming: Gaming) {
    var route by rememberSaveable { mutableStateOf(Route.HOME) }
    val holder = rememberSaveableStateHolder()
    var selectedApp by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    var request by remember(route) { mutableIntStateOf(0) }
    val entry = remember(route) { FocusRequester() }
    val header = remember(route) { FocusRequester() }
    var headerFocused by remember { mutableStateOf(false) }
    val go: (Route) -> Unit = {
        if (route == it) request++ else route = it
    }
    val manage: Manage = { app, text ->
        query = text
        selectedApp = app.id
    }
    val close: () -> Unit = {
        selectedApp = null
        query = null
        request++
    }
    BackHandler(enabled = route != Route.HOME && selectedApp == null) {
        go(if (route == Route.RECOVERY) Route.SETTINGS else Route.HOME)
    }
    val theme = state.prefs
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = theme.accent.tint(),
            onPrimary = Ink,
            background = Ink,
            onBackground = Snow,
            surface = Panel,
            onSurface = Snow
        )
    ) {
        CompositionLocalProvider(
            LocalContentColor provides Snow,
            LocalPrefs provides theme,
            LocalLauncher provides launcher,
            LocalHeader provides header
        ) {
            BoxWithConstraints(Modifier.fillMaxSize().background(Ink)) {
                Wallpaper(route)
                val horizontal = maxWidth * .036f
                val vertical = maxHeight * .035f
                Column(
                    Modifier.fillMaxSize().padding(horizontal = horizontal)
                        .padding(top = vertical * .6f, bottom = vertical)
                ) {
                    Header(
                        route, state.network, header, go,
                        onFocus = { headerFocused = it },
                        onDown = { request++ }
                    )
                    Spacer(Modifier.height(10.dp))
                    val active = !headerFocused && selectedApp == null
                    holder.SaveableStateProvider(route.name) {
                        when (route) {
                            Route.HOME -> HomeScreen(state, request, active, { go(Route.APPS) }, manage)
                            Route.APPS -> AppsScreen(state, request, active, manage)
                            Route.GAMING -> {
                                GamingRoute(gaming, state.network, request, active)
                            }
                            Route.SEARCH -> SearchScreen(state, request, active, manage)
                            Route.SETTINGS -> SettingsScreen(
                                state, launcher, request, active, { go(Route.RECOVERY) }, { manage(it, null) }
                            )
                            Route.INPUTS -> InputsScreen(state, request, active, manage)
                            Route.RECOVERY -> RecoveryScreen(
                                state, launcher, entry, { go(Route.SETTINGS) },
                                {
                                    Route.entries.forEach { holder.removeState(it.name) }
                                    go(Route.HOME)
                                }
                            )
                        }
                    }
                }
                if (route == Route.RECOVERY) {
                    LaunchedEffect(route, request) {
                        withFrameNanos { }
                        if (selectedApp == null) entry.requestFocus()
                    }
                }
                Feedback(state, Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp))
                if (selectedApp != null) {
                    val app = state.findItem(selectedApp)
                    if (app != null) Management(app, state, query, close)
                    else if (!state.loading) LaunchedEffect(selectedApp) { close() }
                }
            }
        }
    }
}

@Composable
private fun GamingRoute(gaming: Gaming, network: Network, request: Int, active: Boolean) {
    val state by gaming.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(gaming, network) {
        gaming.send(GamingEvent.Refresh)
        onPauseOrDispose { gaming.send(GamingEvent.Leave) }
    }
    Box(Modifier.fillMaxSize()) {
        GamingScreen(state, gaming::send, request, active)
        val text = state.message
        if (text != null && !state.launch.visible) {
            LaunchedEffect(text) {
                delay(4800)
                gaming.send(GamingEvent.Dismiss)
            }
            Text(
                text,
                Modifier.align(Alignment.BottomCenter).padding(10.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .background(Panel, RoundedCornerShape(12.dp)).padding(12.dp),
                color = Snow, fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun Wallpaper(route: Route) {
    if (Toggle.WALLPAPER !in LocalPrefs.current) return
    val resources = LocalContext.current.resources
    val wallpaper by produceState<ImageBitmap?>(null, resources) {
        value = withContext(Dispatchers.IO) {
            try {
                BitmapFactory.decodeResource(resources, R.drawable.ambient_mountains)?.asImageBitmap()
            } catch (_: Resources.NotFoundException) {
                null
            }
        }
    }
    val image = wallpaper ?: return
    Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    val pure = Toggle.PURE_DARK in LocalPrefs.current
    val home = route == Route.HOME
    val scrim = remember(pure, home) {
        val tone = if (pure) Color.Black else Ink
        Brush.verticalGradient(
            0f to tone.copy(alpha = if (pure) .62f else .21f),
            .28f to tone.copy(alpha = if (pure) .51f else if (home) .06f else .18f),
            .62f to tone.copy(alpha = if (home && !pure) .23f else .77f),
            1f to tone.copy(alpha = .96f)
        )
    }
    Box(Modifier.fillMaxSize().background(scrim))
}

@Composable
private fun Header(
    route: Route,
    network: Network,
    header: FocusRequester,
    go: (Route) -> Unit,
    onFocus: (Boolean) -> Unit,
    onDown: () -> Unit
) {
    val selected = if (route == Route.RECOVERY) Route.SETTINGS else route
    val options = remember { Route.entries.filterNot { it == Route.RECOVERY } }
    val requesters = remember { options.associateWith { FocusRequester() } }
    val density = LocalDensity.current
    val logicalWidth = LocalWindowInfo.current.containerSize.width / density.density
    val roomy = logicalWidth / density.fontScale >= 946
    val iconsOnly = logicalWidth / density.fontScale < 670
    Row(Modifier.fillMaxWidth().heightIn(min = 42.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(
            painterResource(R.drawable.barantv_logo), "BaranTV",
            Modifier.width(if (roomy) 112.dp else 88.dp).aspectRatio(3f)
        )
        Spacer(Modifier.width(if (roomy) 19.dp else 8.dp))
        options.forEachIndexed { index, tab ->
            val active = tab == selected
            val icon = when (tab) {
                Route.HOME -> Icons.Outlined.Home
                Route.APPS -> Icons.Outlined.GridView
                Route.GAMING -> Icons.Outlined.SportsEsports
                Route.SEARCH -> Icons.Outlined.Search
                Route.INPUTS -> Icons.Outlined.SettingsInputHdmi
                else -> Icons.Outlined.Settings
            }
            Control(
                onClick = { go(tab) },
                modifier = Modifier.testTag("nav.${tab.title}")
                    .focusRequester(requesters.getValue(tab))
                    .then(if (active) Modifier.focusRequester(header) else Modifier)
                    .onFocusChanged { onFocus(it.isFocused) }
                    .arrows { direction ->
                        when (direction) {
                            Direction.UP -> Unit
                            Direction.DOWN -> onDown()
                            Direction.LEFT, Direction.RIGHT -> {
                                val next = index + if (direction == Direction.LEFT) -1 else 1
                                options.getOrNull(next)?.let { requesters.getValue(it).requestFocus() }
                            }
                        }
                        true
                    }.heightIn(min = 38.dp),
                selected = active,
                transparent = true
            ) {
                Row(
                    Modifier.padding(horizontal = if (roomy) 9.dp else 7.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (roomy || iconsOnly) {
                        Icon(icon, if (iconsOnly) tab.title else null, Modifier.size(if (iconsOnly) 23.dp else 18.dp))
                        if (roomy) Spacer(Modifier.width(6.dp))
                    }
                    if (!iconsOnly) Text(tab.title, color = if (active) Snow else Color(0xFFDFE7F1),
                        fontSize = 15.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                }
                if (active) Box(Modifier.matchParentSize(), contentAlignment = Alignment.BottomCenter) {
                    Box(Modifier.height(3.dp).fillMaxWidth(.76f).background(accent(), RoundedCornerShape(2.dp)))
                }
            }
            if (roomy) Spacer(Modifier.width(5.dp))
        }
        Spacer(Modifier.weight(1f))
        val (icon, description) = when (network) {
            Network.UNKNOWN -> Icons.Outlined.SignalWifiStatusbarNull to "Unknown connection"
            Network.OFFLINE -> Icons.Outlined.WifiOff to "Offline"
            Network.WIFI -> Icons.Outlined.Wifi to "Wi-Fi"
            Network.ETHERNET -> Icons.Outlined.SettingsEthernet to "Ethernet"
            Network.ONLINE -> Icons.Outlined.Language to "Connected"
        }
        Icon(icon, description, Modifier.size(25.dp), tint = if (network == Network.OFFLINE) Muted else accent())
        if (route != Route.HOME) {
            Spacer(Modifier.width(16.dp))
            Clock(hero = false)
        }
    }
}

@Composable
internal fun Clock(hero: Boolean) {
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    LifecycleResumeEffect(context) {
        now = ZonedDateTime.now()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                now = ZonedDateTime.now()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onPauseOrDispose { context.unregisterReceiver(receiver) }
    }
    val prefs = LocalPrefs.current
    val scale = LocalDensity.current.fontScale
    val tight = LocalWindowInfo.current.containerSize.height / LocalDensity.current.density < 480
    val military = Toggle.CLOCK_24 in prefs
    val clock = remember(locale, military) {
        DateTimeFormatter.ofPattern(if (military) "HH:mm" else "h:mm a", locale)
    }
    val date = remember(locale) {
        val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "EEEMMMd")
        DateTimeFormatter.ofPattern(pattern, locale)
    }
    Column {
        Text(
            now.format(clock), color = Snow,
            fontSize = when {
                !hero -> 16.sp
                tight -> 48.sp
                scale > 1.4f -> 52.sp
                else -> 72.sp
            },
            fontWeight = if (hero) FontWeight.Light else FontWeight.SemiBold,
            maxLines = 1
        )
        if (hero && Toggle.SHOW_DATE in prefs) {
            Text(now.format(date), color = Snow, fontSize = 21.sp, maxLines = 1)
        }
    }
}

@Composable
private fun Feedback(state: LauncherState, modifier: Modifier) {
    val launcher = LocalLauncher.current
    val feedback = state.message ?: state.error ?: return
    var visible by remember(feedback) { mutableStateOf(true) }
    LaunchedEffect(feedback, state.message) {
        delay(5600)
        visible = false
        if (state.message != null) launcher.send(Event.Dismiss)
    }
    if (visible) Text(
        feedback,
        modifier.semantics { liveRegion = LiveRegionMode.Polite }
            .background(Panel, RoundedCornerShape(12.dp)).padding(horizontal = 18.dp, vertical = 12.dp),
        color = Snow, fontSize = 15.sp
    )
}
