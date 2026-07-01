package com.cws.ksl.plugin

import com.cws.ksl.core.KslLogLevel
import org.jetbrains.kotlin.config.CompilerConfigurationKey

object ShaderConfigKeys {
    val OUTPUT_DIR = CompilerConfigurationKey<String>("shaderOutputDir")
    val TARGETS = CompilerConfigurationKey<List<String>>("shaderTargets")
    val LOG_LEVEL = CompilerConfigurationKey<KslLogLevel>("logLevel")
}
