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
    logLevel = KslLogLevel.WARNING
    glsl = true
    spirv = true
    wgsl = true
    msl = true
}