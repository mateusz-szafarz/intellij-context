package dev.mateuszszafarz.intellijcontext

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ContextFormatterTest {

    @Nested
    inner class FormatPathWithLines {

        @Test
        fun `returns path only when no selection`() {
            val result = ContextFormatter.formatPathWithLines("/src/main/App.kt", null, null)
            assertEquals("/src/main/App.kt", result)
        }

        @Test
        fun `returns path with single line number`() {
            val result = ContextFormatter.formatPathWithLines("/src/main/App.kt", 22, 22)
            assertEquals("/src/main/App.kt:22", result)
        }

        @Test
        fun `returns path with line range`() {
            val result = ContextFormatter.formatPathWithLines("/src/main/App.kt", 22, 48)
            assertEquals("/src/main/App.kt:22-48", result)
        }
    }

    @Nested
    inner class FormatPathWithSelection {

        @Test
        fun `returns path only when no selection`() {
            val result = ContextFormatter.formatPathWithSelection("/src/main/App.kt", null, null, null)
            assertEquals("/src/main/App.kt", result)
        }

        @Test
        fun `returns path with single line and quoted text`() {
            val result = ContextFormatter.formatPathWithSelection(
                "/src/main/App.kt", 22, 22, "val x = 1"
            )
            val expected = """
                <file-excerpt path="/src/main/App.kt:22">
                val x = 1
                </file-excerpt>
            """.trimIndent()
            assertEquals(expected, result)
        }

        @Test
        fun `returns path with line range and quoted text`() {
            val selectedText = "val result = someFunction()\n  .map(transform)\n  .filter(isValid)"
            val result = ContextFormatter.formatPathWithSelection(
                "/src/main/App.kt", 22, 24, selectedText
            )
            val expected = """
                <file-excerpt path="/src/main/App.kt:22-24">
                val result = someFunction()
                  .map(transform)
                  .filter(isValid)
                </file-excerpt>
            """.trimIndent()
            assertEquals(expected, result)
        }

        @Test
        fun `returns path with lines when selected text is null`() {
            val result = ContextFormatter.formatPathWithSelection("/src/main/App.kt", 5, 10, null)
            assertEquals("/src/main/App.kt:5-10", result)
        }
    }

    @Nested
    inner class HistoricalRevision {

        private val revision = "3f9c2e1a7b"

        @Test
        fun `marks the revision after the path`() {
            assertEquals("/src/main/App.kt (revision $revision)", ContextFormatter.formatPathWithLines("/src/main/App.kt", null, null, revision))
        }

        @Test
        fun `marks the revision after the line range`() {
            assertEquals("/src/main/App.kt:5-10 (revision $revision)", ContextFormatter.formatPathWithLines("/src/main/App.kt", 5, 10, revision))
        }

        @Test
        fun `quotes the text in a revision excerpt`() {
            val result = ContextFormatter.formatPathWithSelection("/src/main/App.kt", 22, 23, "val x = 1\nval y = 2", revision)
            val expected = """
                <file-revision-excerpt path="/src/main/App.kt:22-23" revision="$revision">
                val x = 1
                val y = 2
                </file-revision-excerpt>
            """.trimIndent()
            assertEquals(expected, result)
        }

        @Test
        fun `marks the revision when selected text is null`() {
            assertEquals("/src/main/App.kt:7 (revision $revision)", ContextFormatter.formatPathWithSelection("/src/main/App.kt", 7, 7, null, revision))
        }
    }
}
