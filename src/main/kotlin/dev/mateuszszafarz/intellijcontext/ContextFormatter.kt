package dev.mateuszszafarz.intellijcontext

/**
 * Formats path references and excerpts. A [revision] marks a historical version of the file (such as the old side of
 * a diff): the line numbers refer to that version, not to the file on disk.
 */
object ContextFormatter {

    fun formatPathWithLines(path: String, startLine: Int?, endLine: Int?, revision: String? = null): String {
        val pathWithLines = pathWithLines(path, startLine, endLine)
        return if (revision == null) pathWithLines else "$pathWithLines (revision $revision)"
    }

    fun formatPathWithSelection(
        path: String,
        startLine: Int?,
        endLine: Int?,
        selectedText: String?,
        revision: String? = null,
    ): String {
        if (selectedText == null) return formatPathWithLines(path, startLine, endLine, revision)
        val pathWithLines = pathWithLines(path, startLine, endLine)
        return if (revision == null) {
            "<file-excerpt path=\"$pathWithLines\">\n$selectedText\n</file-excerpt>"
        } else {
            "<file-revision-excerpt path=\"$pathWithLines\" revision=\"$revision\">\n$selectedText\n</file-revision-excerpt>"
        }
    }

    private fun pathWithLines(path: String, startLine: Int?, endLine: Int?): String = when {
        startLine == null -> path
        startLine == endLine -> "$path:$startLine"
        else -> "$path:$startLine-$endLine"
    }
}
