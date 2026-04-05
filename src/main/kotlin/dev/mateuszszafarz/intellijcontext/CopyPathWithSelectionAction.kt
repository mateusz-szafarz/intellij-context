package dev.mateuszszafarz.intellijcontext

class CopyPathWithSelectionAction : BaseEditorAction() {

    override fun format(path: String, selection: EditorSelection?) =
        ContextFormatter.formatPathWithSelection(path, selection?.startLine, selection?.endLine, selection?.text)
}
