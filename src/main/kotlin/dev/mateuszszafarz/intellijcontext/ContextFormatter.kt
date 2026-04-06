package dev.mateuszszafarz.intellijcontext

object ContextFormatter {

    fun formatPathWithLines(path: String, startLine: Int?, endLine: Int?): String {
        if (startLine == null) return path
        if (startLine == endLine) return "$path:$startLine"
        return "$path:$startLine-$endLine"
    }

    fun formatPathWithSelection(
        path: String,
        startLine: Int?,
        endLine: Int?,
        selectedText: String?,
    ): String {
        val pathWithLines = formatPathWithLines(path, startLine, endLine)
        if (selectedText == null) return pathWithLines
        return "<file-excerpt path=\"$pathWithLines\">\n$selectedText\n</file-excerpt>"
    }
}
