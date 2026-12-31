package dev.barantv.ui.gaming

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import dev.barantv.gaming.*
import dev.barantv.gaming.Target
import dev.barantv.ui.*
import kotlinx.coroutines.launch

private const val CANCEL = "launch.cancel"
private const val RETRY = "launch.retry"
private const val PC = "launch.pc"
private const val BACK = "launch.back"

@Composable
internal fun LaunchFeedback(
    state: GamingState, send: Send, request: Int, cancel: () -> Unit, openPc: () -> Unit
) {
    val status = state.launch
    val failed = status.stage == Stage.FAILED
    val checking = status.stage == Stage.CHECKING
    val name = when (val target = status.target) {
        Target.ClientOnly -> "Moonlight"
        Target.Desktop -> "Desktop"
        Target.Steam -> "Steam Big Picture"
        is Target.Entry -> state.library.game(target.id)?.title ?: "Game unavailable"
    }
    val nav = rememberNavigation(if (failed) RETRY else CANCEL)
    LaunchedEffect(request, failed) {
        nav.go(if (!failed) CANCEL else nav.current.tag.takeIf { it in listOf(RETRY, PC, BACK) } ?: RETRY)
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val scroll = rememberScrollState()
        val scope = rememberCoroutineScope()
        val panel = Modifier.fillMaxWidth(.8f).heightIn(min = 295.dp).arrows {
            if (it == Direction.UP || it == Direction.DOWN) {
                val step = if (it == Direction.UP) -.6f else .6f
                scope.launch { scroll.scrollBy(scroll.viewportSize * step) }
                true
            } else false
        }
        val shape = RoundedCornerShape(16.dp)
        Column(
            panel.background(Panel.copy(alpha = .91f), shape)
                .border(1.dp, Line, shape).padding(horizontal = 32.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(name, fontSize = 31.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, color = Snow)
                Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (failed) {
                        FeedbackLine(status.error ?: "Could not open Moonlight.", Negative, true)
                    } else {
                        if (status.target != Target.ClientOnly) {
                            val reached = !checking && state.reach == Reach.ONLINE
                            FeedbackLine(
                                when {
                                    checking -> "Checking the selected PC…"
                                    reached -> "PC reachable"
                                    else -> "PC status unknown"
                                },
                                if (reached) Positive else if (checking) accent() else Muted,
                                complete = reached
                            )
                        }
                        FeedbackLine(
                            when {
                                !checking -> "Opening Moonlight…"
                                status.target == Target.ClientOnly -> "Checking Moonlight…"
                                else -> "Open Moonlight"
                            },
                            if (checking && status.target != Target.ClientOnly) Muted else accent()
                        )
                    }
                }
                Text(
                    if (state.client == Client.MISSING) "Get Moonlight Game Streaming from Google Play, then retry."
                    else "Choose your PC and start the session in Moonlight.",
                    color = Muted, fontSize = 15.sp
                )
                Fact("Selected PC", state.library.host?.name ?: "None")
                Fact("Requested profile", state.library.requested.summary)
            }
            if (scroll.canScrollBackward || scroll.canScrollForward) {
                Text("↑ ↓   Scroll details", color = Muted, fontSize = 13.sp)
            }
            if (failed) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Option("Retry", Icons.Outlined.Refresh,
                        Modifier.weight(1f).position(nav, RETRY, right = PC, up = null)) { send(GamingEvent.Retry) }
                    Option("PC connection", Icons.Outlined.DesktopWindows,
                        Modifier.weight(1.4f).position(nav, PC, left = RETRY, right = BACK, up = null),
                        onClick = openPc)
                    Option("Back", Icons.Outlined.Close,
                        Modifier.weight(1f).position(nav, BACK, left = PC, up = null), onClick = cancel)
                }
            } else Option(
                "Cancel", Icons.Outlined.Close,
                Modifier.align(Alignment.CenterHorizontally).fillMaxWidth(.56f).heightIn(min = 50.dp)
                    .position(nav, CANCEL, up = null), onClick = cancel
            )
        }
    }
}

@Composable
private fun FeedbackLine(text: String, color: Color, failure: Boolean = false, complete: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(when {
            failure -> Icons.Outlined.ErrorOutline
            complete -> Icons.Outlined.CheckCircle
            else -> Icons.Outlined.RadioButtonUnchecked
        }, null, Modifier.size(23.dp), tint = color)
        Spacer(Modifier.width(13.dp))
        Text(text, color = Snow, fontSize = 18.sp, fontWeight = FontWeight.Medium)
    }
}
