package com.cws.ksl.core.translation

import com.cws.ksl.core.types.Builtin
import com.cws.ksl.core.scopes.ComputeScope
import com.cws.ksl.core.scopes.FragmentScope
import com.cws.ksl.core.scopes.FunctionScope
import com.cws.ksl.core.scopes.Scope
import com.cws.ksl.core.scopes.ShaderScope
import com.cws.ksl.core.scopes.SwitchScope
import com.cws.ksl.core.KslLogger
import com.cws.ksl.core.types.Type
import com.cws.ksl.core.scopes.VertexScope
import com.cws.ksl.core.types.ShaderType

class MSLTranslator : Translator {

    override val tag = "MSLTranslator"

    // ── Type ──────────────────────────────────────────────────────────────────

    context(scope: Scope)
    override fun type(type: Type): String = when (type) {
        Type.Void        -> "void"
        Type.Boolean     -> "bool"
        Type.Int         -> "int"
        Type.UInt        -> "uint"
        Type.Float       -> "float"
        Type.Int2        -> "int2"
        Type.Int3        -> "int3"
        Type.Int4        -> "int4"
        Type.UInt2       -> "uint2"
        Type.UInt3       -> "uint3"
        Type.UInt4       -> "uint4"
        Type.Float2      -> "float2"
        Type.Float3      -> "float3"
        Type.Float4      -> "float4"
        Type.Float2x2    -> "float2x2"
        Type.Float3x3    -> "float3x3"
        Type.Float4x4    -> "float4x4"
        // MSL has no combined sampler — sampler and texture are always separate
        Type.Sampler     -> "sampler"
        Type.SamplerShadow -> "sampler"   // depth comparison done at sample call site
        is Type.Texture2 -> when (type.type) {
            Type.Int4   -> "texture2d<int>"
            else        -> "texture2d<float>"
        }
        is Type.Texture3      -> "texture3d<float>"
        is Type.Texture2Array -> "texture2d_array<float>"
        is Type.TextureCube   -> "texturecube<float>"
        is Type.TextureCubeArray -> "texturecube_array<float>"
        is Type.TextureMultisample -> "texture2d_ms<float>"
        is Type.Struct        -> type.name
        is Type.Stage         -> type.name
        is Type.ArraySized    -> "array<${type(type.type)}, ${type.size}>"
        is Type.ArrayUnsized  -> "array<${type(type.type)}>"
        is Type.Ref           -> "thread ${type(type.type)}&"
        else -> KslLogger.f("Unsupported MSL type: $type")
    }

    // ── Declaration ───────────────────────────────────────────────────────────

    context(scope: Scope)
    override fun declare(type: Type, name: String, expr: String?): String =
        if (expr == null) "${type(type)} $name;"
        else "${type(type)} $name = $expr;"

    // ── Return ────────────────────────────────────────────────────────────────

    context(scope: FunctionScope)
    override fun returnVoid() = "return;"

    context(scope: FunctionScope)
    override fun returnValue(expr: String) = "return $expr;"

    context(scope: FunctionScope)
    override fun returnOutput(name: String, args: List<String>, fieldNames: List<String>): String {
        return "return $name(${args.joinToString(", ")});"
    }

    // ── I/O struct ────────────────────────────────────────────────────────────

    context(scope: Scope)
    override fun stage(shaderType: ShaderType, stage: Type.Stage): String = buildString {
        appendLine("struct ${stage.name} {")
        stage.fields.forEach { field ->
            val attr = if (stage.mode == Type.Stage.Mode.Input && shaderType == ShaderType.Vertex) {
                " [[attribute(${field.location})]]"
            } else {
                " [[user(${field.name})]]"
            }
            appendLine("    ${type(field.type)} ${field.name}$attr;")
        }
        appendLine("};")
    }

    // ── Struct ────────────────────────────────────────────────────────────────

    context(scope: ShaderScope)
    override fun field(name: String, type: Type): String {
        return "    ${type.expr} $name;"
    }

    // ── Uniform Buffer ────────────────────────────────────────────────────────────────

    context(scope: ShaderScope)
    override fun uniformBuffer(name: String, type: Type.UniformBuffer): String = buildString {
        val fields = type.struct.fields.joinToString("\n") { field(it.name, it.type) }
        appendLine("struct ${type.struct.name} {")
        appendLine(fields)
        appendLine("};")
    }

    // ── Storage Buffer ────────────────────────────────────────────────────────────────

    context(scope: ShaderScope)
    override fun storageBuffer(name: String, type: Type.StorageBuffer): String = buildString {
        val fields = type.struct.fields.joinToString("\n") { field(it.name, it.type) }
        appendLine("struct ${type.struct.name} {")
        appendLine(fields)
        appendLine("};")
    }

