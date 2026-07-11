@file:OptIn(ExperimentalUnsignedTypes::class)

package com.cws.ksl.core.types

import com.cws.ksl.*
import com.cws.ksl.core.scopes.Scope
import com.cws.ksl.core.translation.Translator
import com.cws.std.math.matrices.*
import com.cws.std.math.vectors.*
import org.lwjgl.util.shaderc.Shaderc.shaderc_compute_shader
import org.lwjgl.util.shaderc.Shaderc.shaderc_fragment_shader
import org.lwjgl.util.shaderc.Shaderc.shaderc_vertex_shader

object KslTypes {

    val supportedPrimitiveArrays = setOf(
        fqn(kotlin.FloatArray::class),
        fqn(kotlin.IntArray::class),
        fqn(kotlin.UIntArray::class),
    )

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

    val runtimeTypes = mapOf(
        // Vectors (float)
        fqn(Float2::class) to KslType.Float2,
        fqn(Float3::class) to KslType.Float3,
        fqn(Float4::class) to KslType.Float4,
        // Vectors (int)
        fqn(Int2::class) to KslType.Int2,
        fqn(Int3::class) to KslType.Int3,
        fqn(Int4::class) to KslType.Int4,
        // Vectors (uint)
        fqn(UInt2::class) to KslType.UInt2,
        fqn(UInt3::class) to KslType.UInt3,
        fqn(UInt4::class) to KslType.UInt4,
        // Matrices
        fqn(Mat2::class) to KslType.Float2x2,
        fqn(Mat3::class) to KslType.Float3x3,
        fqn(Mat4::class) to KslType.Float4x4,
        // Samplers
        fqn(Sampler::class)              to KslType.Sampler(0, 0),
        fqn(SamplerShadow::class)        to KslType.SamplerShadow(0, 0),
        // Textures
        fqn(Texture2D::class)            to KslType.Texture2(KslType.Float4, 0, 0),
        fqn(Texture2DInt::class)         to KslType.Texture2(KslType.Int4,   0, 0),
        fqn(Texture2DUInt::class)        to KslType.Texture2(KslType.UInt4,  0, 0),
        fqn(Texture3D::class)            to KslType.Texture3(KslType.Float4, 0, 0),
        fqn(Texture2DArray::class)       to KslType.Texture2Array(KslType.Float4,  0, 0),
        fqn(TextureCube::class)          to KslType.TextureCube(KslType.Float4,    0, 0),
        fqn(TextureCubeArray::class)     to KslType.TextureCubeArray(KslType.Float4, 0, 0),
        fqn(Texture2DMultisample::class) to KslType.TextureMultisample(KslType.Float4, 0, 0),
    )

}

enum class KslShaderType(val value: Int) {
    Vertex(shaderc_vertex_shader),
    Fragment(shaderc_fragment_shader),
    Compute(shaderc_compute_shader),
    Helper(0);
}

sealed interface KslType {

    context(scope: Scope, translator: Translator)
    val expr: String get() = translator.type(this)

    // rules markers
    interface AllowedInShaderField

    interface Primitive : KslType

    data object Boolean : Primitive
    data object Float : Primitive
    data object Int : Primitive
    data object UInt : Primitive

    interface Vector : KslType

    data object Float2 : Vector
    data object Int2 : Vector
    data object UInt2 : Vector
    data object Float3 : Vector
    data object Int3 : Vector
    data object UInt3 : Vector
    data object Float4 : Vector
    data object Int4 : Vector
    data object UInt4 : Vector

    interface Matrix : KslType

    data object Float2x2 : Matrix
    data object Int2x2 : Matrix
    data object Float3x3 : Matrix
    data object Int3x3 : Matrix
    data object Float4x4 : Matrix
    data object Int4x4 : Matrix

    // Void
    data object Void : KslType

    // Arrays
    data class ArraySized(val element: KslType, val size: kotlin.Int) : KslType {
        context(scope: Scope, translator: Translator)
        override val expr: String get() = "${element.expr}[$size]"
    }
    data class ArrayUnsized(val element: KslType) : KslType {
        context(scope: Scope, translator: Translator)
        override val expr: String get() = "${element.expr}[]"
    }

    // Shader includes
    data class Shader(val name: String) : KslType, AllowedInShaderField

    // Reference
    data class Ref(val type: KslType) : KslType

    // Struct
    data class Struct(val name: String, val fields: Array<Field>) : KslType {
        data class Field(val name: String, val type: KslType)
    }

    // Stage for input/output interstage communication
    data class Stage(
        val name: String,
        val fields: Array<Field>,
        val mode: Mode,
    ) : KslType {

        enum class Mode {
            Input,
            Output,
        }

        context(scope: Scope, translator: Translator)
        override val expr: String get() = translator.stage(KslShaderType.Helper, this)

        data class Field(val name: String, val type: KslType, val location: kotlin.Int)

    }

    // Uniform Buffer
    data class UniformBuffer(
        val struct: Struct,
        val group: kotlin.Int,
        val binding: kotlin.Int,
    ) : KslType, AllowedInShaderField {
        context(scope: Scope, translator: Translator)
        override val expr: String get() = struct.expr
    }

    // Storage Buffer
    data class StorageBuffer(
        val struct: Struct,
        val group: kotlin.Int,
        val binding: kotlin.Int,
        val readOnly: kotlin.Boolean,
    ) : KslType, AllowedInShaderField {
        context(scope: Scope, translator: Translator)
        override val expr: String get() = struct.expr
    }

    interface Resource : KslType, AllowedInShaderField {
        val group: kotlin.Int
        val binding: kotlin.Int
    }

    // Textures
    data class Texture1(val type: KslType, override val group: kotlin.Int, override val binding: kotlin.Int) : Resource
    data class Texture2(val type: KslType, override val group: kotlin.Int, override val binding: kotlin.Int) : Resource
    data class Texture3(val type: KslType, override val group: kotlin.Int, override val binding: kotlin.Int) : Resource
    data class Texture2Array(val type: KslType, override val group: kotlin.Int, override val binding: kotlin.Int) : Resource
    data class TextureCube(val type: KslType, override val group: kotlin.Int, override val binding: kotlin.Int) : Resource
    data class TextureCubeArray(val type: KslType, override val group: kotlin.Int, override val binding: kotlin.Int) : Resource
    data class TextureMultisample(val type: KslType, override val group: kotlin.Int, override val binding: kotlin.Int) : Resource

    // Samplers
    data class Sampler(override val group: kotlin.Int, override val binding: kotlin.Int) : Resource
    data class SamplerShadow(override val group: kotlin.Int, override val binding: kotlin.Int) : Resource

}