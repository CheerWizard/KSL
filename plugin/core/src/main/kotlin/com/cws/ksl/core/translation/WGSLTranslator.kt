package com.cws.ksl.core.translation

import com.cws.ksl.StorageBuffer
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

class WGSLTranslator : Translator {

    override val tag = "WGSLTranslator"

    // ── Type ──────────────────────────────────────────────────────────────────

    context(scope: Scope)
    override fun type(type: Type): String = when (type) {
        Type.Void        -> ""           // WGSL has no void return annotation
        Type.Boolean     -> "bool"
        Type.Int         -> "i32"
        Type.UInt        -> "u32"
        Type.Float       -> "f32"
        Type.Int2        -> "vec2<i32>"
        Type.Int3        -> "vec3<i32>"
        Type.Int4        -> "vec4<i32>"
        Type.UInt2       -> "vec2<u32>"
        Type.UInt3       -> "vec3<u32>"
        Type.UInt4       -> "vec4<u32>"
        Type.Float2      -> "vec2<f32>"
        Type.Float3      -> "vec3<f32>"
        Type.Float4      -> "vec4<f32>"
        Type.Float2x2    -> "mat2x2<f32>"
        Type.Float3x3    -> "mat3x3<f32>"
        Type.Float4x4    -> "mat4x4<f32>"
        Type.Sampler     -> "sampler"
        Type.SamplerShadow -> "sampler_comparison"
        is Type.Texture2 -> when (type.type) {
            Type.Int4   -> "texture_2d<i32>"
            else        -> "texture_2d<f32>"
        }
        is Type.Texture3      -> "texture_3d<f32>"
        is Type.Texture2Array -> "texture_2d_array<f32>"
        is Type.TextureCube   -> "texture_cube<f32>"
        is Type.TextureCubeArray -> "texture_cube_array<f32>"
        is Type.TextureMultisample -> "texture_multisampled_2d<f32>"
        is Type.Struct        -> type.name
        is Type.Stage         -> type.name
        is Type.ArraySized    -> "array<${type(type.type)}, ${type.size}>"
        is Type.ArrayUnsized  -> "array<${type(type.type)}>"
        is Type.Ref           -> "ptr<function, ${type(type.type)}>"
        else -> KslLogger.f("Unsupported WGSL type: $type")
    }

    // ── Declaration ───────────────────────────────────────────────────────────
    // WGSL: let = immutable, var = mutable

    context(scope: Scope)
    override fun declare(type: Type, name: String, expr: String?): String =
        if (expr == null) {
            "var $name: ${type(type)};"
        } else {
            "let $name: ${type(type)} = $expr;"
        }

    context(scope: Scope)
    override fun param(type: Type, name: String): String = "$name: ${type.expr}"

    // ── Return ────────────────────────────────────────────────────────────────

