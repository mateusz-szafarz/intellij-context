package dev.mateuszszafarz.intellijcontext

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.editor.Document
import com.intellij.openapi.ide.CopyPasteManager
import java.awt.datatransfer.StringSelection

class CopyPathWithSelectionAction : AnAction() {

    override fun getActionUpdateThread() = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val editor = e.getData(CommonDataKeys.EDITOR)
        val virtualFile = e.getData(CommonDataKeys.VIRTUAL_FILE)
        e.presentation.isEnabledAndVisible = editor != null && virtualFile != null
    }

    override fun actionPerformed(e: AnActionEvent) {
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        val virtualFile = e.getData(CommonDataKeys.VIRTUAL_FILE) ?: return

        val document = editor.document
        val selectionModel = editor.selectionModel

        val startLine: Int?
        val endLine: Int?
        val selectedText: String?

        if (selectionModel.hasSelection()) {
            startLine = document.getLineNumber(selectionModel.selectionStart) + 1
            endLine = resolveEndLine(document, selectionModel.selectionEnd)
            selectedText = selectionModel.selectedText
        } else {
            startLine = null
            endLine = null
            selectedText = null
        }

        val result = ContextFormatter.formatPathWithSelection(virtualFile.path, startLine, endLine, selectedText)
        CopyPasteManager.getInstance().setContents(StringSelection(result))
    }

    private fun resolveEndLine(document: Document, selectionEnd: Int): Int {
        val lineZeroBased = document.getLineNumber(selectionEnd)
        return if (selectionEnd == document.getLineStartOffset(lineZeroBased) && lineZeroBased > 0) {
            lineZeroBased
        } else {
            lineZeroBased + 1
        }
    }
}
