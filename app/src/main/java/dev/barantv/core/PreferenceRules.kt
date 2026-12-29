package dev.barantv.core

import dev.barantv.Event
import dev.barantv.Prefs
import dev.barantv.Toggle
import dev.barantv.TvApp

private const val HISTORY_LIMIT = 10

/** A failed or temporarily empty package query is not evidence of uninstallation. */
internal fun Prefs.afterScan(apps: List<TvApp>?): Prefs {
    if (apps.isNullOrEmpty()) return this
    return reconciled(apps.mapTo(mutableSetOf(), TvApp::id))
}

internal fun Prefs.reconciled(available: Set<String>? = null): Prefs {
    fun present(id: String) = id.isNotBlank() && (available == null || id in available)
    fun visible(id: String) = present(id) && id !in hidden
    return copy(
        favorites = favorites.filter(::visible).distinct(),
        hidden = hidden.filter(::present).toSet(),
        recent = recent.filter(::visible).distinct().take(HISTORY_LIMIT),
        searches = searches.map { it.cleanQuery() }.filter { it.isNotEmpty() }
            .distinctBy { it.searchKey() }.take(HISTORY_LIMIT)
    )
}

private fun Prefs.recordSearch(query: String?): Prefs {
    if (Toggle.SEARCH_HISTORY !in this || query.isNullOrBlank()) return this
    return copy(searches = listOf(query) + searches).reconciled()
}

internal fun Prefs.applyEvent(event: Event): Prefs = when (event) {
    is Event.SetAccent -> copy(accent = event.accent)
    is Event.SetToggle -> copy(
        enabled = if (event.value) enabled + event.key else enabled - event.key
    )
    is Event.Favorite -> when (event.id) {
        in hidden -> this
        in favorites -> copy(favorites = favorites - event.id)
        else -> copy(favorites = favorites + event.id)
    }
    is Event.Hide -> if (event.hidden) {
        copy(
            hidden = hidden + event.id,
            favorites = favorites - event.id,
            recent = recent - event.id
        )
    } else {
        copy(hidden = hidden - event.id)
    }
    // The catalog may change while a reorder panel is open. Never re-add removed entries.
    is Event.Order -> if (event.ids.size == favorites.size && event.ids.toSet() == favorites.toSet()) {
        copy(favorites = event.ids.toList())
    } else this
    is Event.Submit -> recordSearch(event.query)
    Event.ClearRecent -> copy(recent = emptyList())
    Event.ClearSearches -> copy(searches = emptyList())
    Event.Reset -> Prefs()
    else -> this
}

// Separate from applyEvent: an Open request alone cannot add an app to history.
internal fun Prefs.opened(request: Event.Open): Prefs {
    if (request.id in hidden) return this
    return copy(recent = (listOf(request.id) + recent).distinct().take(HISTORY_LIMIT))
        .recordSearch(request.query)
}
