package dev.barantv.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchInputTest {
    @Test fun insertAndRemoveAtCursor() {
        val middle = Edit("ac").move(left = true).insert("b")
        assertEquals(Edit("abc", 2), middle)
        assertEquals(Edit("ac", 1), middle.backspace())
        assertEquals(Edit("ab", 2), middle.delete())
        assertEquals(Edit(), Edit().move(left = true).backspace().delete())
    }

    @Test fun supplementaryCharactersStayWhole() {
        val cat = String(Character.toChars(0x1F408))
        val text = Edit("a" + cat + "b")
        assertEquals(Edit("ab", 1), text.move(true).backspace())
        assertEquals(Edit("ab", 1), text.move(true).move(true).delete())
        assertEquals(text, text.move(true).move(true).move(false).move(false))
        assertEquals(127, Edit("x".repeat(127)).insert(cat).text.length)
    }

    @Test fun everyRowSupportsSafeDirectionsAndSwitches() {
        assertEquals("G", keyLabel("g", numberMode = false, shift = true))
        assertEquals("1", keyLabel("q", numberMode = true, shift = false))
        assertEquals("Backspace", keyLabel("Backspace", numberMode = true, shift = false))
        keys.forEachIndexed { row, entries ->
            entries.forEachIndexed { index, key ->
                assertTrue(keyLabel(key, true, false).isNotEmpty())
                listOf(row - 1, row + 1).filter { it in keys.indices }.forEach { target ->
                    assertTrue(keyboardColumn(row, index, target) in keys[target].indices)
                }
            }
        }
    }
}
