package dev.mateuszszafarz.intellijcontext.markdown

import dev.mateuszszafarz.intellijcontext.EditorSelection
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Source positions below are taken from the HTML the IntelliJ Markdown preview generates for [SOURCE]
 * (`md-src-pos` attributes), e.g. `<p md-src-pos="21..108"><span md-src-pos='21..35'>Paragraph with</span>
 * <strong md-src-pos="36..44">bold</strong> ...`.
 */
class PreviewSelectionMapperTest {

    @Nested
    inner class SourceRange {

        @Test
        fun `maps a paragraph selection to exact source characters`() {
            val start = PreviewPoint(21, 35, "Paragraph with", 10)
            val end = PreviewPoint(74, 94, "a second source line", 8)
            assertEquals("with **bold** and [a link](http://x.y) and\na second", select(start, end))
        }

        @Test
        fun `keeps the markup of a fully selected inline element`() {
            val start = PreviewPoint(36, 44, "bold", 0)
            val end = PreviewPoint(36, 44, "bold", 4)
            assertEquals("**bold**", select(start, end))
        }

        @Test
        fun `maps a selection inside an inline element to exact characters`() {
            val start = PreviewPoint(36, 44, "bold", 1)
            val end = PreviewPoint(36, 44, "bold", 3)
            assertEquals("ol", select(start, end))
        }

        @Test
        fun `does not add markup to a selection ending at the end of an element`() {
            // "link" selected in <a md-src-pos="49..69">a link</a>.
            val start = PreviewPoint(49, 69, "a link", 2)
            val end = PreviewPoint(49, 69, "a link", 6)
            assertEquals("link", select(start, end))
        }

        @Test
        fun `does not add markup to a selection starting at the start of an element`() {
            // "Title" selected in <h1 md-src-pos="0..19">Title with <code ...>, text before the marked <code>.
            val start = PreviewPoint(0, 13, "Title with ", 0)
            val end = PreviewPoint(0, 13, "Title with ", 5)
            assertEquals("Title", select(start, end))
        }

        @Test
        fun `maps list item text past the bullet marker`() {
            // Text directly in <li md-src-pos="110..135">, before the marked <em md-src-pos="127..135">.
            val start = PreviewPoint(110, 127, "list item with ", 5)
            val end = PreviewPoint(127, 135, "italic", 6)
            assertEquals("item with *italic*", select(start, end))
        }

        @Test
        fun `includes the heading marker when the selection starts at the heading`() {
            val start = PreviewPoint(0, 13, "Title with ", 0)
            val end = PreviewPoint(13, 19, "code", 4)
            assertEquals("# Title with `code`", select(start, end))
        }

        @Test
        fun `trims table cell padding`() {
            val start = PreviewPoint(172, 180, "cell 1", 0)
            val end = PreviewPoint(181, 189, "cell 2", 6)
            assertEquals("cell 1 | cell 2", select(start, end))
        }

        @Test
        fun `maps a character rendered from an entity to the whole entity`() {
            val start = PreviewPoint(95, 100, "&", 0)
            val end = PreviewPoint(95, 100, "&", 1)
            assertEquals("&amp;", select(start, end))
        }

        @Test
        fun `returns null for a whitespace-only selection`() {
            val start = PreviewPoint(21, 35, "Paragraph with", 14)
            val end = PreviewPoint(36, 44, "bold", 0)
            assertNull(PreviewSelectionMapper.sourceRange(SOURCE, start, end))
        }

        @Test
        fun `clamps positions outside the source`() {
            val start = PreviewPoint(181, 189, "cell 2", 0)
            val end = PreviewPoint(189, 400, "|", 1)
            assertEquals("cell 2 |", select(start, end))
        }

        private fun select(start: PreviewPoint, end: PreviewPoint): String {
            val range = PreviewSelectionMapper.sourceRange(SOURCE, start, end)!!
            return SOURCE.substring(range.start, range.end)
        }
    }

    @Nested
    inner class Selection {

        @Test
        fun `reports source lines and text of the selection`() {
            val selection = PreviewSelectionMapper.selection(SOURCE, "21,35,10,14,74,94,8\nParagraph witha second source line")
            assertEquals(EditorSelection(3, 4, "with **bold** and [a link](http://x.y) and\na second"), selection)
        }

        @Test
        fun `ends on the last selected line, not on the next one`() {
            // Selection ending at the very end of the paragraph, including its trailing newline.
            val selection = PreviewSelectionMapper.selection(SOURCE, "0,13,0,11,101,109,8\nTitle with entity.\n")
            assertEquals(1, selection!!.startLine)
            assertEquals(4, selection.endLine)
        }

        @Test
        fun `returns null for an empty message`() {
            assertNull(PreviewSelectionMapper.selection(SOURCE, ""))
        }
    }

    @Nested
    inner class Locate {

        private val window = "- list item with "
        private val text = "list item with "

        @Test
        fun `maps a start between words to the next word`() {
            assertEquals(7, PreviewSelectionMapper.locate(window, text, 4, isEnd = false, snapToWindow = true))
        }

        @Test
        fun `maps an end between words to the end of the previous word`() {
            assertEquals(6, PreviewSelectionMapper.locate(window, text, 4, isEnd = true, snapToWindow = true))
        }

        @Test
        fun `skips words that do not appear in the source`() {
            val window = "x &lt;y&gt; z"
            val text = "x <y> z"
            assertEquals(12, PreviewSelectionMapper.locate(window, text, 3, isEnd = false, snapToWindow = true))
            assertEquals(1, PreviewSelectionMapper.locate(window, text, 3, isEnd = true, snapToWindow = true))
        }
    }

    @Nested
    inner class Parse {

        @Test
        fun `parses both points`() {
            val (start, end) = PreviewSelectionMapper.parse("21,35,10,14,74,94,8\nParagraph witha second source line")!!
            assertEquals(PreviewPoint(21, 35, "Paragraph with", 10), start)
            assertEquals(PreviewPoint(74, 94, "a second source line", 8), end)
        }

        @Test
        fun `keeps separators inside texts`() {
            val (start, end) = PreviewSelectionMapper.parse("1,5,0,3,6,9,2\na,\nbc,d")!!
            assertEquals("a,\n", start.text)
            assertEquals("bc,d", end.text)
        }

        @Test
        fun `rejects malformed messages`() {
            assertNull(PreviewSelectionMapper.parse(""))
            assertNull(PreviewSelectionMapper.parse("1,2,3\nabc"))
            assertNull(PreviewSelectionMapper.parse("a,b,c,d,e,f,g\nabc"))
            assertNull(PreviewSelectionMapper.parse("1,2,0,9,3,4,0\nabc"))
        }
    }

    private companion object {
        val SOURCE = """
            |# Title with `code`
            |
            |Paragraph with **bold** and [a link](http://x.y) and
            |a second source line &amp; entity.
            |
            |- list item with *italic*
            |- second item
            |
            || a | b |
            ||---|---|
            || cell 1 | cell 2 |
            |
        """.trimMargin()
    }
}
