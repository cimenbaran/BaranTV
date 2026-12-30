package dev.barantv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import dev.barantv.*
import dev.barantv.core.HomeRouting

@Composable
internal fun PageHeading(title: String, subtitle: String) {
    Row(modifier = Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(4.dp).fillMaxHeight(.86f).background(accent(), RoundedCornerShape(2.dp)))
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 29.sp, color = Snow)
            Text(subtitle, fontSize = 14.sp, color = Muted)
        }
    }
}

@Composable
internal fun ConfirmAction(
    title: String,
    detail: String,
    action: String,
    cancel: () -> Unit,
    confirm: () -> Unit
) {
    val safe = remember { FocusRequester() }
    Dialog(onDismissRequest = cancel) {
        Column(
            Modifier.width(430.dp).background(Ink, RoundedCornerShape(18.dp))
                .border(1.dp, Line, RoundedCornerShape(18.dp)).padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Title(title)
            Text(detail, color = Muted, fontSize = 15.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvTarget(cancel, Modifier.weight(1f).heightIn(min = 46.dp).focusRequester(safe)) {
                    Text("Cancel", fontSize = 16.sp)
                }
                TvTarget(confirm, Modifier.weight(1f).heightIn(min = 46.dp)) {
                    Text(action, fontSize = 16.sp)
                }
            }
        }
        LaunchedEffect(Unit) { safe.requestFocus() }
    }
}

private class RecoveryOption(
    val label: String, val help: String, val icon: ImageVector, val action: () -> Unit
)

@Composable
fun RecoveryScreen(
    state: LauncherState, launcher: Launcher, entry: FocusRequester,
    onBack: () -> Unit, onReset: () -> Unit
) {
    val previousReset = remember { state.resetRevision }
    LaunchedEffect(state.resetRevision) {
        if (state.resetRevision > previousReset) onReset()
    }
    var position by rememberSaveable { mutableIntStateOf(0) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    var guidance by remember { mutableStateOf(false) }
    val header = LocalHeader.current
    val routing by HomeRouting.connected.collectAsState()
    BackHandler(onBack = onBack)
    val cards = listOf(
        RecoveryOption("Open Stock Launcher",
            when {
                !state.stockAvailable -> "See how to return to Google TV."
                routing -> "Pause Home routing and open Google TV."
                else -> "Return to the original TV home."
            },
            Icons.Outlined.History) {
            if (state.stockAvailable) launcher.send(Event.Go(Destination.STOCK)) else guidance = true
        },
        RecoveryOption("Android Settings", "Open system settings.", Icons.Outlined.Settings) {
            launcher.send(Event.Go(Destination.SETTINGS))
        },
        RecoveryOption("App Info", "Open BaranTV app details.", Icons.Outlined.Info) {
            launcher.send(Event.Go(Destination.APP_INFO))
        },
        RecoveryOption("Restore Preferences", "Reset BaranTV preferences only.", Icons.Outlined.Refresh) {
            confirming = true
        }
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val height = maxHeight
        val largeText = LocalDensity.current.fontScale > 1.3f
        // Reserve space for wrapped labels and the focus ring on all four cards.
        val spacing = if (largeText) .06f else .13f
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(height * spacing))
            PageHeading("Recovery & System", "Launcher recovery options")
            Spacer(Modifier.height(height * (spacing - .01f)))
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Max).padding(horizontal = 6.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                cards.forEachIndexed { index, card ->
                    var focused by remember { mutableStateOf(false) }
                    TvTarget(card.action, Modifier.weight(1f).heightIn(min = height * .34f).fillMaxHeight()
                        .then(if (position == index) Modifier.focusRequester(entry) else Modifier)
                        .focusProperties { up = header }
                        .onFocusChanged {
                            focused = it.isFocused
                            if (focused) position = index
                        }
                    ) {
                        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(card.icon, null, Modifier.size(44.dp), tint = if (focused) accent() else Snow)
                            Spacer(Modifier.height(12.dp))
                            Text(card.label, color = Snow, fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center, fontSize = 16.sp,
                                minLines = if (largeText) 2 else 1)
                            Spacer(Modifier.height(6.dp))
                            Text(card.help, color = Muted, textAlign = TextAlign.Center, fontSize = 13.sp, minLines = 2)
                        }
                    }
                }
            }
        }
    }
    if (confirming) ConfirmAction(
        "Restore Preferences",
        "Reset launcher appearance, app and input favorites, hidden apps, launcher histories and settings. " +
            "Gaming data, installed apps, accounts and default Home will stay unchanged.",
        "Restore", { confirming = false }
    ) {
        confirming = false
        launcher.send(Event.Reset)
    }
    if (guidance) ConfirmAction(
        "Google TV", "The original Home shortcut is unavailable. If Google TV is still the default, " +
            "press Home on the remote. Otherwise open Android Settings and look for the Home app under " +
            "Apps and Default apps, if available. Keep Google TV enabled.",
        "Open settings", { guidance = false }
    ) {
        guidance = false
        launcher.send(Event.Go(Destination.SETTINGS))
    }
}
