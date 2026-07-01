plugins {
    kotlin("jvm")
    `java-gradle-plugin`
    `maven-publish`
}

group = "com.cws.ksl"
version = "0.1.0-SNAPSHOT"

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-gradle-plugin-api:2.3.0")
    compileOnly("org.jetbrains.kotlin:kotlin-gradle-plugin:2.3.0")
    implementation(project(":compiler-plugin"))
    implementation(project(":core"))
}

gradlePlugin {
    plugins {
        create("shaderPlugin") {
            id = "com.cws.ksl"
            implementationClass = "com.cws.ksl.gradle.ShaderGradlePlugin"
        }
    }
}

publishing {
    repositories {
        mavenLocal()
    }
}