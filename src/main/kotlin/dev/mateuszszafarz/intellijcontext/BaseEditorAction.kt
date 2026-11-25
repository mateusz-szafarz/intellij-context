package dev.mateuszszafarz.intellijcontext

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.editor.Document
import com.intellij.openapi.ide.CopyPasteManager
import java.awt.datatransfer.StringSelection

data class EditorSelection(val startLine: Int, val endLine: Int, val text: String?)

abstract class BaseEditorAction : AnAction() {

    override fun getActionUpdateThread() = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val editor = e.getData(CommonDataKeys.EDITOR)
        val virtualFile = e.getData(CommonDataKeys.VIRTUAL_FILE)
        e.presentation.isEnabledAndVisible =
            (editor != null && virtualFile != null) || PreviewSelectionReader.getInstance()?.isAvailable(e) == true
    }

    override fun actionPerformed(e: AnActionEvent) {
        val previewReader = PreviewSelectionReader.getInstance()
        if (previewReader != null && previewReader.read(e) { path, selection -> copy(format(path, selection)) }) return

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

        copy(format(virtualFile.path, selection))
    }

    protected abstract fun format(path: String, selection: EditorSelection?): String

    private fun copy(text: String) = CopyPasteManager.getInstance().setContents(StringSelection(text))

    private fun resolveEndLine(document: Document, selectionEnd: Int): Int {
        val lineZeroBased = document.getLineNumber(selectionEnd)
        return if (selectionEnd == document.getLineStartOffset(lineZeroBased) && lineZeroBased > 0) {
            lineZeroBased // previous line, already 1-based
        } else {
            lineZeroBased + 1
        }
    }
}
