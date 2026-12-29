package dev.barantv.gaming

/** Transient only. Replacing the network or client invalidates manual observations. */
internal data class ClientSnapshot(
    val client: Client = Client.UNKNOWN,
    val version: String? = null,
    val network: Long? = null,
    val updateTime: Long = 0
)

internal interface GamingPlatform {
    suspend fun inspect(): ClientSnapshot
    suspend fun probe(host: Host, expectedNetwork: Long): Reach
    fun openClient(): Boolean
}

internal const val CLIENT_PACKAGE = "com.limelight"
internal const val CLIENT_ENTRY = "com.limelight.PcView"

internal fun acceptsClient(packageName: String, activity: String, accessible: Boolean) =
    accessible && packageName == CLIENT_PACKAGE && activity == CLIENT_ENTRY

/** Only a different unicast peer on a directly attached private IPv4 link. */
internal fun lanPeer(local: ByteArray, prefix: Int, address: String): ByteArray? {
    if (local.size != 4 || prefix !in 1..30 || !isPrivateAddress(address)) return null
    val remote = address.split('.').map { it.toInt().toByte() }.toByteArray()
    fun number(bytes: ByteArray) = bytes.fold(0) { n, b -> (n shl 8) or (b.toInt() and 255) }
    val mask = -1 shl (32 - prefix)
    val own = number(local)
    val peer = number(remote)
    if (own == peer || own and mask != peer and mask) return null
    val suffix = peer and mask.inv()
    if (suffix == 0 || suffix == mask.inv()) return null
    return remote
}

internal fun GamingState.preflight(target: Target): String? {
    if (target == Target.ClientOnly) return null
    val host = library.host ?: return "Choose a PC in PC connection first."
    if (target is Target.Entry) {
        val game = library.game(target.id) ?: return "Game removed. Go back to your library."
        if (game.hostId == null) return "Edit this game and assign a saved PC first."
        if (game.hostId != host.id) return "Choose the PC assigned to this game or edit the game."
    }
    if (pairing == Pairing.UNPAIRED) return "Open Moonlight in PC connection and pair your PC first."
    return null
}
