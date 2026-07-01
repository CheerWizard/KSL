package com.cws.ksl.ir

import com.cws.ksl.core.KslLogger
import com.cws.ksl.core.translation.ShaderLanguage
import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import java.io.File

class ShaderIrGenerationExtension(
    private val outputDir: String,
    private val targets: List<ShaderLanguage>
) : IrGenerationExtension {

    override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
        KslLogger.i("ShaderIrGenerationExtension.generate() called")
        KslLogger.i("outputDir = $outputDir, targets = $targets")

        val visitor = IrVisitor()
        moduleFragment.accept(visitor, null)

        KslLogger.i("found ${visitor.glslOutputs.size} GLSL shaders")
        KslLogger.i("found ${visitor.wgslOutputs.size} WGSL shaders")
        KslLogger.i("found ${visitor.mslOutputs.size} MSL shaders")

        val outDir = File(outputDir).let {
            if (it.isAbsolute) it else File(System.getProperty("user.dir"), outputDir)
        }.also { it.mkdirs() }

        visitor.glslOutputs.forEach { (name, source) ->
            KslLogger.i("writing $name.glsl")
            outDir.resolve("$name.glsl").writeText(source)
        }

        visitor.wgslOutputs.forEach { (name, source) ->
            KslLogger.i("writing $name.wgsl")
            outDir.resolve("$name.wgsl").writeText(source)
        }

        visitor.mslOutputs.forEach { (name, source) ->
            KslLogger.i("writing $name.metal")
            outDir.resolve("$name.metal").writeText(source)
        }
    }
}
