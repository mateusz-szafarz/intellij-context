# PRD: IntelliJ Context Copy Plugin

## Overview

An IntelliJ IDEA plugin that provides editor actions for copying file context to the clipboard, or appending it to the clipboard text to collect several references in one paste. Designed for developers who frequently share code references — in code reviews, AI conversations, issue trackers, or documentation.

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

### Actions 3 and 4: Append Path with Line Range, Append Path with Selection

**Trigger**: Editor context menu + keyboard shortcut. Separate actions, so each can have its own shortcut.

**Behavior**:
1. Format the entry exactly like the matching copy action (Action 1 or Action 2).
2. Read the current clipboard text and append the entry on a new line (`\n`). The existing text is not changed.
3. Empty or non-text clipboard: the entry alone, as if copied. Clipboard text already ending with a newline: no second newline.
4. If the clipboard already contains the entry as whole lines (for example after a double press), nothing changes.
5. Entries stay in the order they were appended, with no wrapper around them.
6. A new series starts with any regular copy (one of the copy actions, or Ctrl+C). If something else was copied between appends, the entry is appended to that text; the previous series stays in the IDE clipboard history (Paste from History).

Copy Path with Selection followed by Append Path with Selection:
```
<file-excerpt path="/absolute/path/to/A.kt:22-24">
const result = someFunction()
  .map(transform)
  .filter(isValid);
</file-excerpt>
<file-excerpt path="/absolute/path/to/B.kt:10">
export const isValid = (x) => x != null;
</file-excerpt>
```

Copy Path with Line Range followed by two Append Path with Line Range:
```
/absolute/path/to/A.kt:22-24
/absolute/path/to/B.kt:10
/absolute/path/to/C.kt
```

## Confirmation

Every action shows a short hint, near the caret in the editor and over the preview in the Markdown preview. It disappears after 2.5 seconds or on any key and leaves no entry in the Notifications tool window.

| Situation | Hint |
|---|---|
| Copy, or append to an empty clipboard | `Copied to clipboard` |
| Append continuing the series the plugin wrote | `Appended to clipboard: N entries` |
| Append to text copied elsewhere (or before an IDE restart) | `Appended to existing clipboard text` |
| Entry already in the clipboard | `Already in clipboard` |
| Diff viewer: selection with both deleted and added lines (nothing copied) | `Selection spans both versions` |
| Diff viewer: version that is neither a file on disk nor a VCS revision (nothing copied) | `Unknown file version` |

To count entries, the plugin remembers only the last text it wrote and the number of entries in it. This affects the hint, never the clipboard contents.

## Markdown Preview

All actions also work when the focus is in the rendered Markdown preview (preview-only or split layout), where there is no text editor selection:

1. The path is the Markdown file's path.
2. The selection made in the preview is mapped back to the Markdown source, character-precise, using the source ranges the preview attaches to rendered elements.
3. Line numbers and the quoted text refer to the Markdown source (the quoted text is Markdown, not rendered text), with leading and trailing whitespace trimmed.
4. A selection covering a whole element or crossing its boundary keeps the element's markup (`**bold**`, `# Title`); a selection strictly inside one element does not.
5. Text that does not appear verbatim in the source (entities, formulas, diagrams) maps to the nearest text that does, at worst to the boundaries of the enclosing element.
6. No selection, a selection that cannot be mapped, or no answer from the preview within 2 seconds: path only.
7. The append actions read the clipboard when the preview answers, not when invoked, so quick consecutive appends are all kept.

Markdown support is optional: without the Markdown plugin the actions work in editors only.

## Diff Viewer

All actions also work in the editors of the diff viewer (side-by-side, unified, and one-sided for added or deleted files), in an editor tab, in a separate window, or in the Commit tool window preview. The diff editors do not show the file on disk directly, so the path and lines are resolved per version:

1. **The file on disk** (the current side of a local changes diff): the regular output, with the file's path and line numbers.
2. **A historical version** (the old side, or both sides when comparing two revisions): line numbers refer to that version, the path is the file's path in that revision, and the revision (full commit hash) is marked:

Path with lines:
```
/absolute/path/to/file.kt:22-48 (revision 3f9c2e1a7b4d5e6f8091a2b3c4d5e6f708192a3b)
```

Excerpt, with its own tag so it is not mistaken for the file on disk:
```
<file-revision-excerpt path="/absolute/path/to/file.kt:22-24" revision="3f9c2e1a7b4d5e6f8091a2b3c4d5e6f708192a3b">
const result = someFunction()
  .map(transform)
  .filter(isValid);
</file-revision-excerpt>
```

3. **Unified view**, where deleted, added and unchanged lines are interleaved in one document: the selection belongs to the version holding all its lines. Added and unchanged lines (or unchanged only) map to the new version, deleted and unchanged lines to the old version. With no selection, the caret line decides.
4. A selection with both deleted and added lines is refused: the clipboard is not changed and the hint says `Selection spans both versions`.
5. A version that is neither a file on disk nor a VCS revision (for example some Local History or clipboard comparisons) is refused with the hint `Unknown file version`.

## Action Registration

All actions should be:
- Available in the **Editor Context Menu** (right-click menu) inside the existing **"Copy / Paste Special"** submenu (`Copy.Paste.Special`), alongside built-in actions like "Copy Path/Reference" and "Copy Relative Path"
- Assignable to keyboard shortcuts via IntelliJ's Keymap settings (in the Markdown preview, whose context menu is the browser's, only shortcuts and Find Action can invoke them)
- Always enabled when a file is open in the editor, a diff viewer, or the Markdown preview

## Non-Goals

- No settings UI or configuration panel in v1.
- No VCS integration beyond marking the revision of a historical version in the diff viewer (no branch names, no blame).
- No remote URL generation (GitHub/GitLab links).
- No balloon notifications or Notifications tool window entries; the transient hint is the only confirmation.
- No plugin-side buffer of collected entries: the clipboard text is the only source of what has been collected.

## Technical Notes

- Use `AnAction` subclasses registered in `plugin.xml`.
- Use `Editor` API to access selection model, document, and line numbers.
- Use `VirtualFile.path` for absolute file paths.
- Use `CopyPasteManager` to read and write the system clipboard.
- The clipboard update (append, duplicates, entry count, hint text) is pure logic in `ClipboardUpdate`, covered by JUnit tests.
- The hint is `HintManager.showHint` with `HintUtil.createInformationLabel`, at `JBPopupFactory.guessBestPopupLocation(dataContext)` resolved when the action is invoked.
- Line numbers in output should be **1-based** (human-readable), matching what the IDE displays.
- Diff viewer: the viewer comes from `DiffDataKeys.DIFF_VIEWER`. Unified lines are mapped to each version with `UnifiedDiffViewer.transferLineFromOnesideStrict`, and the choice of version is pure logic in `UnifiedSelectionMapper`, covered by JUnit tests. A historical version is recognized by `DiffVcsDataKeys.REVISION_INFO` on the diff content (path and revision number), the file on disk by the content's document belonging to a local file. This needs the `com.intellij.modules.vcs` dependency.
- Markdown preview: `read-selection.js` is added to the preview through the Markdown plugin's `browserPreviewExtensionProvider` extension point; the action asks it for the selection over the preview's `BrowserPipe`. Source positions come from the `md-src-pos` attributes of the rendered HTML. No reflection, no direct JCEF calls.
