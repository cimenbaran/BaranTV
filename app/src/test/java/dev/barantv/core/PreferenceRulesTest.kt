package dev.barantv.core

import dev.barantv.Accent
import dev.barantv.Event
import dev.barantv.Prefs
import dev.barantv.Toggle
import dev.barantv.TvApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreferenceRulesTest {
    @Test fun orderIsAtomicAndStaleOrDuplicateReorderIsIgnored() {
        val initial = Prefs().applyEvent(Event.Favorite("a/A")).applyEvent(Event.Favorite("b/B"))
        assertEquals(listOf("a/A", "b/B"), initial.favorites)
        val ordered = initial.applyEvent(Event.Order(listOf("b/B", "a/A")))
        assertEquals(listOf("b/B", "a/A"), ordered.favorites)
        assertEquals(ordered, ordered.applyEvent(Event.Order(listOf("b/B", "b/B"))))
        val removed = ordered.applyEvent(Event.Favorite("a/A"))
        assertEquals(listOf("b/B"), removed.favorites)
        assertEquals(removed, removed.applyEvent(Event.Order(initial.favorites)))
    }

    @Test fun hidingRemovesFromFavoritesAndHistoryWithoutResurfacingAfterUnhide() {
        val initial = Prefs(favorites = listOf("a/A", "b/B"), recent = listOf("b/B", "a/A"))
        val hidden = initial.applyEvent(Event.Hide("b/B", true))
        assertEquals(listOf("a/A"), hidden.favorites)
        assertEquals(listOf("a/A"), hidden.recent)
        assertEquals(setOf("b/B"), hidden.hidden)
        assertEquals(hidden, hidden.applyEvent(Event.Favorite("b/B")))
        assertEquals(hidden, hidden.opened(Event.Open("b/B")))
        val shown = hidden.applyEvent(Event.Hide("b/B", false))
        assertEquals(hidden.copy(hidden = emptySet()), shown)
    }

    @Test fun failedOrEmptyCatalogKeepsChoicesForNextRefresh() {
        val prefs = Prefs(
            favorites = listOf("fav"), hidden = setOf("hidden"), recent = listOf("fav", "removed")
        )
        assertEquals(prefs, prefs.afterScan(null))
        assertEquals(prefs, prefs.afterScan(emptyList()))
        val after = prefs.afterScan(listOf(TvApp("fav", "Pinned"), TvApp("hidden", "Hidden")))
        assertEquals(prefs.copy(recent = listOf("fav")), after)
    }

    @Test fun reconcileDropsUnavailableDuplicateAndHiddenActivities() {
        val initial = Prefs(
            favorites = listOf("duplicate", "duplicate", "gone", "hidden"),
            hidden = setOf("hidden", "gone"),
            recent = listOf("gone", "hidden", "duplicate")
        )
        val normalized = initial.reconciled(setOf("duplicate", "hidden"))
        assertEquals(listOf("duplicate"), normalized.favorites)
        assertEquals(listOf("duplicate"), normalized.recent)
        assertEquals(setOf("hidden"), normalized.hidden)
        assertTrue("gone" in initial.reconciled().hidden)
    }

    @Test fun historiesAreBoundedUniqueAndRequireSuccessfulLaunchOrSubmit() {
        val request = Event.Open("a/A", "Test")
        assertEquals(Prefs(), Prefs().applyEvent(request))
        var current = Prefs()
        repeat(15) { current = current.opened(Event.Open("pkg/$it", "Test $it")) }
        current = current.opened(Event.Open("pkg/8", "  tEst   8  "))
        assertEquals(10, current.recent.size)
        assertEquals("pkg/8", current.recent.first())
        assertEquals(10, current.recent.distinct().size)
        assertEquals(10, current.searches.size)
        assertEquals("tEst 8", current.searches.first())
        assertEquals(10, current.searches.distinctBy { it.searchKey() }.size)
        assertEquals(current, current.applyEvent(Event.Submit("   ")))
        val off = current.applyEvent(Event.SetToggle(Toggle.SEARCH_HISTORY, false))
        assertEquals(off, off.applyEvent(Event.Submit("ignored")))
        assertEquals(off.searches, off.opened(request).searches)
        assertTrue(current.applyEvent(Event.ClearRecent).recent.isEmpty())
        assertTrue(current.applyEvent(Event.ClearSearches).searches.isEmpty())
    }

    @Test fun reduceMotionOverridesAnimationAndResetRestoresEveryField() {
        val changed = Prefs(
            listOf("a/A"), setOf("h/H"), listOf("a/A"), listOf("hello"), Accent.GREEN
        ).applyEvent(Event.SetToggle(Toggle.REDUCE_MOTION, true))
        assertFalse(changed.animate)
        assertTrue(Toggle.FOCUS_ANIMATION in changed)
        assertEquals(Prefs(), changed.applyEvent(Event.Reset))
        assertTrue(changed.applyEvent(Event.SetToggle(Toggle.REDUCE_MOTION, false)).animate)
    }
}
