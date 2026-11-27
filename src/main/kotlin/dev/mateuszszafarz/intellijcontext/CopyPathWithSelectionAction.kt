package dev.mateuszszafarz.intellijcontext

open class CopyPathWithSelectionAction(append: Boolean = false) : BaseEditorAction(append) {

    override fun format(path: String, revision: String?, selection: EditorSelection?) =
        ContextFormatter.formatPathWithSelection(path, selection?.startLine, selection?.endLine, selection?.text, revision)
}

class AppendPathWithSelectionAction : CopyPathWithSelectionAction(append = true)
