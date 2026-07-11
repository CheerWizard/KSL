package com.cws.ksl.core.types

import com.cws.ksl.ComputeShader
import com.cws.ksl.FragmentShader
import com.cws.ksl.VertexShader

enum class Builtin(
    val glsl: String,
    val wgsl: String,
    val msl:  String,
    val type: KslType,
    val propertyName: String,
) {
    Position(
        glsl = "gl_Position",
        wgsl = "position",
        msl  = "position",
        type = KslType.Float4,
        propertyName = fqn(VertexShader::class, "position")
    ),
    FragCoord(
        glsl = "gl_FragCoord",
        wgsl = "fragCoord",
        msl  = "fragCoord",
        type = KslType.Float4,
        propertyName = fqn(FragmentShader::class, "fragCoord"),
    ),
    FrontFacing(
        glsl = "gl_FrontFacing",
        wgsl = "frontFacing",
        msl  = "frontFacing",
        type = KslType.Boolean,
        propertyName = fqn(FragmentShader::class, "frontFacing")
    ),
    VertexIndex(
        glsl = "gl_VertexID",
        wgsl = "vertexIndex",
        msl  = "vertexIndex",
        type = KslType.UInt,
        propertyName = fqn(VertexShader::class, "vertexIndex"),
    ),
    InstanceIndex(
        glsl = "gl_InstanceID",
        wgsl = "instanceIndex",
        msl  = "instanceIndex",
        type = KslType.UInt,
        propertyName = fqn(VertexShader::class, "instanceIndex"),
    ),
    GlobalInvocationId(
        glsl = "gl_GlobalInvocationID",
        wgsl = "globalInvocationId",
        msl  = "globalInvocationId",
        type = KslType.UInt3,
        propertyName = fqn(ComputeShader::class, "globalInvocationId"),
    ),
    LocalInvocationId(
        glsl = "gl_LocalInvocationID",
        wgsl = "localInvocationId",
        msl  = "localInvocationId",
        type = KslType.UInt3,
        propertyName = fqn(ComputeShader::class, "localInvocationId"),
    ),
    WorkgroupId(
        glsl = "gl_WorkGroupID",
        wgsl = "workgroupId",
        msl  = "workgroupId",
        type = KslType.UInt3,
        propertyName = fqn(ComputeShader::class, "workgroupId"),
    ),
    LocalInvocationIndex(
        glsl = "gl_LocalInvocationIndex",
        wgsl = "localInvocationIndex",
        msl  = "localInvocationIndex",
        type = KslType.UInt,
        propertyName = fqn(ComputeShader::class, "localInvocationIndex"),
    );

    companion object {
        private val byFqn = entries.associateBy { it.propertyName }
        fun fromFqn(fqn: String): Builtin? = byFqn[fqn]
    }
}
