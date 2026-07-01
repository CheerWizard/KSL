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

class GLSLTranslator : Translator {

    override val tag = "GLSLTranslator"

    // ── Type ──────────────────────────────────────────────────────────────────

    context(scope: Scope)
    override fun type(type: Type): String = when (type) {
        Type.Void        -> "void"
        Type.Boolean     -> "bool"
        Type.Int         -> "int"
        Type.UInt        -> "uint"
        Type.Float       -> "float"
        Type.Int2        -> "ivec2"
        Type.Int3        -> "ivec3"
        Type.Int4        -> "ivec4"
        Type.UInt2       -> "uvec2"
        Type.UInt3       -> "uvec3"
        Type.UInt4       -> "uvec4"
        Type.Float2      -> "vec2"
        Type.Float3      -> "vec3"
        Type.Float4      -> "vec4"
        Type.Float2x2    -> "mat2"
        Type.Float3x3    -> "mat3"
        Type.Float4x4    -> "mat4"
        Type.Sampler     -> "sampler2D"
        Type.SamplerShadow -> "sampler2DShadow"
        is Type.Texture2 -> when (type.type) {
            Type.Int4   -> "itexture2D"
            else        -> "texture2D"
        }
        is Type.Texture3      -> "texture3D"
        is Type.Texture2Array -> "texture2DArray"
        is Type.TextureCube   -> "textureCube"
        is Type.TextureCubeArray -> "textureCubeArray"
        is Type.TextureMultisample -> "texture2DMultisample"
        is Type.Struct        -> type.name
        is Type.Stage         -> type.name
        is Type.ArraySized    -> "${type(type.type)}[${type.size}]"
        is Type.ArrayUnsized  -> "${type(type.type)}[]"
        is Type.Ref           -> "inout ${type(type.type)}"
        else -> KslLogger.f("Unsupported GLSL type: $type")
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
    override fun returnOutput(name: String, args: List<String>, fieldNames: List<String>): String = buildString {
        fieldNames.zip(args).forEach { (field, arg) ->
            appendLine("    out_$field = $arg;")
        }
    }

    // ── I/O struct ────────────────────────────────────────────────────────────

    context(scope: Scope)
    override fun stage(shaderType: ShaderType, stage: Type.Stage): String {
        val qualifier    = if (stage.mode == Type.Stage.Mode.Input) "in" else "out"
        val prefix = if (stage.mode == Type.Stage.Mode.Input) "in_" else "out_"
        return buildString {
            stage.fields.forEach { field ->
                appendLine("layout(location = ${field.location}) $qualifier ${type(field.type)} $prefix${field.name};")
            }
        }
    }

    context(scope: Scope)
    override fun fieldAccess(receiver: String, field: String, receiverType: Type): String {
        return when (receiverType) {
            is Type.Stage if receiverType.mode == Type.Stage.Mode.Input -> "in_$field"
            is Type.Stage if receiverType.mode == Type.Stage.Mode.Output -> "out_$field"
            else -> "$receiver.$field"
        }
    }

    // ── Struct ────────────────────────────────────────────────────────────────

    context(scope: ShaderScope)
    override fun field(name: String, type: Type): String = "    ${type.expr} $name;"

    // ── Uniform Buffer ────────────────────────────────────────────────────────────────

    context(scope: ShaderScope)
    override fun uniformBuffer(name: String, type: Type.UniformBuffer): String {
        val fields = type.struct.fields.joinToString("\n") { field(it.name, it.type) }
        return "layout(set = ${type.group}, binding = ${type.binding}) uniform ${type.struct.name} {\n$fields\n} ${name};\n"
    }

    // ── Storage Buffer ────────────────────────────────────────────────────────────────

    context(scope: ShaderScope)
    override fun storageBuffer(name: String, type: Type.StorageBuffer): String {
        val fields = type.struct.fields.joinToString("\n") { field(it.name, it.type) }
        val access = if (type.access == StorageBuffer.Access.ReadOnly) "readonly" else ""
        return "layout(set = ${type.group}, binding = ${type.binding}) $access buffer ${type.struct.name} {\n$fields\n} ${name};\n"
    }

    // ── Entry points ──────────────────────────────────────────────────────────

    context(scope: VertexScope)
    override fun vertexMain(input: String?, output: String?, body: String): String = buildString {
        appendLine("void main() {")
        appendLine(body)
        appendLine("}")
    }

    context(scope: FragmentScope)
    override fun fragmentMain(input: String?, output: String?, body: String): String = buildString {
        appendLine("void main() {")
        appendLine(body)
        appendLine("}")
    }

    context(scope: ComputeScope)
    override fun computeMain(
        workgroupSize: Int,
        body: String
    ): String = buildString {
        appendLine("void main() {")
        appendLine(body)
        appendLine("}")
    }

    // ── Helper function ───────────────────────────────────────────────────────

    context(scope: ShaderScope)
    override fun function(returnType: Type, name: String, params: String, body: String): String =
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
    override fun builtin(builtin: Builtin) = builtin.glsl

    // ── kotlin.math remapping ─────────────────────────────────────────────────

    override fun kotlinMathName(name: String) = when (name) {
        "ln"       -> "log"
        "atan2"    -> "atan"
        "truncate" -> "trunc"
        else       -> name
    }

    // ── Texture sampling ──────────────────────────────────────────────────────
    // GLSL Vulkan: runtime-combined sampler2D constructor

    context(scope: FunctionScope)
    override fun texture(samplerExpr: String, textureExpr: String, uvExpr: String) =
        "texture(sampler2D($textureExpr, $samplerExpr), $uvExpr)"

    context(scope: FunctionScope)
    override fun textureBias(samplerExpr: String, textureExpr: String, uvExpr: String, biasExpr: String) =
        "texture(sampler2D($textureExpr, $samplerExpr), $uvExpr, $biasExpr)"

    context(scope: FunctionScope)
    override fun textureLod(samplerExpr: String, textureExpr: String, uvExpr: String, lodExpr: String) =
        "textureLod(sampler2D($textureExpr, $samplerExpr), $uvExpr, $lodExpr)"

    context(scope: FunctionScope)
    override fun textureGrad(samplerExpr: String, textureExpr: String, uvExpr: String, dxExpr: String, dyExpr: String) =
        "textureGrad(sampler2D($textureExpr, $samplerExpr), $uvExpr, $dxExpr, $dyExpr)"

    context(scope: FunctionScope)
    override fun textureShadow(samplerExpr: String, textureExpr: String, uvExpr: String, refZExpr: String) =
        "texture(sampler2DShadow($textureExpr, $samplerExpr), vec3($uvExpr, $refZExpr))"

    // ── Fragment-only ─────────────────────────────────────────────────────────

    context(scope: FragmentScope)
    override fun discard() = "discard;"

    // ── Math ──────────────────────────────────────────────────────────────────

    context(scope: FunctionScope)
    override fun inverseSqrt(expr: String) = "inversesqrt($expr)"

    context(scope: FunctionScope)
    override fun inverse(expr: String) = "inverse($expr)"
}