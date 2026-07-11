package com.cws.ksl.core.spirv

import com.cws.ksl.core.types.KslShaderType
import com.cws.ksl.core.KslLogger
import org.lwjgl.util.shaderc.Shaderc.*

class SpirvCompiler {

    private var handle = 0L

    init {
        if (handle == 0L) {
            handle = shaderc_compiler_initialize()
        }
    }

    fun release() {
        if (handle != 0L) {
            shaderc_compiler_release(handle)
        }
    }

    fun compile(
        shaderType: KslShaderType,
        shaderName: String,
        entryPoint: String,
        source: String,
    ): ByteArray? {
        if (shaderType == KslShaderType.Helper) {
            KslLogger.i("Skipping compilation to SPIR-V for helper shader.")
            return null
        }

        if (source.isEmpty()) {
            KslLogger.e("Failed to compile shader to SPIR-V. Source is empty - $source")
            return null
        }

        if (shaderName.isEmpty()) {
            KslLogger.e("Failed to compile shader to SPIR-V. Shader name is empty - $shaderName")
            return null
        }

        if (entryPoint.isEmpty()) {
            KslLogger.e("Failed to compile shader to SPIR-V. Shader entry point is empty - $entryPoint")
            return null
        }

        val result = shaderc_compile_into_spv(
            handle,
            source,
            shaderType.value,
            shaderName,
            entryPoint,
            0
        )

        val status = shaderc_result_get_compilation_status(result)
        if (status == shaderc_compilation_status_success) {
            val spirvBytes = shaderc_result_get_bytes(result)
            if (spirvBytes == null) {
                KslLogger.e("Failed to compile shader to SPIR-V. Shader result bytes is null")
                return null
            }
            val spirvArray = ByteArray(spirvBytes.capacity())
            spirvBytes.get(spirvArray)
            return spirvArray
        } else {
            handleCompilationErrors(status)
            val message = shaderc_result_get_error_message(result)
            KslLogger.e("Error details: $message")
            return null
        }
    }

    private fun handleCompilationErrors(status: Int) {
        when (status) {
            shaderc_compilation_status_invalid_stage -> {
                KslLogger.e("Failed to compile shader to SPIR-V. Invalid stage!")
            }
            shaderc_compilation_status_compilation_error -> {
                KslLogger.e("Failed to compile shader to SPIR-V. Compilation error!")
            }
            shaderc_compilation_status_internal_error -> {
                KslLogger.e("Failed to compile shader to SPIR-V. Internal error!")
            }
            shaderc_compilation_status_null_result_object -> {
                KslLogger.e("Failed to compile shader to SPIR-V. Null result object!")
            }
            shaderc_compilation_status_invalid_assembly -> {
                KslLogger.e("Failed to compile shader to SPIR-V. Invalid assembly!")
            }
            shaderc_compilation_status_validation_error -> {
                KslLogger.e("Failed to compile shader to SPIR-V. Validation error!")
            }
            shaderc_compilation_status_transformation_error -> {
                KslLogger.e("Failed to compile shader to SPIR-V. Transformation error!")
            }
            shaderc_compilation_status_configuration_error -> {
                KslLogger.e("Failed to compile shader to SPIR-V. Configuration error!")
            }
        }
    }

}