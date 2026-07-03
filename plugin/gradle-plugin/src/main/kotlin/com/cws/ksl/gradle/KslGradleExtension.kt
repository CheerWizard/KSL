package com.cws.ksl.gradle

import com.cws.ksl.core.KslLogLevel
import com.cws.ksl.core.translation.ShaderLanguage

open class KslGradleExtension {
    var outputDir: String = "build/generated/shaders"
    var logLevel: KslLogLevel = KslLogLevel.VERBOSE
    var glsl: Boolean = true
    var spirv: Boolean = true
    var wgsl: Boolean = true
    var msl: Boolean = true
}
