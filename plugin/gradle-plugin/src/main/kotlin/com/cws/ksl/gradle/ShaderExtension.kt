package com.cws.ksl.gradle

import com.cws.ksl.core.KslLogLevel
import com.cws.ksl.core.translation.ShaderLanguage

open class ShaderExtension {
    var outputDir: String = "build/generated/shaders"
    var targets: List<String> = ShaderLanguage.entries.map { it.output }
    var logLevel: KslLogLevel = KslLogLevel.VERBOSE
}
