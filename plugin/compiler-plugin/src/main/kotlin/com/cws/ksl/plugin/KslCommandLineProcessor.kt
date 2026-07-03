package com.cws.ksl.plugin

import org.jetbrains.kotlin.compiler.plugin.AbstractCliOption
import org.jetbrains.kotlin.compiler.plugin.CommandLineProcessor
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration

@OptIn(ExperimentalCompilerApi::class)
class KslCommandLineProcessor : CommandLineProcessor {

    override val pluginId = "com.cws.ksl"

    override val pluginOptions = cliOptions

    override fun processOption(
        option: AbstractCliOption,
        value: String,
        configuration: CompilerConfiguration
    ) {
        KslCompilerConfig.putCliConfiguration(option.optionName, configuration, value)
    }

}
