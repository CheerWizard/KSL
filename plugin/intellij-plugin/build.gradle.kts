plugins {
    kotlin("jvm")
    id("org.jetbrains.intellij.platform")
}

dependencies {
    intellijPlatform {
//        intellijIdeaCommunity("2025.3.6")
        intellijIdeaCommunity("2024.3.5")
        bundledPlugin("org.jetbrains.kotlin")
        instrumentationTools()
    }
    implementation(project(":core"))
    implementation(project(":runtime"))
}

intellijPlatform {
    pluginConfiguration {
        name = "KSL Shader Inspector"
        version = "0.1.0"
        ideaVersion {
            sinceBuild = "243"
        }
    }
}