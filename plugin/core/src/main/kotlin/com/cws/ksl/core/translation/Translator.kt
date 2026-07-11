package com.cws.ksl.core.translation

import com.cws.ksl.core.types.Builtin
import com.cws.ksl.core.scopes.ComputeScope
import com.cws.ksl.core.scopes.FragmentScope
import com.cws.ksl.core.scopes.FunctionScope
import com.cws.ksl.core.scopes.Scope
import com.cws.ksl.core.scopes.ShaderScope
import com.cws.ksl.core.scopes.SwitchScope
import com.cws.ksl.core.types.KslType
import com.cws.ksl.core.scopes.VertexScope
import com.cws.ksl.core.types.KslShaderType

interface Translator {

    val tag: String

    // ── Header ─────────────────────────────────────────────────────────────
    context(scope: ShaderScope)
    fun header(shaderType: KslShaderType, shaderName: String): String

    // ── Type name ─────────────────────────────────────────────────────────────

    context(scope: Scope)
    fun type(type: KslType): String

    // ── Declaration ───────────────────────────────────────────────────────────

    context(scope: Scope)
    fun declare(type: KslType, name: String, expr: String? = null): String

    // ── Const ───────────────────────────────────────────────────────────

    context(scope: ShaderScope)
    fun const(type: KslType, name: String, expr: String): String

    // ── Shared ───────────────────────────────────────────────────────────

    context(scope: ComputeScope)
    fun shared(type: KslType, name: String, expr: String? = null): String

    // ── Params ───────────────────────────────────────────────────────────

    context(scope: Scope)
    fun param(type: KslType, name: String): String = "${type(type)} $name"

    // ── Constructor ───────────────────────────────────────────────────────────

    context(scope: FunctionScope)
    fun construct(type: KslType, args: String): String =
        "${with(scope) { type(type) }}($args)"

    // ── Operators ─────────────────────────────────────────────────────────────

    context(scope: FunctionScope)
    fun op(left: String, op: String, right: String): String =
        "($left $op $right)"

    // ── Assignment ────────────────────────────────────────────────────────────

    context(scope: FunctionScope)
    fun assign(target: String, value: String): String =
        "$target = $value;"

    // ── Return ────────────────────────────────────────────────────────────────

    context(scope: FunctionScope)
    fun returnVoid(): String

    context(scope: FunctionScope)
    fun returnValue(expr: String): String

    context(scope: FunctionScope)
    fun returnOutput(
        name: String,
        args: List<String>,
        fieldNames: List<String>,
    ): String

    // ── Field access ────────────────────────────────────────────────────────────

    context(scope: Scope)
    fun fieldAccess(receiver: String, field: String, receiverType: KslType): String = "$receiver.$field"

    // ── I/O struct ────────────────────────────────────────────────────────────

    context(scope: Scope)
    fun stage(shaderType: KslShaderType, stage: KslType.Stage): String

    // ── Struct ───────────────────────────────────────────────────────────

    context(scope: ShaderScope)
    fun field(name: String, type: KslType): String

    context(scope: ShaderScope)
    fun structEnding(): String = ";"

    context(scope: ShaderScope)
    fun struct(type: KslType.Struct): String = buildString {
        appendLine("struct ${type.name} {")
        type.fields.forEach {
            appendLine(field(it.name, it.type))
        }
        appendLine("}${structEnding()}")
    }


    // ── Uniform Buffer ───────────────────────────────────────────────────────────

    context(scope: ShaderScope)
    fun uniformBuffer(name: String, type: KslType.UniformBuffer): String

    // ── Storage Buffer ───────────────────────────────────────────────────────────

    context(scope: ShaderScope)
    fun storageBuffer(name: String, type: KslType.StorageBuffer): String

    // ── Entry points ──────────────────────────────────────────────────────────

    context(scope: VertexScope)
    fun vertexMain(input: String?, output: String?, body: String): String

    context(scope: FragmentScope)
    fun fragmentMain(input: String?, output: String?, body: String): String

    context(scope: ComputeScope)
    fun computeMain(workgroupSize: Int, body: String): String

    // ── Helper functions ──────────────────────────────────────────────────────

    context(scope: ShaderScope)
    fun function(returnType: KslType, name: String, params: String, body: String): String

    // ── Flow control ──────────────────────────────────────────────────────────

    context(scope: FunctionScope)
    fun switch(subject: String, body: String): String

    context(scope: SwitchScope)
    fun case(value: String, body: String): String

    context(scope: SwitchScope)
    fun default(body: String): String

    // ── Builtin variable ──────────────────────────────────────────────────────

    context(scope: Scope)
    fun builtin(builtin: Builtin): String

    // ── kotlin.math name remapping ────────────────────────────────────────────

    fun math(name: String): String = name

    // ── helper for pow function ────────────────────────────────────────────

    context(scope: FunctionScope)
    fun broadcastToMatch(expr: String, from: KslType, to: KslType): String =
        if (from == KslType.Float && to != KslType.Float) "${type(to)}($expr)" else expr

    // ── Math that differs per target ──────────────────────────────────────────

    context(scope: FunctionScope)
    fun inverseSqrt(expr: String): String

    context(scope: FunctionScope)
    fun inverse(expr: String): String

    // ── Texture declaration ──

    context(scope: ShaderScope)
    fun textureDeclare(name: String, type: KslType.Resource): String

    // ── Sampler declaration ──

    context(scope: ShaderScope)
    fun samplerDeclare(name: String, type: KslType.Resource): String

    // ── Texture sampling ──

    // Regular 2D texture sample
    context(scope: FunctionScope)
    fun texture(samplerExpr: String, textureExpr: String, uvExpr: String): String

    // With bias
    context(scope: FunctionScope)
    fun textureBias(samplerExpr: String, textureExpr: String, uvExpr: String, biasExpr: String): String

    // With explicit LOD
    context(scope: FunctionScope)
    fun textureLod(samplerExpr: String, textureExpr: String, uvExpr: String, lodExpr: String): String

    // With explicit gradients
    context(scope: FunctionScope)
    fun textureGrad(samplerExpr: String, textureExpr: String, uvExpr: String, dxExpr: String, dyExpr: String): String

    // Shadow/depth comparison
    context(scope: FunctionScope)
    fun textureShadow(samplerExpr: String, textureExpr: String, uvExpr: String, refZExpr: String): String

    // ── Fragment-only ─────────────────────────────────────────────────────────

    context(scope: FragmentScope)
    fun discard(): String

    // ── Compute-only ─────────────────────────────────────────────────────────

    context(scope: ComputeScope)
    fun barrier(): String

    context(scope: ComputeScope)
    fun memoryBarrier(): String

    context(scope: ComputeScope)
    fun groupMemoryBarrier(): String
}