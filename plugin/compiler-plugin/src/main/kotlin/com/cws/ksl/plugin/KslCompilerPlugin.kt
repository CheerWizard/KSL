package com.cws.ksl.plugin

import com.cws.ksl.core.KslLogger
import com.cws.ksl.ir.KslIrGenerationExtension
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension

@OptIn(ExperimentalCompilerApi::class)
class KslCompilerPlugin : CompilerPluginRegistrar() {

    override val supportsK2 = true

    override val pluginId = "com.cws.ksl"

    private var configs = KslCompilerConfigs()

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        KslCompilerConfig.getCliConfiguration(configuration, configs)
        KslLogger.logLevel = configs.logLevel
        IrGenerationExtension.registerExtension(KslIrGenerationExtension(configs))
    }

}
