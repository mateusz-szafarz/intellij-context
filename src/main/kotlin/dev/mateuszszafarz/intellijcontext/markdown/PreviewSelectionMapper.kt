package dev.mateuszszafarz.intellijcontext.markdown

import dev.mateuszszafarz.intellijcontext.EditorSelection

/**
 * One end of a selection in the Markdown preview, as reported by `read-selection.js`.
 *
 * The preview marks rendered elements with the source range they were generated from. A point is described by the
 * narrowest such range around it ([from] until [to] in the Markdown source), the text rendered from that range, and
 * the position of the point within that text.
 */
data class PreviewPoint(val from: Int, val to: Int, val text: String, val index: Int)

/** A `[start, end)` range of the Markdown source. */
data class SourceRange(val start: Int, val end: Int)

/** Maps a selection made in the rendered Markdown preview back to a range of the Markdown source. */
object PreviewSelectionMapper {

    private val WORD = Regex("\\S+")

    /**
     * Selection in [source] described by a `read-selection.js` [message];
     * `null` when nothing is selected or the selection cannot be mapped.
     */
    fun selection(source: CharSequence, message: String): EditorSelection? {
        val (start, end) = parse(message) ?: return null
        val range = sourceRange(source, start, end) ?: return null
        return EditorSelection(
            startLine = lineOf(source, range.start),
            endLine = lineOf(source, range.end - 1), // the range ends with a non-whitespace character
            text = source.substring(range.start, range.end),
        )
    }

    private fun lineOf(source: CharSequence, offset: Int) = 1 + (0 until offset).count { source[it] == '\n' }

    /**
     * Parses the message posted by `read-selection.js`:
     * `from,to,index,textLength,from,to,index` (start then end point), a newline, then both texts concatenated.
     * An empty message means there is no selection.
     */
    fun parse(message: String): Pair<PreviewPoint, PreviewPoint>? {
        val newline = message.indexOf('\n')
        if (newline < 0) return null
        val numbers = message.substring(0, newline).split(',').map { it.toIntOrNull() ?: return null }
        if (numbers.size != 7) return null
        val texts = message.substring(newline + 1)
        val startTextLength = numbers[3]
        if (startTextLength !in 0..texts.length) return null
        val start = PreviewPoint(numbers[0], numbers[1], texts.substring(0, startTextLength), numbers[2])
        val end = PreviewPoint(numbers[4], numbers[5], texts.substring(startTextLength), numbers[6])
        return start to end
    }

    /**
     * Source range between [start] and [end], without leading and trailing whitespace; `null` if nothing is left.
     *
     * When the selection covers a whole element or crosses its boundary, the element's markup is kept (`**bold**`,
     * `[a link](url)`, `# Title`). A selection strictly inside one element maps to the selected characters only.
     */
    fun sourceRange(source: CharSequence, start: PreviewPoint, end: PreviewPoint): SourceRange? {
        val sameElement = start.from == end.from && start.to == end.to
        val snapStart = !sameElement || end.index >= end.text.length
        val snapEnd = !sameElement || start.index <= 0
        var startOffset = offsetOf(source, start, isEnd = false, snapStart)
        var endOffset = maxOf(offsetOf(source, end, isEnd = true, snapEnd), startOffset)
        while (startOffset < endOffset && source[startOffset].isWhitespace()) startOffset++
        while (endOffset > startOffset && source[endOffset - 1].isWhitespace()) endOffset--
        return if (startOffset < endOffset) SourceRange(startOffset, endOffset) else null
    }

    private fun offsetOf(source: CharSequence, point: PreviewPoint, isEnd: Boolean, snapToWindow: Boolean): Int {
        val windowStart = point.from.coerceIn(0, source.length)
        val windowEnd = point.to.coerceIn(windowStart, source.length)
        val window = source.subSequence(windowStart, windowEnd)
        return windowStart + locate(window, point.text, point.index.coerceIn(0, point.text.length), isEnd, snapToWindow)
    }

    /**
     * Offset in [window] (Markdown source) of position [index] in [text] (the text rendered from that source).
     *
     * Rendered text is the source without markup (`**`, `[`, `- `, `|`, ...), so its words appear in the source in the
     * same order. Words are matched one by one; a position inside a matched word maps exactly, a position between words
     * maps to the nearest matched word on the selected side. With [snapToWindow], a point at the very start or end of
     * [text] maps to the start or end of [window], i.e. includes the surrounding markup.
     */
    internal fun locate(window: CharSequence, text: String, index: Int, isEnd: Boolean, snapToWindow: Boolean): Int {
        if (window.contentEquals(text)) return index
        if (snapToWindow && index == 0) return 0
        if (snapToWindow && index == text.length) return window.length

        var cursor = 0
        var afterPrevious = 0
        for (word in WORD.findAll(text)) {
            val found = window.indexOf(word.value, cursor)
            if (found < 0) continue
            val wordStart = word.range.first
            val wordEnd = word.range.last + 1
            when {
                index in wordStart until wordEnd -> return found + (index - wordStart)
                wordEnd <= index -> afterPrevious = found + word.value.length
                else -> return if (isEnd) afterPrevious else found
            }
            cursor = found + word.value.length
        }
        return if (isEnd) afterPrevious else window.length
    }
}
