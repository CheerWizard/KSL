plugins {
    alias(libs.plugins.kotlin.jvm) apply false
}

// Shared configuration applied to every subproject
subprojects {
    group   = "com.cws.ksl"
    version = "0.1.0-SNAPSHOT"
}