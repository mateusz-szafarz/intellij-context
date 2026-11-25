import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.4.21"
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "dev.mateuszszafarz"
version = "0.2.0"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        // -PlocalIdePath=<IDE installation directory> builds against an installed IDE instead of downloading one.
        val localIdePath = providers.gradleProperty("localIdePath").orNull
        if (localIdePath != null) local(localIdePath) else intellijIdea("2025.1.1")
        bundledPlugin("org.intellij.plugins.markdown")
    }
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            sinceBuild = "251"
        }
    }
    // No settings UI, so there is nothing to index; skipping it avoids starting an IDE during the build.
    buildSearchableOptions = false
    // Kotlin-only sources: no forms or Java @NotNull assertions to instrument.
    instrumentCode = false
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        // The plugin uses the Kotlin stdlib bundled with the IDE; 2025.1 (since-build 251) ships Kotlin 2.1.
        apiVersion = KotlinVersion.KOTLIN_2_1
    }
}

tasks {
    test {
        useJUnitPlatform()
    }
}
