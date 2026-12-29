package dev.barantv.ui.gaming

import android.view.KeyEvent as AndroidKey
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.barantv.gaming.*
import dev.barantv.ui.*
import androidx.tv.material3.Text

/** The trusted address stays in this dialog and the library. Never put it in tags or saved navigation. */
@Composable
internal fun LibraryEditor(
    library: Library, send: Send, addingPc: Boolean = false, host: Host? = null, game: Game? = null,
    dismiss: () -> Unit
) {
    val forPc = addingPc || host != null
    var label by remember { mutableStateOf(host?.name ?: game?.title.orEmpty()) }
    var address by remember { mutableStateOf(host?.address.orEmpty()) }
    var binding by remember { mutableStateOf(if (game != null) game.hostId else library.selectedId) }
    var error by remember { mutableStateOf<String?>(null) }
    val choices = listOf<String?>(null) + library.hosts.map(Host::id)
    fun cycle(step: Int) {
        val i = choices.indexOf(binding).coerceAtLeast(0)
        binding = choices[(i + step + choices.size) % choices.size]
        error = null
    }
    fun save() {
        val change = if (forPc) GamingEvent.SaveHost(host?.id, label, address)
            else GamingEvent.SaveGame(game?.id, label, binding)
        error = library.validate(change)
        if (error == null) {
            send(change)
            dismiss()
        }
    }

    // Let the content width govern this TV editor. Negotiating a platform
    // dialog width with a fill-width text field can trigger repeated layout.
    Dialog(onDismissRequest = dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val first = remember { FocusRequester() }
        val second = remember { FocusRequester() }
        val cancel = remember { FocusRequester() }
        val submit = remember { FocusRequester() }
        val hasSecond = forPc || library.hosts.isNotEmpty()
        val next = if (hasSecond) second else submit
        val previous = if (hasSecond) second else first
        DetailPanel(Modifier.width(490.dp)) {
            Title(when {
                addingPc -> "Add PC manually"
                forPc -> "Edit PC"
                game == null -> "Add game"
                else -> "Edit game"
            })
            Text(
                if (forPc) "Save only a trusted computer on your local network. Pair it separately in Moonlight."
                else "Use the game title shown in Moonlight. Choose a PC now or assign one later.",
                fontSize = 14.sp, color = Muted
            )
            Input(
                if (forPc) "PC name" else "Game title", "editor.name", label, first, null, next, dismiss
            ) { label = it; error = null }
            if (forPc) {
                Input("Private IPv4 address", "editor.address", address, second, first, submit, dismiss) {
                    address = it
                    error = null
                }
            } else if (hasSecond) {
                val name = library.hosts.find { it.id == binding }?.name ?: "Unassigned"
                Option(
                    "PC · $name", Icons.Outlined.SwapHoriz,
                    Modifier.fillMaxWidth().testTag("editor.binding").focusRequester(second)
                        .arrows {
                            when (it) {
                                Direction.LEFT -> cycle(-1)
                                Direction.RIGHT -> cycle(1)
                                Direction.UP -> first.requestFocus()
                                Direction.DOWN -> submit.requestFocus()
                            }
                            true
                        },
                    "Use Left or Right to change"
                ) { cycle(1) }
            } else Text("No PC saved yet. You can assign one in Edit game.", color = Muted, fontSize = 13.sp)
            error?.let {
                Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = Negative, fontSize = 14.sp)
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Option("Cancel", Icons.Outlined.Close,
                    Modifier.weight(1f).focusRequester(cancel).testTag("editor.cancel")
                        .arrows {
                            when (it) {
                                Direction.RIGHT -> submit.requestFocus()
                                Direction.UP -> previous.requestFocus()
                                else -> Unit
                            }
                            true
                        }, onClick = dismiss)
                Option("Save", Icons.Outlined.Check,
                    Modifier.weight(1f).focusRequester(submit).testTag("editor.save")
                        .arrows {
                            when (it) {
                                Direction.LEFT -> cancel.requestFocus()
                                Direction.UP -> previous.requestFocus()
                                else -> Unit
                            }
                            true
                        }, onClick = ::save)
            }
        }
        LaunchedEffect(Unit) { first.requestFocus() }
    }
}

@Composable
private fun Input(
    label: String, tag: String, value: String, request: FocusRequester,
    above: FocusRequester?, below: FocusRequester, cancel: () -> Unit, update: (String) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val shape = RoundedCornerShape(8.dp)
    Text(label, fontSize = 14.sp, color = Muted)
    BasicTextField(
        value, update,
        Modifier.fillMaxWidth().testTag(tag).semantics { contentDescription = label }
            .focusRequester(request).onFocusChanged { focused = it.isFocused }
            .background(Ink, shape).border(if (focused) 2.dp else 1.dp, if (focused) accent() else Line, shape)
            .padding(horizontal = 13.dp, vertical = 11.dp)
            .arrows {
                when (it) {
                    Direction.DOWN -> { keyboard?.hide(); below.requestFocus() }
                    Direction.UP -> { keyboard?.hide(); above?.requestFocus() }
                    else -> return@arrows false
                }
                true
            }
            .onPreviewKeyEvent {
                val key = it.nativeKeyEvent
                when {
                    key.keyCode == AndroidKey.KEYCODE_BUTTON_B -> {
                        if (key.action == AndroidKey.ACTION_UP && !key.isCanceled) cancel()
                        true
                    }
                    key.keyCode == AndroidKey.KEYCODE_ENTER || key.keyCode == AndroidKey.KEYCODE_NUMPAD_ENTER -> {
                        if (key.action == AndroidKey.ACTION_UP && !key.isCanceled) {
                            keyboard?.hide()
                            below.requestFocus()
                        }
                        true
                    }
                    key.isSelect() -> {
                        if (key.action == AndroidKey.ACTION_UP && !key.isCanceled) keyboard?.show()
                        true
                    }
                    else -> false
                }
            },
        textStyle = TextStyle(color = Snow, fontSize = 17.sp),
        cursorBrush = SolidColor(accent()),
        keyboardOptions = KeyboardOptions(
            imeAction = ImeAction.Next, autoCorrectEnabled = false
        ),
        keyboardActions = KeyboardActions(onNext = {
            keyboard?.hide()
            below.requestFocus()
        }),
        singleLine = true
    )
}
