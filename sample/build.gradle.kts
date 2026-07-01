import com.cws.ksl.core.KslLogLevel

plugins {
    kotlin("jvm")
    id("com.cws.ksl") version "0.1.0-SNAPSHOT"
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation("com.cws.ksl:runtime:0.1.0-SNAPSHOT")
}

ksl {
    outputDir = "build/generated/shaders"
    targets = listOf("glsl", "wgsl", "msl")
    logLevel = KslLogLevel.WARNING
}