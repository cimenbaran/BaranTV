package dev.barantv.gaming

import java.util.UUID

internal const val HOST_LIMIT = 16
internal const val GAME_LIMIT = 128
internal const val HANDOFF_LIMIT = 10
internal const val HOST_NAME_LIMIT = 48
internal const val GAME_TITLE_LIMIT = 96

/** Numeric validation only. Never consult DNS or let a parser infer an abbreviated or octal form. */
fun isPrivateAddress(address: String): Boolean {
    if (address.length !in 7..15) return false
    val octets = address.split('.')
    if (octets.size != 4) return false
    val parts = octets.map { text ->
        if (text.length !in 1..3 || text.any { it !in '0'..'9' }) return false
        if (text.length > 1 && text.first() == '0') return false
        text.toInt().also { if (it > 255) return false }
    }
    // Conservatively exclude conventional network and broadcast suffixes.
    if (parts.last() !in 1..254) return false
    return when (parts.first()) {
        10 -> true
        172 -> parts[1] in 16..31
        192 -> parts[1] == 168
        else -> false
    }
}

internal fun String.validLibraryLabel(limit: Int): Boolean =
    isNotBlank() && length <= limit && none {
        it.isISOControl() || it in '\u2028'..'\u202E' || it in '\u2066'..'\u2069'
    }

private const val MISSING_HOST = "This PC is no longer available. Choose a saved PC."
private const val MISSING_GAME = "This game is no longer in your library."

/** Return only safe display text. A concurrent edit is checked again inside DataStore. */
fun Library.validate(change: GamingEvent.Edit): String? = when (change) {
    is GamingEvent.SaveHost -> when {
        change.id != null && hosts.none { it.id == change.id } -> MISSING_HOST
        change.id == null && hosts.size >= HOST_LIMIT -> "Remove a PC before adding another. Limit $HOST_LIMIT."
        !change.name.validLibraryLabel(HOST_NAME_LIMIT) ->
            "Enter a PC name of 1–$HOST_NAME_LIMIT characters on one line."
        !isPrivateAddress(change.address) ->
            "Use a private IPv4 address with four numbers, no spaces, port or leading zeros."
        hosts.any { it.id != change.id && it.address == change.address } ->
            "A PC with this address is already saved."
        hosts.any { it.id != change.id && it.name.equals(change.name.trim(), ignoreCase = true) } ->
            "Choose a different PC name."
        else -> null
    }
    is GamingEvent.SelectHost -> if (hosts.none { it.id == change.id }) MISSING_HOST else null
    is GamingEvent.RemoveHost -> if (hosts.none { it.id == change.id }) MISSING_HOST else null
    is GamingEvent.SaveGame -> when {
        change.id != null && game(change.id) == null -> MISSING_GAME
        change.id == null && games.size >= GAME_LIMIT -> "Remove a game before adding another. Limit $GAME_LIMIT."
        !change.title.validLibraryLabel(GAME_TITLE_LIMIT) ->
            "Enter a game title of 1–$GAME_TITLE_LIMIT characters on one line."
        change.hostId != null && hosts.none { it.id == change.hostId } -> MISSING_HOST
        change.hostId != null && games.any {
            it.id != change.id && it.hostId == change.hostId && it.title.equals(change.title.trim(), ignoreCase = true)
        } -> "This title is already saved for that PC."
        else -> null
    }
    is GamingEvent.RemoveGame -> if (game(change.id) == null) MISSING_GAME else null
    is GamingEvent.Favorite -> if (game(change.id) == null) MISSING_GAME else null
    is GamingEvent.Request, GamingEvent.ClearHistory -> null
}

private fun Library.nextId(generate: () -> UUID): String {
    repeat(8) {
        val id = generate().toString()
        if (hosts.none { it.id == id } && game(id) == null) return id
    }
    throw IllegalArgumentException("Could not create a unique entry. Try again.")
}

/** Catalog order is insertion order. Edits and favorite changes never move an entry. */
internal fun Library.applyEdit(change: GamingEvent.Edit, generate: () -> UUID = UUID::randomUUID): Library {
    validate(change)?.let { throw IllegalArgumentException(it) }
    return when (change) {
        is GamingEvent.SaveHost -> {
            val host = Host(change.id ?: nextId(generate), change.name.trim(), change.address)
            if (change.id == null) copy(hosts = hosts + host, selectedId = host.id)
            else copy(hosts = hosts.map { if (it.id == host.id) host else it })
        }
        is GamingEvent.SelectHost -> copy(selectedId = change.id)
        is GamingEvent.RemoveHost -> {
            val affected = games.filter { it.hostId == change.id }.mapTo(mutableSetOf(), Game::id)
            copy(
                hosts = hosts.filterNot { it.id == change.id },
                selectedId = selectedId?.takeUnless { it == change.id },
                games = games.map { if (it.id in affected) it.copy(hostId = null) else it },
                recent = recent.filterNot { it in affected }
            )
        }
        is GamingEvent.SaveGame -> {
            val entry = Game(change.id ?: nextId(generate), change.title.trim(), change.hostId)
            if (change.id == null) copy(games = games + entry)
            else copy(
                games = games.map { if (it.id == change.id) entry else it },
                // A handoff to the previous PC says nothing about the new mapping.
                recent = if (game(change.id)?.hostId != entry.hostId) recent - change.id else recent
            )
        }
        is GamingEvent.RemoveGame -> copy(
            games = games.filterNot { it.id == change.id },
            favorites = favorites - change.id,
            recent = recent - change.id
        )
        is GamingEvent.Favorite -> copy(
            favorites = if (change.id in favorites) favorites - change.id else favorites + change.id
        )
        is GamingEvent.Request -> copy(requested = change.profile)
        GamingEvent.ClearHistory -> copy(recent = emptyList())
    }
}

/** Call only after the user explicitly opened the client for this game and dispatch succeeded. */
internal fun Library.recordHandoff(gameId: String, hostId: String): Library {
    if (host?.id != hostId || game(gameId)?.hostId != hostId) return this
    return copy(recent = (listOf(gameId) + recent).distinct().take(HANDOFF_LIMIT))
}
