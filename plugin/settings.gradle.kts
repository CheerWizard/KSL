import org.jetbrains.intellij.platform.gradle.extensions.intellijPlatform

pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
        maven("https://maven.pkg.jetbrains.space/kotlin/p/kotlin/dev")
    }
    plugins {
        kotlin("jvm") version "2.3.0"
        id("org.jetbrains.intellij.platform") version "2.3.0"
        id("org.jetbrains.intellij.platform.settings") version "2.3.0"
    }
}

plugins {
    id("org.jetbrains.intellij.platform.settings") version "2.3.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        mavenCentral()
        mavenLocal()
        maven("https://maven.pkg.jetbrains.space/kotlin/p/kotlin/dev")
        intellijPlatform {
            defaultRepositories()
        }
    }
}

rootProject.name = "ksl-plugin"

include(
    ":core",
    ":runtime",
    ":compiler-plugin",
    ":gradle-plugin",
    ":intellij-plugin"
)