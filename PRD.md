# PRD: IntelliJ Context Copy Plugin

## Overview

An IntelliJ IDEA plugin that provides two editor actions for copying file context to the clipboard. Designed for developers who frequently share code references — in code reviews, AI conversations, issue trackers, or documentation.

**Plugin ID**: `dev.mateuszszafarz.intellij-context`
**Language**: Kotlin
**Target Platform**: IntelliJ Platform (2026.2+, sinceBuild 262)

## Problem

When referencing code in conversations (with humans or AI), developers manually assemble file paths and line numbers. This is tedious and error-prone. There is no built-in IntelliJ action that copies the absolute path together with selected line numbers or quoted content in a structured format.

## Actions

### Action 1: Copy Path with Line Range

**Trigger**: Editor context menu + keyboard shortcut

**Behavior**:
1. Determine the absolute path of the active file.
2. If text is selected, determine the start and end line numbers of the selection.
3. Copy to clipboard:

No selection:
```
/absolute/path/to/file.kt
```

Multi-line selection:
```
/absolute/path/to/file.kt:22-48
```

Single-line selection:
```
/absolute/path/to/file.kt:22
```

### Action 2: Copy Path with Quoted Selection

**Trigger**: Editor context menu + keyboard shortcut

**Behavior**:
1. Determine the absolute path of the active file.
2. If text is selected, determine the start and end line numbers and get the selected text content.
3. Copy to clipboard:

No selection (same as Action 1):
```
/absolute/path/to/file.kt
```

Multi-line selection:
```
<file-excerpt path="/absolute/path/to/file.kt:22-48">
const result = someFunction()
  .map(transform)
  .filter(isValid);
</file-excerpt>
```

Single-line selection:
```
<file-excerpt path="/absolute/path/to/file.kt:22">
const result = someFunction();
</file-excerpt>
```

## Markdown Preview

Both actions also work when the focus is in the rendered Markdown preview (preview-only or split layout), where there is no text editor selection:

1. The path is the Markdown file's path.
2. The selection made in the preview is mapped back to the Markdown source, character-precise, using the source ranges the preview attaches to rendered elements.
3. Line numbers and the quoted text refer to the Markdown source (the quoted text is Markdown, not rendered text), with leading and trailing whitespace trimmed.
4. A selection covering a whole element or crossing its boundary keeps the element's markup (`**bold**`, `# Title`); a selection strictly inside one element does not.
5. Text that does not appear verbatim in the source (entities, formulas, diagrams) maps to the nearest text that does, at worst to the boundaries of the enclosing element.
6. No selection, a selection that cannot be mapped, or no answer from the preview within 2 seconds: path only.

Markdown support is optional: without the Markdown plugin the actions work in editors only.

## Action Registration

Both actions should be:
- Available in the **Editor Context Menu** (right-click menu) inside the existing **"Copy / Paste Special"** submenu (`Copy.Paste.Special`), alongside built-in actions like "Copy Path/Reference" and "Copy Relative Path"
- Assignable to keyboard shortcuts via IntelliJ's Keymap settings (in the Markdown preview, whose context menu is the browser's, only shortcuts and Find Action can invoke them)
- Always enabled when a file is open in the editor or in the Markdown preview

## Non-Goals

- No settings UI or configuration panel in v1.
- No VCS integration (branch names, commit hashes, etc.).
- No remote URL generation (GitHub/GitLab links).
- No notification/toast after copying — the action should be silent.

## Technical Notes

- Use `AnAction` subclasses registered in `plugin.xml`.
- Use `Editor` API to access selection model, document, and line numbers.
- Use `VirtualFile.path` for absolute file paths.
- Use `CopyPasteManager` to write to the system clipboard.
- Line numbers in output should be **1-based** (human-readable), matching what the IDE displays.
- Markdown preview: `read-selection.js` is added to the preview through the Markdown plugin's `browserPreviewExtensionProvider` extension point; the action asks it for the selection over the preview's `BrowserPipe`. Source positions come from the `md-src-pos` attributes of the rendered HTML. No reflection, no direct JCEF calls.
