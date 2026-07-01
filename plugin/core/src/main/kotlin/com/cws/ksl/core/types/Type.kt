package com.cws.ksl.core.types

import com.cws.ksl.*
import com.cws.ksl.core.scopes.Scope
import com.cws.ksl.core.translation.Translator
import com.cws.std.math.matrices.*
import com.cws.std.math.vectors.*

val supportedTypes = setOf(
    // Primitives
    fqn(kotlin.Boolean::class),
    fqn(kotlin.Float::class),
    fqn(kotlin.Int::class),
    fqn(kotlin.UInt::class),
    // Vectors (float)
    fqn(Float2::class),
    fqn(Float3::class),
    fqn(Float4::class),
    // Vectors (int)
    fqn(Int2::class),
    fqn(Int3::class),
    fqn(Int4::class),
    // Vectors (uint)
    fqn(UInt2::class),
    fqn(UInt3::class),
    fqn(UInt4::class),
    // Matrices
    fqn(Mat2::class),
    fqn(Mat3::class),
    fqn(Mat4::class),
    // Samplers
    fqn(Sampler::class),
    fqn(SamplerShadow::class),
    // Textures
    fqn(Texture2D::class),
    fqn(Texture2DInt::class),
    fqn(Texture2DUInt::class),
    fqn(Texture3D::class),
    fqn(Texture2DArray::class),
    fqn(TextureCube::class),
    fqn(TextureCubeArray::class),
    fqn(Texture2DMultisample::class),
)

enum class ShaderType {
    Vertex, Fragment, Compute, Helper;
}

sealed interface Type {

    context(scope: Scope, translator: Translator)
    val expr: String get() = translator.type(this)

    // Primitives
    data object Boolean : Type
    data object Float : Type
    data object Int : Type
    data object UInt : Type

    // Vectors
    data object Float2 : Type
    data object Int2 : Type
    data object UInt2 : Type
    data object Float3 : Type
    data object Int3 : Type
    data object UInt3 : Type
    data object Float4 : Type
    data object Int4 : Type
    data object UInt4 : Type

    // Matrices
    data object Float2x2 : Type
    data object Int2x2 : Type
    data object Float3x3 : Type
    data object Int3x3 : Type
    data object Float4x4 : Type
    data object Int4x4 : Type

    // Void
    data object Void : Type

    // Arrays
    data class ArraySized(val type: Type, val size: kotlin.Int) : Type {
        context(scope: Scope, translator: Translator)
        override val expr: String get() = "${type.expr}[$size]"
    }
    data class ArrayUnsized(val type: Type) : Type {
        context(scope: Scope, translator: Translator)
        override val expr: String get() = "${type.expr}[]"
    }

    // Reference
    data class Ref(val type: Type) : Type

    // Struct
    data class Struct(val name: String, val fields: Array<Field>) : Type {

        context(scope: Scope, translator: Translator)
        override val expr: String get() = "struct $name {\n${
            fields.joinToString("\n") { it.string() }
        }};"

        data class Field(val name: String, val type: Type) {
            context(scope: Scope, translator: Translator)
            fun string(): String = translator.declare(type, name)
        }

    }

    // Stage for input/output interstage communication
    data class Stage(
        val name: String,
        val fields: Array<Field>,
        val mode: Mode,
    ) : Type {

        enum class Mode {
            Input,
            Output,
        }

        context(scope: Scope, translator: Translator)
        override val expr: String get() = translator.stage(ShaderType.Helper, this)

        data class Field(val name: String, val type: Type, val location: kotlin.Int)

    }

    // Uniform Buffer
    data class UniformBuffer(
        val struct: Struct,
        val group: kotlin.Int,
        val binding: kotlin.Int,
    ) : Type {
        context(scope: Scope, translator: Translator)
        override val expr: String get() = struct.expr
    }

    // Storage Buffer
    data class StorageBuffer(
        val struct: Struct,
        val group: kotlin.Int,
        val binding: kotlin.Int,
        val access: com.cws.ksl.StorageBuffer.Access,
    ) : Type {
        context(scope: Scope, translator: Translator)
        override val expr: String get() = struct.expr
    }

    // Textures
    data class Texture1(val type: Type) : Type
    data class Texture2(val type: Type) : Type
    data class Texture3(val type: Type) : Type
    data class Texture2Array(val type: Type) : Type
    data class TextureCube(val type: Type) : Type
    data class TextureCubeArray(val type: Type) : Type
    data class TextureMultisample(val type: Type) : Type

    // Samplers
    data object Sampler : Type
    data object SamplerShadow : Type

}