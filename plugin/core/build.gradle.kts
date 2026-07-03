plugins {
    kotlin("jvm")
    `maven-publish`
}

kotlin {
    jvmToolchain(21)

    compilerOptions {
        freeCompilerArgs.add("-Xcontext-parameters")
    }
}

dependencies {
    implementation(project(":runtime"))

    // LWJGL
    val osName = System.getProperty("os.name").lowercase()
    val osArch = System.getProperty("os.arch").lowercase()
    val lwjglVersion = "3.4.1"
    val lwjglNatives = when {
        osName.contains("mac") && (osArch.contains("arm") || osArch.contains("aarch")) -> "natives-macos-arm64"
        osName.contains("mac") -> "natives-macos"
        osName.contains("windows") -> "natives-windows"
        osName.contains("linux") -> "natives-linux"
        else -> error("Unsupported OS: $osName / $osArch")
    }

    // Shaderc bindings for shader compilation (e.g., GLSL -> SPIR-V)
    implementation("org.lwjgl:lwjgl-shaderc:$lwjglVersion")
    runtimeOnly("org.lwjgl:lwjgl-shaderc:$lwjglVersion:$lwjglNatives")

    // LWJGL core
    implementation("org.lwjgl:lwjgl:$lwjglVersion")
    runtimeOnly("org.lwjgl:lwjgl:$lwjglVersion:$lwjglNatives")
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            groupId    = "com.cws.ksl"
            artifactId = "core"
            version    = "0.1.0-SNAPSHOT"
            from(components["java"])
            pom.withXml {
                val root = asNode()
                val deps = root.get("dependencies") as groovy.util.NodeList
                deps.clear()
            }
        }
    }
}