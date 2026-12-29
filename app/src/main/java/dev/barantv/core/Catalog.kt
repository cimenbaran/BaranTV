package dev.barantv.core

import dev.barantv.LauncherState
import dev.barantv.Sort
import dev.barantv.TvApp
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

internal fun alphabetical(): Comparator<TvApp> {
    val collator = Collator.getInstance().apply { strength = Collator.SECONDARY }
    return Comparator<TvApp> { a, b -> collator.compare(a.label, b.label) }.thenBy(TvApp::id)
}

fun visibleApps(state: LauncherState, sort: Sort = Sort.ALPHABETICAL): List<TvApp> {
    val visible = state.apps.filterNot { it.id in state.prefs.hidden }
    return when (sort) {
        Sort.ALPHABETICAL -> visible.sortedWith(alphabetical())
        Sort.FAVORITES -> {
            val index = visible.associateBy(TvApp::id)
            state.prefs.favorites.distinct().mapNotNull(index::get)
        }
        Sort.INSTALLED -> visible.sortedWith(
            compareByDescending<TvApp> { it.installedAt }.then(alphabetical())
        )
    }
}

private val marks = Regex("\\p{M}+")
private val whitespace = Regex("\\s+")

internal fun String.cleanQuery() = trim().replace(whitespace, " ").take(128)

// The remote's Latin keyboard also needs to find labels such as İstanbul and İzle.
internal fun String.searchKey(): String =
    Normalizer.normalize(this, Normalizer.Form.NFKD)
        .replace(marks, "")
        .lowercase(Locale.ROOT)
        .replace('ı', 'i')

fun searchApps(state: LauncherState, query: String): List<TvApp> {
    val term = query.cleanQuery().searchKey()
    if (term.isBlank()) return emptyList()
    val matches = state.apps.mapNotNull { app ->
        if (app.id in state.prefs.hidden) return@mapNotNull null
        val label = app.label.searchKey()
        val rank = when {
            label == term -> 0
            label.startsWith(term) -> 1
            term in label -> 2
            else -> return@mapNotNull null
        }
        app to rank
    }
    val byName = alphabetical()
    return matches.sortedWith(
        compareBy<Pair<TvApp, Int>> { it.second }.thenComparator { a, b ->
            byName.compare(a.first, b.first)
        }
    ).map { it.first }
}
