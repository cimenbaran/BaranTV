package dev.barantv.ui

private const val MAX_QUERY = 128

/** Cursor offsets are UTF-16 indices. Stepping never splits a supplementary code point. */
internal data class Edit(val text: String = "", val caret: Int = text.length) {
    private val previous: Int get() = if (caret == 0) 0 else text.offsetByCodePoints(caret, -1)
    private val next: Int get() = if (caret == text.length) caret else text.offsetByCodePoints(caret, 1)

    fun insert(value: String): Edit {
        if (text.length + value.length > MAX_QUERY) return this
        return Edit(text.substring(0, caret) + value + text.substring(caret), caret + value.length)
    }

    fun move(left: Boolean) = copy(caret = if (left) previous else next)
    fun backspace() = Edit(text.removeRange(previous, caret), previous)
    fun delete() = Edit(text.removeRange(caret, next), caret)
}

internal val keys = listOf(
    "qwertyuiop".map { it.toString() },
    "asdfghjkl".map { it.toString() },
    listOf("Shift", "z", "x", "c", "v", "b", "n", "m", "Backspace"),
    listOf("Symbols", "Space", "Left", "Right")
)
private val symbols = listOf(
    "1234567890".map { it.toString() },
    listOf("@", "#", "€", "%", "&", "-", "+", "(", ")"),
    listOf("ABC", ".", ",", "!", "?", "'", ":", "/", "Backspace")
)

internal fun keyLabel(key: String, numberMode: Boolean, shift: Boolean): String {
    if (key == "Symbols") return if (numberMode) "ABC" else "?123"
    if (key == "Shift" && numberMode) return "ABC"
    if (key.length != 1) return key
    if (numberMode) {
        val row = keys.indexOfFirst { key in it }
        return symbols[row][keys[row].indexOf(key)]
    }
    return if (shift) key.uppercase() else key
}

internal fun keyboardColumn(row: Int, column: Int, to: Int): Int = when {
    row == 2 && to == 3 -> when (column) {
        0 -> 0
        in 1..6 -> 1
        7 -> 2
        else -> 3
    }
    row == 3 && to == 2 -> listOf(0, 4, 7, 8)[column]
    else -> column.coerceIn(keys[to].indices)
}
