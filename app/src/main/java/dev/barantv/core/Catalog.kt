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

/** Normalize and collate once per catalog. Visibility is evaluated on every query. */
internal class SearchIndex(apps: List<TvApp>) {
    private val entries = apps.sortedWith(alphabetical()).map { it to it.label.searchKey() }

    fun find(query: String, hidden: Set<String>): List<TvApp> {
        val term = query.cleanQuery().searchKey()
        if (term.isBlank()) return emptyList()
        val exact = mutableListOf<TvApp>()
        val prefix = mutableListOf<TvApp>()
        val substring = mutableListOf<TvApp>()
        for ((app, label) in entries) {
            if (app.id in hidden) continue
            when {
                label == term -> exact.add(app)
                label.startsWith(term) -> prefix.add(app)
                term in label -> substring.add(app)
            }
        }
        exact.addAll(prefix)
        exact.addAll(substring)
        return exact
    }
}
