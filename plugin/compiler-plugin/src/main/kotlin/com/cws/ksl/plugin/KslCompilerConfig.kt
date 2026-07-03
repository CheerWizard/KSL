package com.cws.ksl.plugin

import com.cws.ksl.core.KslLogLevel
import org.jetbrains.kotlin.compiler.plugin.CliOption
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.config.CompilerConfigurationKey

object CompilerConfigurationKeys {
    val OUTPUT_DIR = CompilerConfigurationKey<String>("outputDir")
    val LOG_LEVEL = CompilerConfigurationKey<KslLogLevel>("logLevel")
    val GLSL = CompilerConfigurationKey<Boolean>("glsl")
    val SPIRV = CompilerConfigurationKey<Boolean>("spirv")
    val WGSL = CompilerConfigurationKey<Boolean>("wgsl")
    val MSL = CompilerConfigurationKey<Boolean>("msl")
}

val cliOptions = listOf(
    CliOption("outputDir", "<path>",  "Where to write shader files", required = false),
    CliOption("logLevel", "<log-level>",  "Log level used for diagnostics", required = false),
    CliOption("glsl",   "<boolean>",  "Enable/Disable GLSL translation", required = false),
    CliOption("spirv", "<boolean>",  "Enable/Disable SPIR-V compilation after GLSL translation", required = false),
    CliOption("wgsl", "<boolean>",  "Enable/Disable WGSL translation", required = false),
    CliOption("msl", "<boolean>",  "Enable/Disable MSL translation", required = false),
)

enum class KslCompilerConfig(val key: String) {
    OUTPUT_DIR("outputDir"),
    LOG_LEVEL("logLevel"),
    GLSL("glsl"),
    SPIRV("spirv"),
    WGSL("wgsl"),
    MSL("msl");

    companion object {

        fun putCliConfiguration(optionName: String, configuration: CompilerConfiguration, value: String) {
            val config = KslCompilerConfig.entries.find { it.key == optionName } ?: return
            when (config) {
                OUTPUT_DIR -> configuration.put(CompilerConfigurationKeys.OUTPUT_DIR, value)
                LOG_LEVEL -> configuration.put(CompilerConfigurationKeys.LOG_LEVEL, value.toKslLogLevel())
                GLSL -> configuration.put(CompilerConfigurationKeys.GLSL, value.toBoolean())
                SPIRV -> configuration.put(CompilerConfigurationKeys.SPIRV, value.toBoolean())
                WGSL -> configuration.put(CompilerConfigurationKeys.WGSL, value.toBoolean())
                MSL -> configuration.put(CompilerConfigurationKeys.MSL, value.toBoolean())
            }
        }

        fun getCliConfiguration(configuration: CompilerConfiguration, configs: KslCompilerConfigs) {
            configuration[CompilerConfigurationKeys.OUTPUT_DIR]?.let { configs.outputDir = it }
            configuration[CompilerConfigurationKeys.LOG_LEVEL]?.let { configs.logLevel = it }
            configuration[CompilerConfigurationKeys.GLSL]?.let { configs.glsl = it }
            configuration[CompilerConfigurationKeys.SPIRV]?.let { configs.spirv = it }
            configuration[CompilerConfigurationKeys.WGSL]?.let { configs.wgsl = it }
            configuration[CompilerConfigurationKeys.MSL]?.let { configs.msl = it }
        }

    }
}

fun String.toKslLogLevel(): KslLogLevel = KslLogLevel.entries.find { it.name == this } ?: KslLogLevel.VERBOSE