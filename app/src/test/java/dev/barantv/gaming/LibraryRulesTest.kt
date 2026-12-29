package dev.barantv.gaming

import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryRulesTest {
    private fun v4(a: Int, b: Int, c: Int, d: Int) = listOf(a, b, c, d).joinToString(".")
    private fun host(index: Int) = GamingEvent.SaveHost(null, "PC $index", v4(10, 20, 30, index))

    @Test fun onlyCanonicalNumericPrivateHostAddressesAreAccepted() {
        for (allowed in listOf(
            v4(10, 0, 0, 1), v4(10, 255, 255, 254), v4(172, 16, 0, 1),
            v4(172, 31, 255, 254), v4(192, 168, 0, 1), v4(192, 168, 255, 254)
        )) assertTrue(isPrivateAddress(allowed))

        val base = host(7).address
        for (invalid in listOf(
            "", "localhost", "machine.local", "::1", "0", "2130706433", "0x0a000001",
            v4(0, 0, 0, 0), v4(127, 0, 0, 1), v4(169, 254, 1, 1),
            v4(172, 15, 255, 254), v4(172, 32, 0, 1), v4(192, 169, 1, 1),
            v4(10, 256, 0, 1), v4(10, 20, 30, 0), v4(10, 20, 30, 255),
            v4(224, 1, 1, 1), v4(100, 64, 1, 1), v4(255, 255, 255, 255),
            "0$base", "+$base", " $base", "$base ", "$base\n", "$base:80", "$base/24",
            "$base.", base.substringBeforeLast('.'), base.replace("30", "030"),
            base.replace("7", "٧"), base.replace("7", "0007"), base.replace("20", "")
        )) assertFalse(isPrivateAddress(invalid))
    }

    @Test fun errorsAreActionableWithoutEchoingUserDataAndStaleEditsAreRejected() {
        val library = Library().applyEdit(host(1))
        val address = host(1).address
        val invalid = listOf(
            host(2).copy(name = " pc 1 "), host(2).copy(address = address),
            host(2).copy(name = "   "), host(2).copy(name = "X".repeat(49)),
            host(2).copy(name = "PC\nName"), host(2).copy(address = "$address:8080"),
            host(2).copy(id = "missing"), GamingEvent.SelectHost("missing"),
            GamingEvent.RemoveHost("missing"), GamingEvent.Favorite("missing"),
            GamingEvent.RemoveGame("missing"), GamingEvent.SaveGame("missing", "Edited", null),
            GamingEvent.SaveGame(null, "One", "missing"), GamingEvent.SaveGame(null, "", null),
            GamingEvent.SaveGame(null, "X".repeat(97), null), GamingEvent.SaveGame(null, "one\ttwo", null)
        )
        for (change in invalid) {
            val error = assertThrows(IllegalArgumentException::class.java) { library.applyEdit(change) }
            assertEquals(library.validate(change), error.message)
            assertTrue(!error.message.isNullOrBlank())
            assertFalse(error.message.orEmpty().contains(address))
        }
        assertNull(library.validate(host(2).copy(name = "X".repeat(48))))
        assertNull(library.validate(GamingEvent.SaveGame(null, "x".repeat(96), null)))
    }

    @Test fun editingAndSelectingDoNotChangeCatalogIdentityOrOrder() {
        val pcs = Library().applyEdit(host(1)).applyEdit(host(2))
        val first = pcs.hosts.first().id
        val second = pcs.hosts.last().id
        assertEquals(second, pcs.selectedId)
        val games = pcs.applyEdit(GamingEvent.SaveGame(null, " One ", first))
            .applyEdit(GamingEvent.SaveGame(null, "One", second))
        val entry = games.games.first()
        assertEquals("One", entry.title)
        assertNotNull(games.validate(GamingEvent.SaveGame(null, "one", first)))
        val edited = games.applyEdit(host(3).copy(id = first))
            .applyEdit(GamingEvent.SaveGame(entry.id, "New name", first))
            .applyEdit(GamingEvent.Favorite(entry.id))
        assertEquals(games.games.map(Game::id), edited.games.map(Game::id))
        assertEquals(games.hosts.map(Host::id), edited.hosts.map(Host::id))
        assertEquals(second, edited.selectedId)
        assertEquals("New name", edited.game(entry.id)?.title)
        assertEquals(setOf(entry.id), edited.favorites)
        assertTrue(edited.applyEdit(GamingEvent.Favorite(entry.id)).favorites.isEmpty())
        assertEquals(first, edited.applyEdit(GamingEvent.SelectHost(first)).host?.id)
    }

    @Test fun localIdGenerationRetriesCollisionsAcrossHostsAndGames() {
        val first = UUID(0L, 1L)
        val second = UUID(0L, 2L)
        val library = Library().applyEdit(host(1)) { first }
        val attempts = listOf(first, second).iterator()
        val game = library.applyEdit(GamingEvent.SaveGame(null, "One", null)) { attempts.next() }
        assertEquals(second.toString(), game.games.single().id)
        assertNotEquals(game.host?.id, game.games.single().id)
        assertThrows(IllegalArgumentException::class.java) { game.applyEdit(host(2)) { second } }
    }

    @Test fun removingHostPreservesGamesAndPinsButNeverSelectsOrRebindsAnotherPc() {
        val pcs = Library().applyEdit(host(1)).applyEdit(host(2))
        val first = pcs.hosts.first().id
        val second = pcs.hosts.last().id
        val entry = pcs.applyEdit(GamingEvent.SaveGame(null, "One", second))
        val game = entry.games.single().id
        val saved = entry.applyEdit(GamingEvent.Favorite(game)).recordHandoff(game, second)
        assertEquals(second, saved.applyEdit(GamingEvent.RemoveHost(first)).selectedId)
        val orphan = saved.applyEdit(GamingEvent.RemoveHost(second))
        assertNull(orphan.selectedId)
        assertEquals(Game(game, "One"), orphan.game(game))
        assertEquals(setOf(game), orphan.favorites)
        assertTrue(orphan.recent.isEmpty())
        val selected = orphan.applyEdit(GamingEvent.SelectHost(first))
        assertEquals(selected, selected.recordHandoff(game, first))
        val bound = selected.applyEdit(GamingEvent.SaveGame(game, "One", first)).recordHandoff(game, first)
        assertEquals(listOf(game), bound.recent)
        val removed = bound.applyEdit(GamingEvent.RemoveGame(game))
        assertTrue(removed.games.isEmpty() && removed.favorites.isEmpty() && removed.recent.isEmpty())
    }

    @Test fun handoffsRequireCurrentMappingAndStayOrderedCappedAndUnique() {
        var library = Library().applyEdit(host(1)).applyEdit(host(2))
        val a = library.hosts.first().id
        val b = library.hosts.last().id
        repeat(15) { library = library.applyEdit(GamingEvent.SaveGame(null, "Title $it", b)) }
        val ids = library.games.map(Game::id)
        assertTrue(library.recent.isEmpty())
        assertEquals(library, library.recordHandoff(ids.first(), a))
        assertEquals(library, library.recordHandoff("unknown", b))
        val other = library.applyEdit(GamingEvent.SelectHost(a))
        assertEquals(other, other.recordHandoff(ids.first(), b))
        for (id in ids) library = library.recordHandoff(id, b)
        assertEquals(ids.reversed().take(10), library.recent)
        val moved = library.recordHandoff(ids[7], b)
        assertEquals(listOf(ids[7]) + (library.recent - ids[7]), moved.recent)
        val remapped = moved.applyEdit(GamingEvent.SaveGame(ids[7], "Title 7", a))
        assertFalse(ids[7] in remapped.recent)
        assertTrue(remapped.applyEdit(GamingEvent.ClearHistory).recent.isEmpty())
    }

    @Test fun catalogGrowthIsBoundedButEditsRemainPossibleAtCapacity() {
        var library = Library()
        repeat(16) { library = library.applyEdit(host(it + 1)) }
        assertNotNull(library.validate(host(17)))
        assertNull(library.validate(host(17).copy(id = library.hosts.first().id)))
        repeat(128) { library = library.applyEdit(GamingEvent.SaveGame(null, "Entry $it", null)) }
        assertNotNull(library.validate(GamingEvent.SaveGame(null, "Next", null)))
        assertNull(library.validate(GamingEvent.SaveGame(library.games.first().id, "Next", null)))
    }
}
