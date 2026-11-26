package dev.mateuszszafarz.intellijcontext

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ClipboardUpdateTest {

    private val excerptA = ContextFormatter.formatPathWithSelection("/src/A.kt", 3, 4, "val a = 1\nval b = 2")
    private val excerptB = ContextFormatter.formatPathWithSelection("/src/B.kt", 10, 10, "fun b() = Unit")

    @Nested
    inner class Replace {

        @Test
        fun `starts a series with one entry`() {
            val update = ClipboardUpdate.replace(excerptA)
            assertEquals(ClipboardSeries(excerptA, 1), update.series)
            assertEquals("Copied to clipboard", update.message)
        }
    }

    @Nested
    inner class Append {

        @Test
        fun `appends an excerpt on a new line and continues the series`() {
            val update = ClipboardUpdate.append(excerptA, excerptB, ClipboardSeries(excerptA, 1))
            assertEquals(ClipboardSeries("$excerptA\n$excerptB", 2), update.series)
            assertEquals("Appended to clipboard: 2 entries", update.message)
        }

        @Test
        fun `builds a list of paths`() {
            val first = ClipboardUpdate.replace("/src/A.kt:3-4").series
            val second = ClipboardUpdate.append(first?.text, "/src/B.kt:10", first).series
            val third = ClipboardUpdate.append(second?.text, "/src/C.kt", second)
            assertEquals(ClipboardSeries("/src/A.kt:3-4\n/src/B.kt:10\n/src/C.kt", 3), third.series)
            assertEquals("Appended to clipboard: 3 entries", third.message)
        }

        @Test
        fun `copies the entry when the clipboard is empty`() {
            assertEquals(ClipboardUpdate.replace(excerptA), ClipboardUpdate.append(null, excerptA, null))
            assertEquals(ClipboardUpdate.replace(excerptA), ClipboardUpdate.append("", excerptA, null))
        }

        @Test
        fun `does not add a second newline after a trailing one`() {
            val update = ClipboardUpdate.append("Explain this:\n", excerptA, null)
            assertEquals("Explain this:\n$excerptA", update.series?.text)
        }

        @Test
        fun `appends to text copied elsewhere and says so`() {
            val update = ClipboardUpdate.append("someVariable", excerptB, ClipboardSeries(excerptA, 1))
            assertEquals(ClipboardSeries("someVariable\n$excerptB", 1), update.series)
            assertEquals("Appended to existing clipboard text", update.message)
        }

        @Test
        fun `counts entries again after appending to text copied elsewhere`() {
            val first = ClipboardUpdate.append("Explain this:", excerptA, null).series
            val update = ClipboardUpdate.append(first?.text, excerptB, first)
            assertEquals(ClipboardSeries("Explain this:\n$excerptA\n$excerptB", 2), update.series)
        }

        @Test
        fun `skips an entry the clipboard already contains`() {
            val update = ClipboardUpdate.append("$excerptA\n$excerptB", excerptA, ClipboardSeries("$excerptA\n$excerptB", 2))
            assertNull(update.series)
            assertEquals("Already in clipboard", update.message)
        }

        @Test
        fun `compares whole lines when looking for duplicates`() {
            val update = ClipboardUpdate.append("/src/A.kt:22-48", "/src/A.kt:22", ClipboardSeries("/src/A.kt:22-48", 1))
            assertEquals("/src/A.kt:22-48\n/src/A.kt:22", update.series?.text)
        }
    }
}
