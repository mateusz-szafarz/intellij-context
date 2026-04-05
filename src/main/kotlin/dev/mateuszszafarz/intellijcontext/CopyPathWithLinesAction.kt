package dev.mateuszszafarz.intellijcontext

class CopyPathWithLinesAction : BaseEditorAction() {

    override fun format(path: String, selection: EditorSelection?) =
        ContextFormatter.formatPathWithLines(path, selection?.startLine, selection?.endLine)
}
