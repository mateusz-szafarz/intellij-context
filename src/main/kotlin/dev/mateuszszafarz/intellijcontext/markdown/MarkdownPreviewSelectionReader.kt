package dev.mateuszszafarz.intellijcontext.markdown

import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.PlatformCoreDataKeys
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.fileEditor.TextEditorWithPreview
import dev.mateuszszafarz.intellijcontext.EditorSelection
import dev.mateuszszafarz.intellijcontext.PreviewSelectionReader
import org.intellij.plugins.markdown.ui.preview.BrowserPipe
import org.intellij.plugins.markdown.ui.preview.MarkdownEditorWithPreview
import org.intellij.plugins.markdown.ui.preview.MarkdownHtmlPanel
import org.intellij.plugins.markdown.ui.preview.MarkdownPreviewFileEditor
import java.util.concurrent.atomic.AtomicLong
import javax.swing.SwingUtilities

/**
 * Reads the selection from the Markdown preview: runs `read-selection.js` in the preview browser and maps the reported
 * position back to the Markdown source with [PreviewSelectionMapper].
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
        val panel = preview.getUserData(MarkdownPreviewFileEditor.PREVIEW_BROWSER)?.get()
        val pipe = panel?.browserPipe
        if (panel == null || pipe == null) {
            onResult(path, null)
            return true
        }

        val document = splitEditor.editor.document
        val tag = "$MESSAGE_TAG_PREFIX${requests.incrementAndGet()}"
        val handler = object : BrowserPipe.Handler {
            override fun processMessageReceived(data: String): Boolean {
                // Called from the browser thread while the pipe iterates its subscribers: unsubscribe later, on the EDT.
                ApplicationManager.getApplication().invokeLater {
                    pipe.removeSubscription(tag, this)
                    // An immutable snapshot of the text: readable without a read action.
                    onResult(path, PreviewSelectionMapper.selection(document.immutableCharSequence, data))
                }
                return true
            }
        }
        pipe.subscribe(tag, handler)
        if (!executeJavaScript(panel, script.replace("%TAG%", tag))) {
            pipe.removeSubscription(tag, handler)
            onResult(path, null)
        }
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

    /**
     * Runs [javaScript] in the preview browser. The browser is reached reflectively: JCEF is part of the platform in
     * 2025.1 but a separate plugin (`com.intellij.modules.jcef`) in 2026.2, so a compile-time reference would need a
     * dependency that differs between the supported IDE versions.
     */
    private fun executeJavaScript(panel: MarkdownHtmlPanel, javaScript: String): Boolean = try {
        val browser = panel.javaClass.getMethod("getCefBrowser").invoke(panel)
        val browserClass = Class.forName("org.cef.browser.CefBrowser", false, panel.javaClass.classLoader)
        browserClass.getMethod("executeJavaScript", String::class.java, String::class.java, Int::class.javaPrimitiveType)
            .invoke(browser, javaScript, "", 0)
        true
    } catch (ex: Exception) {
        LOG.warn("Cannot run JavaScript in the Markdown preview (${panel.javaClass.name})", ex)
        false
    }

    private companion object {
        val LOG = logger<MarkdownPreviewSelectionReader>()
        const val MESSAGE_TAG_PREFIX = "dev.mateuszszafarz.intellijcontext.selection."
        val requests = AtomicLong()
        val script: String by lazy {
            MarkdownPreviewSelectionReader::class.java.getResource("read-selection.js")!!.readText()
        }
    }
}
