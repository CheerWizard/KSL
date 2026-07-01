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