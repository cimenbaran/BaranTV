package dev.barantv.ui.gaming

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Text
import dev.barantv.gaming.*
import dev.barantv.ui.*

@Composable
internal fun EvidenceControl(
    state: GamingState,
    send: (GamingEvent) -> Unit,
    modifier: Modifier
) {
    var dialog by remember { mutableStateOf(false) }
    val evidence = state.evidence
    val next = evidence.next
    TvTarget({ dialog = true }, modifier.heightIn(min = 36.dp)) {
        Text("Validation · " + (next?.let { "Next ${it.label}" } ?: "Review results"),
            Modifier.padding(6.dp), fontSize = 14.sp)
    }
    if (!dialog) return
    val close = { dialog = false }
    val first = remember { FocusRequester() }
    val host = state.library.host
    val shape = RoundedCornerShape(16.dp)
    Dialog(onDismissRequest = close) {
        Column(Modifier.width(490.dp).background(Ink, shape).border(1.dp, Line, shape)
            .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Title("Manual validation")
            Text("Only record settings and tests you checked in Moonlight. " +
                "Clear results if the host setup, display or codec changes. Reports expire after one hour of inactivity.",
                fontSize = 14.sp, color = Muted)
            Text("PC · ${host?.name ?: "None selected"}    Moonlight · ${state.version ?: "Unknown"}", fontSize = 14.sp)
            Text("Applied · ${evidence.appliedLabel}", fontSize = 14.sp)
            Text("Last stable · ${evidence.stable.lastOrNull()?.label ?: "No result"}", fontSize = 14.sp)
            evidence.failed?.let { Text("Failed · ${it.label}", fontSize = 14.sp, color = Negative) }
            next?.let {
                Text("Next test · ${it.label} · HDR off · Stereo", fontSize = 15.sp, color = accent())
            }
            val button = Modifier.fillMaxWidth().heightIn(min = 39.dp)
            TvTarget(close, button.focusRequester(first)) { Text("Back", fontSize = 15.sp) }
            fun report(trial: Trial, finding: Finding) {
                send(GamingEvent.Record(Observation(trial, finding)))
                close()
            }
            if (host == null || state.client != Client.AVAILABLE) {
                Text("Choose your PC and check Moonlight before recording results.", fontSize = 14.sp, color = Muted)
            } else if (next != null) {
                if (evidence.applied == next) {
                    TvTarget({ report(next, Finding.STABLE) }, button.testTag("validation.stable")) {
                        Text("I tested this step and it was stable", fontSize = 15.sp)
                    }
                } else {
                    TvTarget({ report(next, Finding.APPLIED) }, button.testTag("validation.applied")) {
                        Text("I applied ${next.label} in Moonlight", fontSize = 15.sp)
                    }
                }
                TvTarget({ report(next, Finding.FAILED) }, button.testTag("validation.failed")) {
                    Text("Test failed or unsupported", fontSize = 15.sp)
                }
            }
            if (evidence != Evidence()) {
                TvTarget({ report(Trial.BASELINE, Finding.CLEAR) }, button.testTag("validation.clear")) {
                    Text("Clear manual results", fontSize = 15.sp)
                }
            }
        }
        LaunchedEffect(Unit) { first.requestFocus() }
    }
}
