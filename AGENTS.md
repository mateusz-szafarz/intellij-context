# AGENTS.md

## Project Context

This is an IntelliJ IDEA plugin called **IntelliJ Context Copy**. It provides editor actions for copying file paths with line references and quoted code selections to the clipboard: two copy actions and their append variants, which add the entry to the clipboard text on a new line. They work in editors, diff viewers and the Markdown preview.

The plugin is built with Kotlin on the IntelliJ Platform.

## Tech Stack

- **Language**: Kotlin
- **Build system**: Gradle with Kotlin DSL, using IntelliJ Platform Gradle Plugin
- **Target**: IntelliJ Platform 2026.2+ (sinceBuild 262, Java 25). The plugin is for personal use; do not lower the target to support older IDEs.
- **Testing**: JUnit 5 unit tests of pure logic (no IntelliJ test framework, no IDE download)

## Key Documents

- `PRD.md` — product requirements with exact output formats and behavior specs

## Development Guidelines

- Write idiomatic Kotlin, do not fall back to Java patterns.
- Keep the codebase minimal. Two actions plus their append variants (subclasses flipping `append` in `BaseEditorAction`), one plugin.xml (plus the optional-dependency descriptor `intellij-context-markdown.xml` for the Markdown preview), minimal supporting code. No premature abstractions.
- Clipboard logic (append, duplicates, entry count, hint text) lives in `ClipboardUpdate` (pure, unit-tested); `BaseEditorAction` only reads and writes the clipboard and shows the hint. The clipboard text is the source of truth; do not add a plugin-side buffer of entries.
- Markdown preview support lives in the `markdown` package and is loaded only with the Markdown plugin. Keep the mapping logic in `PreviewSelectionMapper` (pure, unit-tested); `read-selection.js` only reports raw positions. The script is added through the Markdown plugin's `browserPreviewExtensionProvider` extension point and talks to the IDE only over the preview's `BrowserPipe` — no reflection, no direct JCEF calls.
- Diff viewer support lives in the `diff` package. Keep the choice of version for unified selections in `UnifiedSelectionMapper` (pure, unit-tested); `DiffSelectionReader` only reads the viewer, its lines and the contents' revision info. Historical versions use the `file-revision-excerpt` tag and a `(revision <hash>)` marker. `DiffVcsDataKeys` needs `<depends>com.intellij.modules.vcs</depends>` and `bundledModule("intellij.platform.vcs.impl")` in the build.
- Use IntelliJ Platform APIs correctly — refer to the official IntelliJ Platform SDK docs via Context7 MCP when unsure about API usage.
- All code and comments in English.
- Line numbers in output are 1-based (matching IDE display).

## Project Setup

Use the IntelliJ Platform Gradle Plugin (`org.jetbrains.intellij.platform`) for the build configuration. The project should be buildable with `./gradlew buildPlugin` and runnable with `./gradlew runIde`.

`-PlocalIdePath=<IDE installation directory>` builds against an installed IDE instead of downloading the platform; prefer it locally (disk space).
