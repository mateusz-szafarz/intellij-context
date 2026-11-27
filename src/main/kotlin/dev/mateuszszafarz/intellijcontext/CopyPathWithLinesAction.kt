package dev.mateuszszafarz.intellijcontext

open class CopyPathWithLinesAction(append: Boolean = false) : BaseEditorAction(append) {

    override fun format(path: String, revision: String?, selection: EditorSelection?) =
        ContextFormatter.formatPathWithLines(path, selection?.startLine, selection?.endLine, revision)
}

class AppendPathWithLinesAction : CopyPathWithLinesAction(append = true)
