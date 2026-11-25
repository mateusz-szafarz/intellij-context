package dev.mateuszszafarz.intellijcontext

import com.intellij.codeInsight.hint.HintManager
import com.intellij.codeInsight.hint.HintUtil
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.editor.Document
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.ui.popup.JBPopupFactory
import com.intellij.ui.awt.RelativePoint
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection

data class EditorSelection(val startLine: Int, val endLine: Int, val text: String?)

/** Copies the formatted path or excerpt to the clipboard or, when [append] is set, appends it to the clipboard text. */
abstract class BaseEditorAction(private val append: Boolean) : AnAction() {

    override fun getActionUpdateThread() = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val editor = e.getData(CommonDataKeys.EDITOR)
        val virtualFile = e.getData(CommonDataKeys.VIRTUAL_FILE)
        e.presentation.isEnabledAndVisible =
            (editor != null && virtualFile != null) || PreviewSelectionReader.getInstance()?.isAvailable(e) == true
    }

    override fun actionPerformed(e: AnActionEvent) {
        // Resolved now: the data context is no longer valid when the preview answers.
        val hintLocation = JBPopupFactory.getInstance().guessBestPopupLocation(e.dataContext)

        val previewReader = PreviewSelectionReader.getInstance()
        if (previewReader != null && previewReader.read(e) { path, selection -> copy(format(path, selection), hintLocation) }) return

        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        val virtualFile = e.getData(CommonDataKeys.VIRTUAL_FILE) ?: return

        val selectionModel = editor.selectionModel
        val selection = if (selectionModel.hasSelection()) {
            val document = editor.document
            EditorSelection(
                startLine = document.getLineNumber(selectionModel.selectionStart) + 1,
                endLine = resolveEndLine(document, selectionModel.selectionEnd),
                text = selectionModel.selectedText,
            )
        } else null

        copy(format(virtualFile.path, selection), hintLocation)
    }

    protected abstract fun format(path: String, selection: EditorSelection?): String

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
        if (hintLocation.component.isShowing) {
            HintManager.getInstance().showHint(
                HintUtil.createInformationLabel(update.message),
                hintLocation,
                HintManager.HIDE_BY_ANY_KEY or HintManager.HIDE_BY_ESCAPE or HintManager.HIDE_BY_OTHER_HINT,
                HINT_TIMEOUT_MS,
            )
        }
    }

    private fun resolveEndLine(document: Document, selectionEnd: Int): Int {
        val lineZeroBased = document.getLineNumber(selectionEnd)
        return if (selectionEnd == document.getLineStartOffset(lineZeroBased) && lineZeroBased > 0) {
            lineZeroBased // previous line, already 1-based
        } else {
            lineZeroBased + 1
        }
    }

    private companion object {
        const val HINT_TIMEOUT_MS = 2500

        /** The clipboard is shared by all projects, and so is the series; accessed on the EDT only. */
        var lastSeries: ClipboardSeries? = null
    }
}
