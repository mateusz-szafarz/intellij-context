package dev.mateuszszafarz.intellijcontext

open class CopyPathWithLinesAction(append: Boolean = false) : BaseEditorAction(append) {

    override fun format(path: String, selection: EditorSelection?) =
        ContextFormatter.formatPathWithLines(path, selection?.startLine, selection?.endLine)
}

class AppendPathWithLinesAction : CopyPathWithLinesAction(append = true)
