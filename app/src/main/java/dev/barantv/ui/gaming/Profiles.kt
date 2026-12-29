package dev.barantv.ui.gaming

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import dev.barantv.gaming.*
import dev.barantv.gaming.Target
import dev.barantv.ui.*

private const val OPEN = "profile.open"
private const val VALIDATION = "profile.validation"
private const val BACK = "profile.back"
private val Profile.tag get() = "profile.$name"

@Composable
internal fun Profiles(state: GamingState, send: Send, request: Int, origin: String, back: () -> Unit) {
    val requested = state.library.requested
    val nav = rememberNavigation(requested.tag)
    val choices = Profile.entries
    val info = rememberScrollState()
    val highlighted = choices.firstOrNull { nav.current.tag == it.tag }
    // Focusing a profile previews its figures. Only OK can change the requested preference.
    var preview by remember { mutableStateOf(requested) }
    var explain by remember { mutableStateOf(false) }
    LaunchedEffect(request) { nav.go(nav.current.tag) }
    LaunchedEffect(highlighted) {
        if (highlighted != null) {
            preview = highlighted
            explain = false
            info.scrollTo(0)
        }
    }
    val evidence = state.evidence
    val available = evidence.canRequest(preview)
    Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
        PageHeading("Streaming settings", "Choose your preferred stream. Apply changes manually in Moonlight.")
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(17.dp)) {
            Column(
                Modifier.fillMaxWidth(.41f).verticalScroll(rememberScrollState()).padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Title("Streaming profiles")
                choices.forEachIndexed { index, profile ->
                    val marked = requested == profile
                    val icon = when (profile) {
                        Profile.PERFORMANCE -> Icons.Outlined.Bolt
                        Profile.BALANCED -> Icons.Outlined.Balance
                        Profile.QUALITY -> Icons.Outlined.DesktopWindows
                        Profile.MAXIMUM -> Icons.Outlined.Diamond
                    }
                    TvTarget(
                        {
                            if (evidence.canRequest(profile)) send(GamingEvent.Request(profile))
                            else explain = true
                        },
                        Modifier.fillMaxWidth().heightIn(min = 61.dp).position(
                            nav, profile.tag, index, right = OPEN,
                            up = choices.getOrNull(index - 1)?.tag ?: HEADER,
                            down = choices.getOrNull(index + 1)?.tag ?: BACK
                        ), selected = marked
                    ) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, null, Modifier.size(30.dp))
                            Spacer(Modifier.width(15.dp))
                            Column(Modifier.weight(1f)) {
                                Text(profile.label, color = Snow, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                                Text(profile.summary, color = Muted, fontSize = 13.sp)
                                if (!evidence.canRequest(profile)) Text("Requires validation", fontSize = 12.sp, color = Muted)
                            }
                            if (marked) Icon(Icons.Outlined.Check, "Requested profile", tint = accent())
                        }
                    }
                }
                ReturnLink(origin, Modifier.position(nav, BACK, up = choices.last().tag, right = OPEN), back)
            }
            DetailPanel(Modifier.weight(1f).fillMaxHeight(), info) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.DesktopWindows, null, Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Profile details", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(14.dp))
                    Text(
                        if (preview == requested) "Requested · ${preview.label}" else "Preview · ${preview.label}",
                        color = accent(), fontSize = 14.sp
                    )
                }
                Fact("Resolution", "${preview.width} × ${preview.height}")
                Fact("Frame rate", "60 FPS")
                Fact("Bitrate", "${preview.mbps} Mbps")
                Fact("Video codec", if (preview.height >= 1440) "HEVC if supported, otherwise Auto" else "Auto")
                Fact("HDR / Audio", "Off · Stereo")
                Fact("Applied", evidence.appliedLabel)
                val failed = evidence.failed?.profile == preview
                Text(
                    when {
                        explain && !available -> "First validate up to 4K at 60 Mbps. Choose Performance to start."
                        failed -> "${evidence.summary(preview)}. Start with a lower tested profile."
                        else -> evidence.summary(preview)
                    }, fontSize = 13.sp, color = if (failed) Negative else Muted
                )
                Text(
                    if (state.client == Client.MISSING) "Get Moonlight Game Streaming on Google Play."
                    else "Gear → Video resolution · Video frame rate · Video bitrate",
                    fontSize = 13.sp, color = Muted
                )
                Option(
                    "Open Moonlight", Icons.Outlined.PlayArrow,
                    Modifier.fillMaxWidth().heightIn(min = 38.dp)
                        .position(nav, OPEN, left = preview.tag, down = VALIDATION)
                ) { send(GamingEvent.Open(Target.ClientOnly)) }
                EvidenceControl(
                    state, send,
                    Modifier.fillMaxWidth().position(nav, VALIDATION, left = preview.tag, up = OPEN)
                )
            }
        }
    }
}
