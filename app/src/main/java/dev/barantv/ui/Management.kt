package dev.barantv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import dev.barantv.Event
import dev.barantv.LauncherState
import dev.barantv.HdmiInput
import dev.barantv.InputStatus
import dev.barantv.LauncherItem
import dev.barantv.TvApp

internal fun shiftFavorite(ids: List<String>, target: String, delta: Int): List<String> {
    val before = ids.indexOf(target)
    val after = before + delta
    if (before < 0 || after !in ids.indices) return ids
    return ids.toMutableList().apply { add(after, removeAt(before)) }
}

private enum class Action { OPEN, PIN, ORDER, HIDE, INFO }

@Composable
internal fun Management(app: LauncherItem, state: LauncherState, query: String?, close: () -> Unit) {
    val launcher = LocalLauncher.current
    val favorites = state.prefs.favorites
    val pin = app.id in favorites
    val hidden = app.id in state.prefs.hidden
    var draft by remember(app.id, favorites) { mutableStateOf<List<String>?>(null) }
    val actions = buildList {
        if (!hidden) {
            if (app !is HdmiInput || app.status != InputStatus.UNAVAILABLE) add(Action.OPEN)
            add(Action.PIN)
            if (pin) add(Action.ORDER)
        }
        if (app is TvApp) {
            add(Action.HIDE)
            add(Action.INFO)
        }
    }
    val nav = rememberNavigation(actions.first().name)
    LaunchedEffect(actions) {
        nav.go(fallback(nav.current, actions.map { it.name }, actions.first().name))
    }
    fun click(action: Action) {
        when (action) {
            Action.OPEN -> {
                close()
                launcher.send(Event.Open(app.id, query))
            }
            Action.PIN -> launcher.send(Event.Favorite(app.id))
            Action.ORDER -> {
                val proposal = draft
                if (proposal == null) draft = favorites
                else {
                    draft = null
                    if (proposal != favorites) launcher.send(Event.Order(proposal))
                }
            }
            Action.HIDE -> {
                launcher.send(Event.Hide(app.id, !hidden))
                close()
            }
            Action.INFO -> {
                close()
                launcher.send(Event.Info(app.id))
            }
        }
    }

    Dialog(
        onDismissRequest = { if (draft != null) draft = null else close() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier.fillMaxSize().padding(top = 58.dp, end = 23.dp, bottom = 24.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            val shape = RoundedCornerShape(19.dp)
            Column(
                Modifier.fillMaxHeight().fillMaxWidth(.41f)
                    .background(Brush.verticalGradient(listOf(Panel, Ink)), shape)
                    .border(1.dp, Line, shape)
                    .padding(horizontal = 17.dp, vertical = 15.dp)
            ) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        Modifier.padding(bottom = 9.dp), verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppArt(app, Modifier.size(77.dp))
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(app.label, color = Snow, fontWeight = FontWeight.SemiBold,
                                fontSize = 22.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (app is HdmiInput) Text(app.status.description, color = Muted, fontSize = 14.sp)
                            (app as? TvApp)?.version?.takeIf { it.isNotBlank() }?.let {
                                Text("Version $it", color = Muted, fontSize = 14.sp, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
                    actions.forEachIndexed { index, action ->
                        key(action) {
                            val order = draft
                            val (icon, label) = when (action) {
                                Action.OPEN -> if (app is HdmiInput) Icons.Outlined.SettingsInputHdmi to "Switch input"
                                    else Icons.Outlined.PlayArrow to "Open application"
                                Action.PIN -> if (pin) Icons.Outlined.Star to "Remove from favorites"
                                    else Icons.Outlined.StarBorder to "Add to favorites"
                                Action.ORDER -> Icons.Outlined.SwapHoriz to if (order == null) "Reorder"
                                    else "Position ${order.indexOf(app.id) + 1} of ${order.size}"
                                Action.HIDE -> if (hidden) Icons.Outlined.Visibility to "Unhide"
                                    else Icons.Outlined.VisibilityOff to "Hide from launcher"
                                Action.INFO -> Icons.Outlined.Info to "Application information"
                            }
                            val modifier = Modifier.fillMaxWidth().heightIn(min = 43.dp)
                                .destination(nav, action.name, index)
                                .arrows {
                                    if (order != null) {
                                        if (it == Direction.LEFT || it == Direction.RIGHT) {
                                            val delta = if (it == Direction.LEFT) -1 else 1
                                            draft = shiftFavorite(order, app.id, delta)
                                        }
                                    } else nav.go(actions[neighbor(index, actions.size, 1, it)].name)
                                    true
                                }
                            ActionRow(
                                icon, label, modifier, selected = action == Action.ORDER && order != null,
                                onClick = { if (order == null || action == Action.ORDER) click(action) }
                            )
                        }
                    }
                    val order = draft
                    if (order != null) {
                        val ordinal = order.indexOf(app.id)
                        val left = state.findItem(order.getOrNull(ordinal - 1))
                        val right = state.findItem(order.getOrNull(ordinal + 1))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            left?.let { AppArt(it, Modifier.size(42.dp)) }
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.Outlined.ChevronLeft, null, tint = accent())
                            AppArt(app, Modifier.size(47.dp))
                            Icon(Icons.Outlined.ChevronRight, null, tint = accent())
                            Spacer(Modifier.weight(1f))
                            right?.let { AppArt(it, Modifier.size(42.dp)) }
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
                Spacer(Modifier.height(10.dp))
                Text(
                    when {
                        state.message != null -> state.message
                        draft != null -> "← → Move     OK to save     Back to cancel"
                        else -> "↩    Back to close"
                    },
                    color = Muted, fontSize = 14.sp, modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    selected: Boolean,
    onClick: () -> Unit
) {
    Control(onClick, modifier, selected = selected, transparent = true) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, Modifier.size(23.dp), tint = if (selected) accent() else Snow)
            Spacer(Modifier.width(13.dp))
            Text(label, color = Snow, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}
