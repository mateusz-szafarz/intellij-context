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
                /src/main/App.kt:22
                <file-selection>
                val x = 1
                </file-selection>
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
                /src/main/App.kt:22-24
                <file-selection>
                val result = someFunction()
                  .map(transform)
                  .filter(isValid)
                </file-selection>
            """.trimIndent()
            assertEquals(expected, result)
        }

        @Test
        fun `returns path with lines when selected text is null`() {
            val result = ContextFormatter.formatPathWithSelection("/src/main/App.kt", 5, 10, null)
            assertEquals("/src/main/App.kt:5-10", result)
        }
    }
}
