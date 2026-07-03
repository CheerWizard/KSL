package com.cws.ksl.plugin

import com.cws.ksl.core.KslConfigs
import com.cws.ksl.core.KslLogLevel
import com.cws.ksl.core.translation.ShaderLanguage

data class KslCompilerConfigs(
    var outputDir: String = "build/generated/shaders",
    var logLevel: KslLogLevel = KslLogLevel.VERBOSE,
    var glsl: Boolean = true,
    var spirv: Boolean = true,
    var wgsl: Boolean = true,
    var msl: Boolean = true,
) {

    fun toKslConfigs(): KslConfigs {
        val languages = mutableListOf<ShaderLanguage>()

        if (glsl) languages.add(ShaderLanguage.GLSL)
        if (wgsl) languages.add(ShaderLanguage.GLSL)
        if (msl) languages.add(ShaderLanguage.MSL)

        return KslConfigs(
            spirv = spirv,
            languages = languages,
        )
    }

}