package com.cws.ksl.core

import com.cws.ksl.core.translation.ShaderLanguage

data class KslConfigs(
    val outputDir: String = "build/generated/shaders",
    val spirv: Boolean = true,
    val languages: List<ShaderLanguage> = ShaderLanguage.entries.toList(),
)