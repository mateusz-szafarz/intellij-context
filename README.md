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

## Usage

Both actions are available in:

- **Right-click > Copy / Paste Special** context menu in the editor

Custom keyboard shortcuts can be assigned via **Settings > Keymap** — search for "Copy Path with Line Range" or "Copy Path with Selection".

## Compatibility

**Supported IDEs:** All JetBrains IDEs — IntelliJ IDEA, PyCharm, WebStorm, GoLand, CLion, PhpStorm, RubyMine, Rider, DataGrip, RustRover, Android Studio.

**Minimum version:** 2025.1

The plugin depends only on `com.intellij.modules.platform`, so it works across the entire JetBrains product line.

## Building from source

**Prerequisites:** JDK 21+

```bash
./gradlew buildPlugin
```

The plugin ZIP will be in `build/distributions/`.

To run a sandboxed IDE instance with the plugin installed:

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
