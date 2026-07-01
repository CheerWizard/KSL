package com.cws.ksl.plugin

import org.jetbrains.kotlin.compiler.plugin.AbstractCliOption
import org.jetbrains.kotlin.compiler.plugin.CliOption
import org.jetbrains.kotlin.compiler.plugin.CommandLineProcessor
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration

@OptIn(ExperimentalCompilerApi::class)
class ShaderCommandLineProcessor : CommandLineProcessor {

    override val pluginId = "com.cws.ksl"

    override val pluginOptions = listOf(
        CliOption("outputDir", "<path>",  "Where to write shader files", required = false),
        CliOption("targets",   "<list>",  "Comma-separated: glsl,wgsl,msl", required = false),
        CliOption("logLevel", "<log-level>",  "Log level used for diagnostics", required = false),
    )

    override fun processOption(
        option: AbstractCliOption,
        value: String,
        configuration: CompilerConfiguration
    ) = when (option.optionName) {
        "outputDir" -> configuration.put(ShaderConfigKeys.OUTPUT_DIR, value)
        "targets" -> configuration.put(ShaderConfigKeys.TARGETS, value.split(";"))
        "logLevel" -> configuration.put(ShaderConfigKeys.LOG_LEVEL, value.toKslLogLevel())
        else -> Unit
    }
}
