package dev.barantv.ui

import android.view.KeyEvent as AndroidKey
import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import dev.barantv.Accent
import dev.barantv.Launcher
import dev.barantv.Prefs
import dev.barantv.Toggle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val Ink = Color(0xFF050E19)
internal val Panel = Color(0xFF0D2434)
internal val Line = Color(0xFF2B4255)
internal val Snow = Color(0xFFF4F7FA)
internal val Muted = Color(0xFFBAC6D2)
internal val LocalPrefs = compositionLocalOf { Prefs() }
internal val LocalLauncher = staticCompositionLocalOf<Launcher> { error("Missing launcher") }
val LocalHeader = compositionLocalOf { FocusRequester.Default }

fun Accent.tint(): Color = when (this) {
    Accent.CYAN -> Color(0xFF00DDEB)
    Accent.PURPLE -> Color(0xFFBD86FF)
    Accent.BLUE -> Color(0xFF5AB5FF)
    Accent.GREEN -> Color(0xFF3EED92)
    Accent.ORANGE -> Color(0xFFFFAD54)
    Accent.PINK -> Color(0xFFFF71B8)
}

@Composable
fun accent(): Color = LocalPrefs.current.accent.tint()

private const val HOLD_MS = 500L

internal fun AndroidKey.isSelect() = when (keyCode) {
    AndroidKey.KEYCODE_DPAD_CENTER, AndroidKey.KEYCODE_ENTER, AndroidKey.KEYCODE_NUMPAD_ENTER,
    AndroidKey.KEYCODE_BUTTON_A, AndroidKey.KEYCODE_BUTTON_SELECT -> true
    else -> false
}

@Composable
fun TvTarget(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    Control(onClick, modifier, selected, content = content)
}

/** One key press belongs to one target. A consumed hold cannot activate a new target on release. */
@Composable
internal fun Control(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onHold: (() -> Unit)? = null,
    transparent: Boolean = false,
    radius: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val prefs = LocalPrefs.current
    val highlight = accent()
    val strong = Toggle.HIGH_VISIBILITY in prefs
    val pure = Toggle.PURE_DARK in prefs
    val scope = rememberCoroutineScope()
    val hold by rememberUpdatedState(onHold)
    val activate by rememberUpdatedState(onClick)
    var pressed by remember { mutableStateOf(false) }
    var ownsFocus by remember { mutableStateOf(false) }
    // Dialogs own separate Android windows. Never light the card behind a modal.
    val window = LocalWindowInfo.current
    val host = LocalView.current
    val focused = ownsFocus && window.isWindowFocused
    var timer by remember { mutableStateOf<Job?>(null) }
    val scale = animateFloatAsState(
        if (!prefs.animate || strong) 1f else if (pressed) .99f else if (focused) 1.018f else 1f,
        animationSpec = tween(if (prefs.animate && !strong) 125 else 0),
        label = "D-pad focus"
    )
    val shape = RoundedCornerShape(radius)
    val edge = when {
        focused -> highlight
        transparent -> Color.Transparent
        selected || pressed -> highlight.copy(alpha = .56f)
        else -> Line
    }
    val fill = when {
        pressed -> Color(0xFF2E576A)
        focused -> Color(0xFF153347)
        transparent -> Color.Transparent
        selected -> Panel
        pure -> Color(0xFF10151D)
        else -> Color(0xEE101F2E)
    }
    val gradient = remember(fill) {
        Brush.verticalGradient(listOf(if (fill.alpha == 0f) fill else fill.copy(
            red = fill.red + .026f, green = fill.green + .026f, blue = fill.blue + .03f
        ), fill))
    }
    Box(
        modifier
            .onFocusChanged {
                ownsFocus = it.isFocused
                if (!it.isFocused) {
                    timer?.cancel()
                    pressed = false
                }
            }
            .onPreviewKeyEvent { event ->
                val key = event.nativeKeyEvent
                if (key.keyCode == AndroidKey.KEYCODE_BUTTON_B) {
                    // Use the active window's dispatcher so B cancels a dialog before its route.
                    val owner = host.findViewTreeOnBackPressedDispatcherOwner()
                        ?: return@onPreviewKeyEvent false
                    if (key.action == AndroidKey.ACTION_UP && !key.isCanceled) {
                        owner.onBackPressedDispatcher.onBackPressed()
                    }
                    return@onPreviewKeyEvent true
                }
                if (!key.isSelect()) return@onPreviewKeyEvent false
                when (key.action) {
                    AndroidKey.ACTION_DOWN -> if (key.isLongPress && pressed && hold != null) {
                        // Some Android remotes report a framework long press before our timer.
                        timer?.cancel()
                        pressed = false
                        hold?.invoke()
                    } else if (key.repeatCount == 0 && !pressed) {
                        pressed = true
                        if (onHold != null) timer = scope.launch {
                            delay(HOLD_MS)
                            if (ownsFocus && window.isWindowFocused && pressed) {
                                pressed = false
                                hold?.invoke()
                            }
                        }
                    }
                    AndroidKey.ACTION_UP -> {
                        timer?.cancel()
                        val trigger = pressed && !key.isCanceled
                        pressed = false
                        if (trigger) {
                            // Some remotes deliver down/up together, with a hardware timestamp.
                            if (key.eventTime - key.downTime >= HOLD_MS && hold != null) hold?.invoke()
                            else activate()
                        }
                    }
                }
                true
            }
            .semantics(mergeDescendants = true) {
                if (selected) this.selected = true
                if (onHold != null) onLongClick("Manage application") {
                    onHold()
                    true
                }
            }
            // TV navigation must work on a fresh window even if Android starts in touch mode.
            .focusProperties { canFocus = true }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .drawBehind {
                if (focused && !strong) {
                    // Two thin halos avoid a blurred layer on every icon.
                    for (ring in 1..2) {
                        val inset = (ring * 1.7f).dp.toPx()
                        drawRoundRect(
                            color = highlight.copy(alpha = .18f / ring),
                            topLeft = Offset(-inset, -inset),
                            size = Size(size.width + 2 * inset, size.height + 2 * inset),
                            cornerRadius = CornerRadius(radius.toPx() + inset),
                            style = Stroke(2.dp.toPx())
                        )
                    }
                }
            }
            .background(gradient, shape)
            .border(if (!focused) 1.dp else if (strong) 4.dp else 2.dp, edge, shape),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
internal fun Title(label: String, modifier: Modifier = Modifier, large: Boolean = false) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(4.dp, if (large) 31.dp else 19.dp).background(accent(), RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(10.dp))
        Text(
            label, color = Snow, fontSize = if (large) 30.sp else 19.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}
