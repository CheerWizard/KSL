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
    compileOnly("org.jetbrains.kotlin:kotlin-compiler-embeddable:2.3.0")
    implementation(project(":core"))
    implementation(project(":runtime"))
}

configurations.named("runtimeClasspath") {
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-compiler-embeddable")
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            groupId    = "com.cws.ksl"
            artifactId = "compiler-plugin"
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