    // ── Entry points ──────────────────────────────────────────────────────────

    context(scope: VertexScope)
    override fun vertexMain(input: String?, output: String?, body: String): String = buildString {
        if (output == null) {
            appendLine("vertex main(")
        } else {
            appendLine("vertex $output main(")
        }
        appendLine("    float4 position [[position]],")
        appendLine("    uint vertexIndex [[vertex_id]],")
        appendLine("    uint instanceIndex [[instance_id]],")
        if (input != null) {
            appendLine("    $input input [[stage_in]]")
        }
        appendLine(") {")
        appendLine(body)
        append("}")
    }

    context(scope: FragmentScope)
    override fun fragmentMain(input: String?, output: String?, body: String): String = buildString {
        if (output == null) {
            appendLine("fragment main(")
        } else {
            appendLine("fragment $output main(")
        }
        appendLine("    float4 fragCoord [[frag_coord]],")
        appendLine("    bool frontFacing [[front_facing]],")
        if (input != null) {
            appendLine("    $input input [[stage_in]]")
        }
        appendLine(") {")
        appendLine(body)
        append("}")
    }

    context(scope: ComputeScope)
    override fun computeMain(workgroupSize: Int, body: String): String = buildString {
        appendLine("kernel void main(")
        appendLine("    uint3 globalInvocationId  [[thread_position_in_grid]],")
        appendLine("    uint3 localInvocationId   [[thread_position_in_threadgroup]],")
        appendLine("    uint3 workgroupId         [[threadgroup_position_in_grid]],")
        appendLine("    uint  localInvocationIndex [[thread_index_in_threadgroup]]")
        appendLine(") {")
        appendLine(body)
        append("}")
    }

    // ── Helper function ───────────────────────────────────────────────────────

    context(scope: ShaderScope)
    override fun function(returnType: Type, name: String, params: String, body: String) =
        "${type(returnType)} $name($params) {\n$body\n}\n"

    // ── Flow control ──────────────────────────────────────────────────────────

    context(scope: FunctionScope)
    override fun switch(subject: String, body: String) = "switch ($subject) {\n$body\n}"

    context(scope: SwitchScope)
    override fun case(value: String, body: String) = "case $value: {\n    $body\n    break;\n}"

    context(scope: SwitchScope)
    override fun default(body: String) = "default: {\n    $body\n    break;\n}"

    // ── Builtin ───────────────────────────────────────────────────────────────

    context(scope: Scope)
    override fun builtin(builtin: Builtin) = builtin.msl

    // ── kotlin.math remapping ─────────────────────────────────────────────────

    override fun kotlinMathName(name: String) = when (name) {
        "ln"       -> "log"
        "truncate" -> "trunc"
        else       -> name
    }

    // ── Texture sampling ──────────────────────────────────────────────────────
    // MSL: texture.sample(sampler, uv) — method call on texture object

    context(scope: FunctionScope)
    override fun texture(samplerExpr: String, textureExpr: String, uvExpr: String) =
        "$textureExpr.sample($samplerExpr, $uvExpr)"

    context(scope: FunctionScope)
    override fun textureBias(samplerExpr: String, textureExpr: String, uvExpr: String, biasExpr: String) =
        "$textureExpr.sample($samplerExpr, $uvExpr, bias($biasExpr))"

    context(scope: FunctionScope)
    override fun textureLod(samplerExpr: String, textureExpr: String, uvExpr: String, lodExpr: String) =
        "$textureExpr.sample($samplerExpr, $uvExpr, level($lodExpr))"

    context(scope: FunctionScope)
    override fun textureGrad(samplerExpr: String, textureExpr: String, uvExpr: String, dxExpr: String, dyExpr: String) =
        "$textureExpr.sample($samplerExpr, $uvExpr, gradient2d($dxExpr, $dyExpr))"

    context(scope: FunctionScope)
    override fun textureShadow(samplerExpr: String, textureExpr: String, uvExpr: String, refZExpr: String) =
        "$textureExpr.sample_compare($samplerExpr, $uvExpr, $refZExpr)"

    // ── Fragment-only ─────────────────────────────────────────────────────────

    context(scope: FragmentScope)
    override fun discard() = "discard_fragment();"

    // ── Math ──────────────────────────────────────────────────────────────────

    context(scope: FunctionScope)
    override fun inverseSqrt(expr: String) = "rsqrt($expr)"

    context(scope: FunctionScope)
    override fun inverse(expr: String) = "inverse($expr)"   // available via <simd/simd.h>
}