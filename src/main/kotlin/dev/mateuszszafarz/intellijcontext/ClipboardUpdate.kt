package dev.mateuszszafarz.intellijcontext

/**
 * Clipboard text written by the plugin and the number of entries (paths or excerpts) in it. Remembering the last series
 * tells an append whether the clipboard still holds it or something else has been copied since.
 */
data class ClipboardSeries(val text: String, val entries: Int)

/** What a copy or an append does: the series to put on the clipboard (`null` leaves it unchanged) and a confirmation. */
data class ClipboardUpdate(val series: ClipboardSeries?, val message: String) {

    companion object {

        /** A copy replaces the clipboard contents and starts a new series. */
        fun replace(entry: String) = ClipboardUpdate(ClipboardSeries(entry, 1), COPIED)

        /**
         * Appends [entry] to the [clipboard] text on a new line, unless the clipboard already contains it as whole lines.
         * The entry count continues [last] when the clipboard still holds it; otherwise the entry lands on text copied
         * elsewhere, and the message says so.
         */
        fun append(clipboard: String?, entry: String, last: ClipboardSeries?): ClipboardUpdate {
            val current = clipboard.orEmpty()
            return when {
                current.isEmpty() -> replace(entry)
                "\n$entry\n" in "\n$current\n" -> ClipboardUpdate(null, "Already in clipboard")
                else -> {
                    val text = if (current.endsWith('\n')) current + entry else "$current\n$entry"
                    if (last != null && current == last.text) {
                        val entries = last.entries + 1
                        ClipboardUpdate(ClipboardSeries(text, entries), "Appended to clipboard: $entries entries")
                    } else {
                        ClipboardUpdate(ClipboardSeries(text, 1), "Appended to existing clipboard text")
                    }
                }
            }
        }

        private const val COPIED = "Copied to clipboard"
    }
}