    context(scope: FunctionScope)
    override fun returnVoid() = ""   // WGSL: just fall off the end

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
            appendLine("    @location(${field.location}) ${field.name}: ${type(field.type)},")
        }
        appendLine("}")
    }

    // ── Struct ────────────────────────────────────────────────────────────────

    context(scope: ShaderScope)
    override fun field(name: String, type: Type): String {
        return "    $name: ${type.expr},"
    }

    // ── Uniform Buffer ────────────────────────────────────────────────────────────────

    context(scope: ShaderScope)
    override fun uniformBuffer(name: String, type: Type.UniformBuffer): String {
        val fields = type.struct.fields.joinToString("\n") { field(it.name, it.type) }
        return buildString {
            appendLine("struct ${type.struct.name} {")
            appendLine(fields)
            appendLine("};")
            appendLine("@group(${type.group}) @binding(${type.binding}) var<uniform> $name: ${type.struct.name};")
        }
    }

    // ── Storage Buffer ────────────────────────────────────────────────────────────────

    context(scope: ShaderScope)
    override fun storageBuffer(name: String, type: Type.StorageBuffer): String {
        val fields = type.struct.fields.joinToString("\n") { field(it.name, it.type) }
        val access = if (type.access == StorageBuffer.Access.ReadOnly) "read" else "read_write"
        return buildString {
            appendLine("struct ${type.struct.name} {")
            appendLine(fields)
            appendLine("};")
            appendLine("@group(${type.group}) @binding(${type.binding}) var<storage, $access> $name: ${type.struct.name};")
        }
    }

    // ── Entry points ──────────────────────────────────────────────────────────

    context(scope: VertexScope)
    override fun vertexMain(input: String?, output: String?, body: String): String = buildString {
        appendLine("@vertex")
        appendLine("fn main(")
        appendLine("    @builtin(position) position: vec4<f32>,")
        appendLine("    @builtin(vertex_index) vertexIndex: u32,")
        appendLine("    @builtin(instance_index) instanceIndex: u32,")
        if (input != null) {
            appendLine("    input: $input")
        }
        if (output == null) {
            appendLine(") -> void {")
        } else {
            appendLine(") -> $output {")
        }
        appendLine(body)
        appendLine("}")
    }

    context(scope: FragmentScope)
    override fun fragmentMain(input: String?, output: String?, body: String): String = buildString {
        appendLine("@fragment")
        appendLine("fn main(")
        appendLine("    @builtin(frag_coord) fragCoord: vec4<f32>,")
        appendLine("    @builtin(front_facing) frontFacing: bool,")
        if (input != null) {
            appendLine("    input: $input")
        }
        if (output == null) {
            appendLine(") -> void {")
        } else {
            appendLine(") -> $output {")
        }
        appendLine(body)
        appendLine("}")
    }

    context(scope: ComputeScope)
    override fun computeMain(
        workgroupSize: Int,
        body: String
    ): String = buildString {
        appendLine("@compute @workgroup_size($workgroupSize)")
        appendLine("fn main(")
        appendLine("    @builtin(global_invocation_id)    globalInvocationId:    vec3<u32>,")
        appendLine("    @builtin(local_invocation_id)     localInvocationId:     vec3<u32>,")
        appendLine("    @builtin(workgroup_id)            workgroupId:           vec3<u32>,")
        appendLine("    @builtin(local_invocation_index)  localInvocationIndex:  u32,")
        appendLine(") {")
        appendLine(body)
        append("}")
    }

    // ── Helper function ───────────────────────────────────────────────────────

    context(scope: ShaderScope)
    override fun function(returnType: Type, name: String, params: String, body: String): String {
        val ret = type(returnType).let { if (it.isEmpty()) "" else " -> $it" }
        return "fn $name($params)$ret {\n$body\n}\n"
    }

    // ── Flow control ──────────────────────────────────────────────────────────
    // WGSL switch uses braces per case, no break needed

    context(scope: FunctionScope)
    override fun switch(subject: String, body: String) = "switch $subject {\n$body\n}"

    context(scope: SwitchScope)
    override fun case(value: String, body: String) = "case $value: {\n    $body\n}"

    context(scope: SwitchScope)
    override fun default(body: String) = "default: {\n    $body\n}"

    // ── Builtin ───────────────────────────────────────────────────────────────

    context(scope: Scope)
    override fun builtin(builtin: Builtin) = builtin.wgsl

    // ── kotlin.math remapping ─────────────────────────────────────────────────

    override fun kotlinMathName(name: String) = when (name) {
        "ln"       -> "log"
        "truncate" -> "trunc"
        else       -> name
    }

    // ── Texture sampling ──────────────────────────────────────────────────────
    // WGSL: always separate texture + sampler args, texture first

    context(scope: FunctionScope)
    override fun texture(samplerExpr: String, textureExpr: String, uvExpr: String) =
        "textureSample($textureExpr, $samplerExpr, $uvExpr)"

    context(scope: FunctionScope)
    override fun textureBias(samplerExpr: String, textureExpr: String, uvExpr: String, biasExpr: String) =
        "textureSampleBias($textureExpr, $samplerExpr, $uvExpr, $biasExpr)"

    context(scope: FunctionScope)
    override fun textureLod(samplerExpr: String, textureExpr: String, uvExpr: String, lodExpr: String) =
        "textureSampleLevel($textureExpr, $samplerExpr, $uvExpr, $lodExpr)"

    context(scope: FunctionScope)
    override fun textureGrad(samplerExpr: String, textureExpr: String, uvExpr: String, dxExpr: String, dyExpr: String) =
        "textureSampleGrad($textureExpr, $samplerExpr, $uvExpr, $dxExpr, $dyExpr)"

    context(scope: FunctionScope)
    override fun textureShadow(samplerExpr: String, textureExpr: String, uvExpr: String, refZExpr: String) =
        "textureSampleCompare($textureExpr, $samplerExpr, $uvExpr, $refZExpr)"

    // ── Fragment-only ─────────────────────────────────────────────────────────

    context(scope: FragmentScope)
    override fun discard() = "discard;"

    // ── Math ──────────────────────────────────────────────────────────────────

    context(scope: FunctionScope)
    override fun inverseSqrt(expr: String) = "inverseSqrt($expr)"

    context(scope: FunctionScope)
    override fun inverse(expr: String): String {
        // WGSL has no built-in inverse() — requires a helper function
        KslLogger.w("inverse() is not a WGSL built-in. A helper function must be provided.")
        return "inverse_mat($expr)"
    }
}