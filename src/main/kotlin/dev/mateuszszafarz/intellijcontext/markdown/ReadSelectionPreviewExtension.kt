package dev.mateuszszafarz.intellijcontext.markdown

import org.intellij.plugins.markdown.extensions.MarkdownBrowserPreviewExtension
import org.intellij.plugins.markdown.ui.preview.MarkdownHtmlPanel
import org.intellij.plugins.markdown.ui.preview.ResourceProvider

/**
 * Adds `read-selection.js` to every Markdown preview page. The script answers [READ_SELECTION_REQUEST] messages sent
 * by [MarkdownPreviewSelectionReader] through the preview's message pipe.
 */
class ReadSelectionPreviewExtension : MarkdownBrowserPreviewExtension, ResourceProvider {

    override val scripts: List<String> = listOf(SCRIPT_NAME)

    override val resourceProvider: ResourceProvider
        get() = this

    override fun canProvide(resourceName: String): Boolean = resourceName == SCRIPT_NAME

    override fun loadResource(resourceName: String): ResourceProvider.Resource? =
        ResourceProvider.loadInternalResource(javaClass, "read-selection.js", "text/javascript")

    override fun dispose() = Unit

    class Provider : MarkdownBrowserPreviewExtension.Provider {
        override fun createBrowserExtension(panel: MarkdownHtmlPanel): MarkdownBrowserPreviewExtension =
            ReadSelectionPreviewExtension()
    }

    companion object {
        /** Resource names are shared by all preview extensions, hence the prefix. */
        private const val SCRIPT_NAME = "intellij-context-read-selection.js"

        /** Pipe message asking `read-selection.js` for the selection; its data is the tag to post the answer under. */
        const val READ_SELECTION_REQUEST = "intellij-context/read-selection"
    }
}
