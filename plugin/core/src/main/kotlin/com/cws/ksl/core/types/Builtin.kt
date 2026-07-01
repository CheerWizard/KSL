package com.cws.ksl.core.types

import com.cws.ksl.ComputeShader
import com.cws.ksl.FragmentShader
import com.cws.ksl.VertexShader

enum class Builtin(
    val glsl: String,
    val wgsl: String,
    val msl:  String,
    val type: Type,
    val propertyName: String,
) {
    Position(
        glsl = "gl_Position",
        wgsl = "position",
        msl  = "position",
        type = Type.Float4,
        propertyName = fqn(VertexShader::class, "position")
    ),
    FragCoord(
        glsl = "gl_FragCoord",
        wgsl = "fragCoord",
        msl  = "fragCoord",
        type = Type.Float4,
        propertyName = fqn(FragmentShader::class, "fragCoord"),
    ),
    FrontFacing(
        glsl = "gl_FrontFacing",
        wgsl = "front_facing",
        msl  = "front_facing",
        type = Type.Boolean,
        propertyName = fqn(FragmentShader::class, "frontFacing")
    ),
    VertexIndex(
        glsl = "gl_VertexID",
        wgsl = "vertex_index",
        msl  = "vertex_id",
        type = Type.UInt,
        propertyName = fqn(VertexShader::class, "vertexIndex"),
    ),
    InstanceIndex(
        glsl = "gl_InstanceID",
        wgsl = "instance_index",
        msl  = "instance_id",
        type = Type.UInt,
        propertyName = fqn(VertexShader::class, "instanceIndex"),
    ),
    GlobalInvocationId(
        glsl = "gl_GlobalInvocationID",
        wgsl = "global_invocation_id",
        msl  = "thread_position_in_grid",
        type = Type.UInt3,
        propertyName = fqn(ComputeShader::class, "globalInvocationId"),
    ),
    LocalInvocationId(
        glsl = "gl_LocalInvocationID",
        wgsl = "local_invocation_id",
        msl  = "thread_position_in_threadgroup",
        type = Type.UInt3,
        propertyName = fqn(ComputeShader::class, "localInvocationId"),
    ),
    WorkgroupId(
        glsl = "gl_WorkGroupID",
        wgsl = "workgroup_id",
        msl  = "threadgroup_position_in_grid",
        type = Type.UInt3,
        propertyName = fqn(ComputeShader::class, "workgroupId"),
    ),
    LocalInvocationIndex(
        glsl = "gl_LocalInvocationIndex",
        wgsl = "local_invocation_index",
        msl  = "thread_index_in_threadgroup",
        type = Type.UInt,
        propertyName = fqn(ComputeShader::class, "localInvocationIndex"),
    );

    companion object {
        private val byFqn = entries.associateBy { it.propertyName }
        fun fromFqn(fqn: String): Builtin? = byFqn[fqn]
    }
}
