plugins {
    kotlin("jvm")
    id("org.jetbrains.intellij.platform")
}

kotlin {

    compilerOptions {
        freeCompilerArgs.add("-Xcontext-parameters")
    }

}

dependencies {
    intellijPlatform {
        intellijIdeaCommunity("2024.3.5")
        bundledPlugin("org.jetbrains.kotlin")
        instrumentationTools()
    }
    implementation(project(":core"))
    implementation(project(":runtime"))
    implementation(project(":compiler-plugin"))
}

intellijPlatform {
    pluginConfiguration {
        name = "Kotlin Shading Language"
        version = "0.2.0"
        ideaVersion {
            sinceBuild = "243"
        }
    }
}