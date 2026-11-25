package dev.mateuszszafarz.intellijcontext.markdown

import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.PlatformCoreDataKeys
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.editor.Document
import com.intellij.openapi.fileEditor.TextEditorWithPreview
import com.intellij.util.concurrency.AppExecutorUtil
import dev.mateuszszafarz.intellijcontext.EditorSelection
import dev.mateuszszafarz.intellijcontext.PreviewSelectionReader
import org.intellij.plugins.markdown.ui.preview.BrowserPipe
import org.intellij.plugins.markdown.ui.preview.MarkdownEditorWithPreview
import org.intellij.plugins.markdown.ui.preview.MarkdownPreviewFileEditor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.swing.SwingUtilities

/**
 * Reads the selection from the Markdown preview: asks `read-selection.js` (added to the preview by
 * [ReadSelectionPreviewExtension]) through the preview's message pipe and maps the answer back to the Markdown source
 * with [PreviewSelectionMapper].
 */
class MarkdownPreviewSelectionReader : PreviewSelectionReader {

    override fun isAvailable(e: AnActionEvent): Boolean {
        val splitEditor = e.getData(PlatformCoreDataKeys.FILE_EDITOR) as? MarkdownEditorWithPreview ?: return false
        return splitEditor.getLayout() != TextEditorWithPreview.Layout.SHOW_EDITOR
    }

    override fun read(e: AnActionEvent, onResult: (path: String, selection: EditorSelection?) -> Unit): Boolean {
        val splitEditor = e.getData(PlatformCoreDataKeys.FILE_EDITOR) as? MarkdownEditorWithPreview ?: return false
        val preview = splitEditor.previewEditor as? MarkdownPreviewFileEditor ?: return false
        if (!isPreviewFocused(e, splitEditor, preview)) return false

        val path = preview.file.path
        val pipe = preview.getUserData(MarkdownPreviewFileEditor.PREVIEW_BROWSER)?.get()?.browserPipe
        if (pipe == null) {
            onResult(path, null)
            return true
        }

        val request = SelectionRequest(pipe, "$REPLY_TAG_PREFIX${requests.incrementAndGet()}", splitEditor.editor.document) {
            onResult(path, it)
        }
        pipe.subscribe(request.replyTag, request)
        pipe.send(ReadSelectionPreviewExtension.READ_SELECTION_REQUEST, request.replyTag)
        AppExecutorUtil.getAppScheduledExecutorService().schedule(
            { ApplicationManager.getApplication().invokeLater { request.complete(null) } },
            REPLY_TIMEOUT_SECONDS,
            TimeUnit.SECONDS,
        )
        return true
    }

    private fun isPreviewFocused(
        e: AnActionEvent,
        splitEditor: MarkdownEditorWithPreview,
        preview: MarkdownPreviewFileEditor,
    ): Boolean = when (splitEditor.getLayout()) {
        TextEditorWithPreview.Layout.SHOW_PREVIEW -> true
        TextEditorWithPreview.Layout.SHOW_EDITOR_AND_PREVIEW -> {
            val focused = e.getData(PlatformCoreDataKeys.CONTEXT_COMPONENT)
            focused != null && SwingUtilities.isDescendingFrom(focused, preview.component)
        }
        else -> false
    }

    /** One selection request: completed once, by the script's answer or, if it does not come, by the timeout. */
    private class SelectionRequest(
        private val pipe: BrowserPipe,
        val replyTag: String,
        private val document: Document,
        private val onResult: (EditorSelection?) -> Unit,
    ) : BrowserPipe.Handler {

        private val completed = AtomicBoolean()

        override fun processMessageReceived(data: String): Boolean {
            // Called from the browser thread while the pipe iterates its subscribers: complete later, on the EDT.
            ApplicationManager.getApplication().invokeLater { complete(data) }
            return true
        }

        /** [message] is the script's answer, `null` on timeout. */
        fun complete(message: String?) {
            if (!completed.compareAndSet(false, true)) return
            pipe.removeSubscription(replyTag, this)
            if (message == null) LOG.warn("No answer from read-selection.js in the Markdown preview; copying the path only")
            // An immutable snapshot of the text: readable without a read action.
            onResult(message?.let { PreviewSelectionMapper.selection(document.immutableCharSequence, it) })
        }
    }

    private companion object {
        val LOG = logger<MarkdownPreviewSelectionReader>()
        const val REPLY_TAG_PREFIX = "intellij-context/selection-"
        const val REPLY_TIMEOUT_SECONDS = 2L
        val requests = AtomicLong()
    }
}
