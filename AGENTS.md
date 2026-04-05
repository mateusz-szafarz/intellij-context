# AGENTS.md

## Project Context

This is an IntelliJ IDEA plugin called **IntelliJ Context Copy**. It provides two editor actions for copying file paths with line references and quoted code selections to the clipboard.

The plugin is built with Kotlin on the IntelliJ Platform.

## Tech Stack

- **Language**: Kotlin (the developer is learning Kotlin — coming from strong Java/Spring background)
- **Build system**: Gradle with Kotlin DSL, using IntelliJ Platform Gradle Plugin
- **Target**: IntelliJ Platform 2025.2+ (sinceBuild 252, Java 21)
- **Testing**: JUnit 5 + IntelliJ test framework

## Key Documents

- `PRD.md` — product requirements with exact output formats and behavior specs

## Development Guidelines

- Write idiomatic Kotlin — this is a Kotlin learning exercise. Do not fall back to Java patterns.
- Keep the codebase minimal. Two actions, one plugin.xml, minimal supporting code. No premature abstractions.
- Use IntelliJ Platform APIs correctly — refer to the official IntelliJ Platform SDK docs via Context7 MCP when unsure about API usage.
- All code and comments in English.
- Line numbers in output are 1-based (matching IDE display).

## Project Setup

Use the IntelliJ Platform Gradle Plugin (`org.jetbrains.intellij.platform`) for the build configuration. The project should be buildable with `./gradlew buildPlugin` and runnable with `./gradlew runIde`.
