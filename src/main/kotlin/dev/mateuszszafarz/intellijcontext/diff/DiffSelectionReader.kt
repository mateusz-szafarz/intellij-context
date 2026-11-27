package dev.mateuszszafarz.intellijcontext.diff

import com.intellij.diff.DiffVcsDataKeys
import com.intellij.diff.contents.DocumentContent
import com.intellij.diff.tools.fragmented.UnifiedDiffViewer
import com.intellij.diff.tools.util.DiffDataKeys
import com.intellij.diff.tools.util.side.OnesideTextDiffViewer
import com.intellij.diff.tools.util.side.TwosideTextDiffViewer
import com.intellij.diff.util.Side
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.fileEditor.FileDocumentManager
import dev.mateuszszafarz.intellijcontext.EditorSelection
import dev.mateuszszafarz.intellijcontext.lineSelection

/** What to copy from a diff viewer, or why nothing can be copied. */
sealed interface DiffCopy {

    /** [revision] is set when the lines come from a historical version of the file, not from the file on disk. */
    data class Source(val path: String, val revision: String?, val selection: EditorSelection?) : DiffCopy

    data class Refused(val message: String) : DiffCopy
}

/**
 * Resolves the file and lines behind an editor of a diff viewer. The diff editors show documents that are not the
 * file on disk: the unified view interleaves both versions in one document, and the old side (or both sides, when two
 * revisions are compared) holds the file at a VCS revision.
 */
object DiffSelectionReader {

    /** `null` when the event does not come from an editor of a text diff viewer. */
    fun read(e: AnActionEvent): DiffCopy? {
        val viewer = e.getData(DiffDataKeys.DIFF_VIEWER) ?: return null
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return null
        return when (viewer) {
            is UnifiedDiffViewer -> if (editor == viewer.editor) readUnified(viewer, editor) else null
            is TwosideTextDiffViewer -> Side.entries.firstOrNull { viewer.getEditor(it) == editor }
                ?.let { source(viewer.getContent(it), editor.lineSelection()) }
            is OnesideTextDiffViewer -> if (editor == viewer.editor) source(viewer.content, editor.lineSelection()) else null
            else -> null
        }
    }

    private fun readUnified(viewer: UnifiedDiffViewer, editor: Editor): DiffCopy? {
        val selection = editor.lineSelection()
        val lines = if (selection != null) {
            (selection.startLine - 1)..(selection.endLine - 1)
        } else {
            editor.caretModel.logicalPosition.line.let { it..it }
        }
        val unifiedLines = lines.map {
            UnifiedLine(viewer.transferLineFromOnesideStrict(Side.LEFT, it), viewer.transferLineFromOnesideStrict(Side.RIGHT, it))
        }
        return when (val mapped = UnifiedSelectionMapper.map(unifiedLines)) {
            null -> null
            UnifiedSelection.BothVersions -> DiffCopy.Refused("Selection spans both versions")
            is UnifiedSelection.Lines -> {
                val side = if (mapped.side == DiffSide.OLD) Side.LEFT else Side.RIGHT
                source(viewer.getContent(side), selection?.copy(startLine = mapped.startLine, endLine = mapped.endLine))
            }
        }
    }

    /** A revision recorded by the VCS comes first; otherwise the content must be the document of a file on disk. */
    private fun source(content: DocumentContent, selection: EditorSelection?): DiffCopy {
        content.getUserData(DiffVcsDataKeys.REVISION_INFO)?.let {
            return DiffCopy.Source(it.first.path, it.second.asString(), selection)
        }
        val file = FileDocumentManager.getInstance().getFile(content.document)
        if (file != null && file.isInLocalFileSystem) return DiffCopy.Source(file.path, null, selection)
        return DiffCopy.Refused("Unknown file version")
    }
}
