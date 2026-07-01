package com.cws.ksl.plugin

import com.cws.ksl.core.KslLogLevel
import com.cws.ksl.core.KslLogger
import com.cws.ksl.ir.ShaderIrGenerationExtension
import com.cws.ksl.core.translation.ShaderLanguage
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension

@OptIn(ExperimentalCompilerApi::class)
class ShaderCompilerPlugin : CompilerPluginRegistrar() {

    override val supportsK2 = true
    override val pluginId = "com.cws.ksl"

    private val defaultOutput = "build/generated/shaders"
    private val defaultTargets = ShaderLanguage.entries.toList()

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        val outputDir = configuration[ShaderConfigKeys.OUTPUT_DIR] ?: defaultOutput
        val targets = configuration[ShaderConfigKeys.TARGETS]?.toShaderLanguages() ?: defaultTargets
        val logLevel = configuration[ShaderConfigKeys.LOG_LEVEL] ?: KslLogLevel.VERBOSE
        KslLogger.logLevel = logLevel
        IrGenerationExtension.registerExtension(ShaderIrGenerationExtension(outputDir, targets))
    }

    private fun List<String>.toShaderLanguages(): List<ShaderLanguage> = mapNotNull { output ->
        ShaderLanguage.entries.find { it.output == output }
    }
}
