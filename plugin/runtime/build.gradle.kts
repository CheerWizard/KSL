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
    api("io.github.cheerwizard:kotlin-std:1.0.2")
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            groupId    = "com.cws.ksl"
            artifactId = "runtime"
            version    = "0.1.0-SNAPSHOT"
            from(components["java"])
        }
    }
}