package dev.barantv.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationTest {
    @Test fun clippedRowsNeverCountAsComplete() {
        assertEquals(1, scrollOrigin(target = 6, first = 0, complete = 6))
        assertEquals(5, scrollOrigin(target = 10, first = 4, complete = 6))
        assertEquals(2, scrollOrigin(target = 2, first = 3, complete = 6))
        assertEquals(6, scrollOrigin(target = 6, first = 0, complete = 0))
    }
    @Test fun diagonalWrapNeverOccursEvenInPartialRows() {
        for (total in listOf(1, 2, 6, 7, 21, 371)) {
            for (columns in 1..6) for (i in 0 until total) {
                val left = neighbor(i, total, columns, Direction.LEFT)
                val right = neighbor(i, total, columns, Direction.RIGHT)
                val up = neighbor(i, total, columns, Direction.UP)
                val down = neighbor(i, total, columns, Direction.DOWN)
                assertTrue(listOf(left, right, up, down).all { it in 0 until total })
                assertEquals(i / columns, left / columns)
                assertEquals(i / columns, right / columns)
                assertEquals(maxOf(0, i / columns - 1), up / columns)
                assertEquals(minOf((total - 1) / columns, i / columns + 1), down / columns)
                assertEquals(if (i % columns == 0) i else i - 1, left)
                assertEquals(if (i % columns == columns - 1 || i == total - 1) i else i + 1, right)
            }
        }
    }

    @Test fun sortPreservesStableIdentityAndRemovalUsesNearestNeighbor() {
        val selected = Place("C", 2)
        assertEquals("C", fallback(selected, listOf("C", "A", "B"), "empty"))
        assertEquals("B", fallback(selected, listOf("A", "B"), "empty"))
        assertEquals("D", fallback(selected, listOf("A", "B", "D", "E"), "empty"))
        assertEquals("empty", fallback(selected, emptyList(), "empty"))
    }

    @Test fun canceledReorderCannotMutateRealOrder() {
        val favorites = listOf("one", "two", "three")
        assertSame(favorites, shiftFavorite(favorites, "missing", 1))
        assertSame(favorites, shiftFavorite(favorites, "one", -1))
        val draft = shiftFavorite(favorites, "one", 1)
        assertEquals(listOf("two", "one", "three"), draft)
        assertEquals(listOf("one", "two", "three"), favorites)
        assertEquals(favorites, shiftFavorite(draft, "one", -1))
    }
}
