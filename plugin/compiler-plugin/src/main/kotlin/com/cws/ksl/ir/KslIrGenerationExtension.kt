package com.cws.ksl.ir

import com.cws.ksl.core.KslLogger
import com.cws.ksl.plugin.KslCompilerConfigs
import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import java.io.File

class KslIrGenerationExtension(
    private val configs: KslCompilerConfigs,
) : IrGenerationExtension {

    override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
        KslLogger.i("ShaderIrGenerationExtension.generate() called")
        KslLogger.i(
            "outputDir = ${configs.outputDir}, " +
                    "glsl = ${configs.glsl}, " +
                    "spirv = ${configs.spirv}, " +
                    "wgsl = ${configs.wgsl}, " +
                    "msl = ${configs.msl}, "
        )

        val visitor = IrVisitor(configs.toKslConfigs())
        moduleFragment.accept(visitor, null)

        KslLogger.i("Found ${visitor.glslOutputs.size} GLSL shaders")
        KslLogger.i("Found ${visitor.spirvOutputs.size} SPIR-V shaders")
        KslLogger.i("Found ${visitor.wgslOutputs.size} WGSL shaders")
        KslLogger.i("Found ${visitor.mslOutputs.size} MSL shaders")

        val outDir = File(configs.outputDir).let {
            if (it.isAbsolute) it else File(System.getProperty("user.dir"), configs.outputDir)
        }.also { it.mkdirs() }

        visitor.glslOutputs.forEach { (name, source) ->
            KslLogger.i("Writing $name.glsl")
            outDir.resolve("$name.glsl").writeText(source)
        }

        visitor.spirvOutputs.forEach { (name, source) ->
            KslLogger.i("Writing $name.spirv")
            outDir.resolve("$name.spirv").writeBytes(source)
        }

        visitor.wgslOutputs.forEach { (name, source) ->
            KslLogger.i("Writing $name.wgsl")
            outDir.resolve("$name.wgsl").writeText(source)
        }

        visitor.mslOutputs.forEach { (name, source) ->
            KslLogger.i("Writing $name.metal")
            outDir.resolve("$name.metal").writeText(source)
        }
    }
}
