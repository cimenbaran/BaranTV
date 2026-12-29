package dev.barantv.core

import dev.barantv.LauncherState
import dev.barantv.Prefs
import dev.barantv.Sort
import dev.barantv.TvApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {
    private val apps = listOf(
        TvApp("z/Z", "Zulu", installedAt = 7),
        TvApp("b/B", "Beta", installedAt = 8),
        TvApp("a/C", "Alpha"),
        TvApp("a/A", "Alpha"),
        TvApp("s/S", "Secret", installedAt = 100),
        TvApp("d/D", "Delta", installedAt = 7)
    )
    private val state = LauncherState(
        apps = apps,
        prefs = Prefs(
            favorites = listOf("a/C", "missing/M", "b/B", "s/S"),
            hidden = setOf("s/S")
        )
    )

    private fun searchApps(state: LauncherState, query: String) =
        SearchIndex(state.apps).find(query, state.prefs.hidden)

    @Test fun changingVisibilityDoesNotRequireReindexingOrLeakPreviousResults() {
        val index = SearchIndex(apps)
        assertEquals(1, index.find("sec", emptySet()).size)
        assertTrue(index.find("sec", setOf("s/S")).isEmpty())
        assertEquals(listOf("a/A", "a/C"), index.find("AL", emptySet()).map { it.id })
        assertEquals("Secret", index.find("sec", emptySet()).single().label)
    }

    @Test fun emptyCatalogAndNoMatch() {
        for (sort in Sort.entries) assertTrue(visibleApps(LauncherState(), sort).isEmpty())
        assertTrue(searchApps(state, "  ").isEmpty())
        assertTrue(searchApps(state, "secret").isEmpty())
        assertTrue(searchApps(state, "missing").isEmpty())
    }

    @Test fun visibleFiltersAndInstallationTiesUseStableActivityIds() {
        assertEquals(listOf("a/A", "a/C", "b/B", "d/D", "z/Z"), visibleApps(state).map { it.id })
        assertEquals(listOf("a/C", "b/B"), visibleApps(state, Sort.FAVORITES).map { it.id })
        assertEquals(
            listOf("b/B", "d/D", "z/Z", "a/A", "a/C"),
            visibleApps(state, Sort.INSTALLED).map { it.id }
        )
    }

    @Test fun searchRanksExactPrefixAndInfixWithLocaleFriendlyMatching() {
        val labels = listOf("İzle TV", "İzle", "Café", "Birlikte izle", "Isı", "Izle ABC")
        val catalog = LauncherState(apps = labels.mapIndexed { index, label -> TvApp("$index/A", label) })
        assertEquals(
            listOf("İzle", "Izle ABC", "İzle TV", "Birlikte izle"),
            searchApps(catalog, "  iZLe ").map { it.label }
        )
        assertEquals("Isı", searchApps(catalog, "ISI").single().label)
        assertEquals("Café", searchApps(catalog, "cafe").single().label)
    }

    @Test fun largeInputAndDuplicateLabelsHavePredictableOrder() {
        val ids = (0 until 1_000).map { "pkg/Activity$it" }
        val catalog = LauncherState(apps = ids.reversed().map { TvApp(it, "Music") })
        assertEquals(ids.sorted(), searchApps(catalog, "music").map { it.id })
        assertEquals(ids.size, visibleApps(catalog).size)
    }
}
