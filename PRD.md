# PRD: IntelliJ Context Copy Plugin

## Overview

An IntelliJ IDEA plugin that provides two editor actions for copying file context to the clipboard. Designed for developers who frequently share code references — in code reviews, AI conversations, issue trackers, or documentation.

**Plugin ID**: `dev.mateuszszafarz.intellij-context`
**Language**: Kotlin
**Target Platform**: IntelliJ Platform (2025.1+, sinceBuild 251)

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

## Action Registration

Both actions should be:
- Available in the **Editor Context Menu** (right-click menu) inside the existing **"Copy / Paste Special"** submenu (`Copy.Paste.Special`), alongside built-in actions like "Copy Path/Reference" and "Copy Relative Path"
- Assignable to keyboard shortcuts via IntelliJ's Keymap settings
- Always enabled when a file is open in the editor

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
