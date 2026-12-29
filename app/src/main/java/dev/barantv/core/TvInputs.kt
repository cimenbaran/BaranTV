package dev.barantv.core

import android.content.Context
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import dev.barantv.HdmiInput
import dev.barantv.InputStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn

internal const val INPUT_UNAVAILABLE = "HDMI unavailable. Use the INPUT button on your TV remote."

// These identifiers match the verified G10 service. HW numbers are not port numbers.
private val g10Ports = mapOf(
    "com.tcl.tvinput/.TvPassThroughService/HW15" to 1,
    "com.tcl.tvinput/.TvPassThroughService/HW16" to 2,
    "com.tcl.tvinput/.TvPassThroughService/HW17" to 3
)

internal fun inputLabel(
    id: String,
    custom: String?,
    system: String?,
    isTclG10: Boolean = Build.MANUFACTURER.equals("TCL", true) && Build.DEVICE.equals("G10", true)
): String {
    val alias = custom?.trim()?.takeIf(String::isNotEmpty)
    val port = if (isTclG10) g10Ports[id] else null
    if (port != null) {
        // Some providers use the same service label on every socket.
        val name = "HDMI $port"
        return if (alias != null && !alias.equals(name, true)) "$name · $alias" else name
    }
    return alias ?: system?.trim()?.ifBlank { null } ?: "HDMI"
}

internal fun inputStatus(raw: Int?): InputStatus = when (raw) {
    TvInputManager.INPUT_STATE_CONNECTED -> InputStatus.CONNECTED
    TvInputManager.INPUT_STATE_CONNECTED_STANDBY -> InputStatus.STANDBY
    TvInputManager.INPUT_STATE_DISCONNECTED -> InputStatus.DISCONNECTED
    else -> InputStatus.UNKNOWN
}

internal fun isPort(type: Int, passthrough: Boolean, parent: String?, hidden: Boolean): Boolean =
    type == TvInputInfo.TYPE_HDMI && passthrough && parent.isNullOrEmpty() && !hidden

internal class TvInputs(private val context: Context) {
    private val manager get() = context.getSystemService(TvInputManager::class.java)

    private fun TvInputInfo.visiblePort(): Boolean =
        type == TvInputInfo.TYPE_HDMI && isPort(type, isPassthroughInput, parentId, isHidden(context))

    // A focusable port can be in standby or have no cable. Only an explicit user
    // selection can switch it. Removal, vendor hiding and CEC children fail closed.
    fun stillPresent(id: String): Boolean {
        val info = manager?.getTvInputInfo(id) ?: return false
        return info.id == id && info.visiblePort()
    }

    fun scan(): List<HdmiInput>? {
        val tv = manager ?: return null
        return tv.tvInputList.asSequence().filter { it.visiblePort() }.distinctBy { it.id }.map { info ->
            val custom = optional { info.loadCustomLabel(context)?.toString() }
            val system = optional { info.loadLabel(context)?.toString() }
            HdmiInput(
                inputId = info.id,
                label = inputLabel(info.id, custom, system),
                status = inputStatus(optional { tv.getInputState(info.id) })
            )
        }.sortedBy { it.inputId }.toList()
    }

    val changes = callbackFlow {
        val tv = optional { manager }
        if (tv == null) {
            close()
            return@callbackFlow
        }
        val callback = object : TvInputManager.TvInputCallback() {
            override fun onInputAdded(inputId: String) { trySend(Unit) }
            override fun onInputRemoved(inputId: String) { trySend(Unit) }
            override fun onInputStateChanged(inputId: String, state: Int) { trySend(Unit) }
            override fun onInputUpdated(inputId: String) { trySend(Unit) }
            override fun onTvInputInfoUpdated(inputInfo: TvInputInfo) { trySend(Unit) }
        }
        if (optional { tv.registerCallback(callback, Handler(Looper.getMainLooper())) } == null) {
            // Resume and the explicit refresh still work on firmware without callbacks.
            close()
            return@callbackFlow
        }
        awaitClose { optional { tv.unregisterCallback(callback) } }
    }.conflate().flowOn(Dispatchers.IO)

    // A vendor metadata lookup or callback registration can fail independently of discovery.
    private inline fun <T> optional(block: () -> T): T? = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: RuntimeException) {
        null
    }
}
