package dev.mateuszszafarz.intellijcontext

import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.application.ApplicationManager

/**
 * Reads the selection from a rendered preview (such as the Markdown preview), where the data context has no usable
 * editor selection. Implementations are registered only when the plugin providing the preview is enabled.
 */
interface PreviewSelectionReader {

    /** Whether the event comes from an editor that can show a preview this reader understands. Cheap enough for `update`. */
    fun isAvailable(e: AnActionEvent): Boolean

    /**
     * Starts reading the selection if the event comes from a focused preview and returns `true`; returns `false`
     * otherwise. [onResult] is called later on the EDT with the file path and the selection (`null` when nothing is
     * selected or the selection cannot be mapped to the source).
     */
    fun read(e: AnActionEvent, onResult: (path: String, selection: EditorSelection?) -> Unit): Boolean

    companion object {
        fun getInstance(): PreviewSelectionReader? =
            ApplicationManager.getApplication().getService(PreviewSelectionReader::class.java)
    }
}
