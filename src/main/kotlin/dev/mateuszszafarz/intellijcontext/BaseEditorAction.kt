package dev.mateuszszafarz.intellijcontext

import com.intellij.codeInsight.hint.HintManager
import com.intellij.codeInsight.hint.HintUtil
import com.intellij.diff.tools.util.DiffDataKeys
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.ui.awt.RelativePoint
import dev.mateuszszafarz.intellijcontext.diff.DiffCopy
import dev.mateuszszafarz.intellijcontext.diff.DiffSelectionReader
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection

data class EditorSelection(val startLine: Int, val endLine: Int, val text: String?)

/** The selected lines (1-based) and text of the editor, or `null` when nothing is selected. */
fun Editor.lineSelection(): EditorSelection? {
    if (!selectionModel.hasSelection()) return null
    return EditorSelection(
        startLine = document.getLineNumber(selectionModel.selectionStart) + 1,
        endLine = resolveEndLine(document, selectionModel.selectionEnd),
        text = selectionModel.selectedText,
    )
}

/** 1-based; a selection ending at the start of a line does not include that line. */
private fun resolveEndLine(document: Document, selectionEnd: Int): Int {
    val lineZeroBased = document.getLineNumber(selectionEnd)
    return if (selectionEnd == document.getLineStartOffset(lineZeroBased) && lineZeroBased > 0) {
        lineZeroBased // previous line, already 1-based
    } else {
        lineZeroBased + 1
    }
}

/** Copies the formatted path or excerpt to the clipboard or, when [append] is set, appends it to the clipboard text. */
abstract class BaseEditorAction(private val append: Boolean) : AnAction() {

    override fun getActionUpdateThread() = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val editor = e.getData(CommonDataKeys.EDITOR)
        val virtualFile = e.getData(CommonDataKeys.VIRTUAL_FILE)
        val diffViewer = e.getData(DiffDataKeys.DIFF_VIEWER)
        e.presentation.isEnabledAndVisible =
            (editor != null && (virtualFile != null || diffViewer != null)) ||
                PreviewSelectionReader.getInstance()?.isAvailable(e) == true
    }

    override fun actionPerformed(e: AnActionEvent) {
        // Resolved now: the data context is no longer valid when the preview answers.
        val hintLocation = JBPopupFactory.getInstance().guessBestPopupLocation(e.dataContext)

        val previewReader = PreviewSelectionReader.getInstance()
        if (previewReader != null && previewReader.read(e) { path, selection -> copy(format(path, null, selection), hintLocation) }) return

        when (val diff = DiffSelectionReader.read(e)) {
            is DiffCopy.Source -> return copy(format(diff.path, diff.revision, diff.selection), hintLocation)
            is DiffCopy.Refused -> return showHint(diff.message, hintLocation)
            null -> Unit
        }

        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        val virtualFile = e.getData(CommonDataKeys.VIRTUAL_FILE) ?: return
        copy(format(virtualFile.path, null, editor.lineSelection()), hintLocation)
    }

    /** [revision] is set when the lines come from a historical version of the file. */
    protected abstract fun format(path: String, revision: String?, selection: EditorSelection?): String

    /** Called on the EDT, also for the preview's answer, so appends never interleave. */
    private fun copy(entry: String, hintLocation: RelativePoint) {
        val clipboard = CopyPasteManager.getInstance()
        val update = if (append) {
            ClipboardUpdate.append(clipboard.getContents<String>(DataFlavor.stringFlavor), entry, lastSeries)
        } else {
            ClipboardUpdate.replace(entry)
        }
        update.series?.let {
            clipboard.setContents(StringSelection(it.text))
            lastSeries = it
        }
        showHint(update.message, hintLocation)
    }

    private fun showHint(message: String, hintLocation: RelativePoint) {
        if (!hintLocation.component.isShowing) return
        HintManager.getInstance().showHint(
            HintUtil.createInformationLabel(message),
            hintLocation,
            HintManager.HIDE_BY_ANY_KEY or HintManager.HIDE_BY_ESCAPE or HintManager.HIDE_BY_OTHER_HINT,
            HINT_TIMEOUT_MS,
        )
    }

    private companion object {
        const val HINT_TIMEOUT_MS = 2500

        /** The clipboard is shared by all projects, and so is the series; accessed on the EDT only. */
        var lastSeries: ClipboardSeries? = null
    }
}
