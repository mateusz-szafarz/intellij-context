# Context Copy

IntelliJ plugin that copies file paths with line ranges and quoted selections to the clipboard. Designed for developers who frequently share code references — in AI conversations, code reviews, issue trackers, or documentation.

## Features

### Copy Path with Line Range

Copies the absolute file path with the selected line range.

| Scenario | Clipboard content |
|---|---|
| No selection | `/absolute/path/to/File.kt` |
| Single line selected | `/absolute/path/to/File.kt:22` |
| Multiple lines selected | `/absolute/path/to/File.kt:22-48` |

### Copy Path with Selection

Copies the absolute file path with line range and the selected text content.

| Scenario | Clipboard content |
|---|---|
| No selection | `/absolute/path/to/File.kt` |
| With selection | See below |

```
<file-excerpt path="/absolute/path/to/File.kt:22-48">
val result = someFunction()
    .map(transform)
    .filter(isValid)
</file-excerpt>
```

### Markdown preview

Both actions also work in the Markdown preview. Text selected in the rendered preview is mapped back to the Markdown source, so the line range and the excerpt refer to the `.md` file:

- the excerpt is the Markdown source of the selection, character-precise (`with **bold** and [a link](https://example.com)`);
- a selection that covers a whole element or crosses its boundary keeps the element's markup (`**bold**`, `# Title`), a selection inside one element does not (`bold`, `Title`);
- text that does not appear verbatim in the source (HTML entities such as `&amp;`, formulas, diagrams) is mapped to the nearest text that does, at worst to the boundaries of the enclosing element;
- with no selection, or when the preview does not answer within 2 seconds, only the path is copied.

## Usage

Both actions are available in:

- **Right-click > Copy / Paste Special** context menu in the editor
- keyboard shortcuts (or **Find Action**), also in the Markdown preview, whose right-click menu is the browser's and does not list IDE actions

Custom keyboard shortcuts can be assigned via **Settings > Keymap** — search for "Copy Path with Line Range" or "Copy Path with Selection".

## Compatibility

**Supported IDEs:** JetBrains IDEs based on IntelliJ Platform 2026.2 or newer — IntelliJ IDEA, PyCharm, WebStorm, GoLand, CLion, PhpStorm, RubyMine, Rider, DataGrip, RustRover, Android Studio.

**Minimum version:** 2026.2

The plugin requires only `com.intellij.modules.platform`, so it works across the entire JetBrains product line. Markdown preview support is an optional dependency on the bundled Markdown plugin; without it, the actions work in editors only.

## Building from source

**Prerequisites:** JDK 25

```bash
./gradlew buildPlugin
```

The plugin ZIP will be in `build/distributions/`.

By default the build downloads IntelliJ IDEA 2026.2.1 to compile against. To build against an IDE that is already installed instead (no download), pass its installation directory:

```bash
./gradlew buildPlugin -PlocalIdePath=/path/to/intellij-idea
```

To run a sandboxed IDE instance with the plugin installed (`-PlocalIdePath` works here too):

```bash
./gradlew runIde
```

## Installation

1. Build the plugin or download the ZIP from Releases.
2. In your IDE: **Settings > Plugins > Gear icon > Install Plugin from Disk...**
3. Select the ZIP file and restart the IDE.

## Alternatives

- **[Copy Selection Context](https://plugins.jetbrains.com/plugin/30262-copy-selection-context)** — a more feature-rich JetBrains Marketplace plugin with template-based formatting, copy history, and GitHub/GitLab permalink support. Context Copy is a lightweight alternative focused on two quick actions with no configuration needed.

## License

This project is licensed under the [MIT License](LICENSE).
