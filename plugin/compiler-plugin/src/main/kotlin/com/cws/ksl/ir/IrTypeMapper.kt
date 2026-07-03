package com.cws.ksl.ir

import com.cws.ksl.*
import com.cws.ksl.core.KslLogger
import com.cws.ksl.core.types.Type
import com.cws.ksl.core.types.fqn
import com.cws.std.math.vectors.*
import com.cws.std.math.matrices.*
import org.jetbrains.kotlin.DeprecatedForRemovalCompilerApi
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrField
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.*
import org.jetbrains.kotlin.ir.util.*
import org.jetbrains.kotlin.name.FqName

class IrTypeMapper {

    val location = FqName(fqn(Location::class))
    val shader = FqName(fqn(Shader::class))
    val shaderInput = FqName(fqn(ShaderInput::class))
    val shaderOutput = FqName(fqn(ShaderOutput::class))
    val shaderStruct = FqName(fqn(ShaderStruct::class))
    val uniformBuffer = FqName(fqn(UniformBuffer::class))
    val storageBuffer = FqName(fqn(StorageBuffer::class))

    private val runtimeTypes = mapOf(
        // Vectors (float)
        fqn(Float2::class) to Type.Float2,
        fqn(Float3::class) to Type.Float3,
        fqn(Float4::class) to Type.Float4,
        // Vectors (int)
        fqn(Int2::class) to Type.Int2,
        fqn(Int3::class) to Type.Int3,
        fqn(Int4::class) to Type.Int4,
        // Vectors (uint)
        fqn(UInt2::class) to Type.UInt2,
        fqn(UInt3::class) to Type.UInt3,
        fqn(UInt4::class) to Type.UInt4,
        // Matrices
        fqn(Mat2::class) to Type.Float2x2,
        fqn(Mat3::class) to Type.Float3x3,
        fqn(Mat4::class) to Type.Float4x4,
        // Samplers
        fqn(Sampler::class)              to Type.Sampler(0, 0),
        fqn(SamplerShadow::class)        to Type.SamplerShadow(0, 0),
        // Textures
        fqn(Texture2D::class)            to Type.Texture2(Type.Float4, 0, 0),
        fqn(Texture2DInt::class)         to Type.Texture2(Type.Int4,   0, 0),
        fqn(Texture2DUInt::class)        to Type.Texture2(Type.UInt4,  0, 0),
        fqn(Texture3D::class)            to Type.Texture3(Type.Float4, 0, 0),
        fqn(Texture2DArray::class)       to Type.Texture2Array(Type.Float4,  0, 0),
        fqn(TextureCube::class)          to Type.TextureCube(Type.Float4,    0, 0),
        fqn(TextureCubeArray::class)     to Type.TextureCubeArray(Type.Float4, 0, 0),
        fqn(Texture2DMultisample::class) to Type.TextureMultisample(Type.Float4, 0, 0),
    )

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    fun map(irField: IrField): Type {
        val fqn = irField.type.classOrNull?.owner?.fqNameWhenAvailable?.asString()
        val group = irField.getField("group", 0)
        val binding = irField.getField("binding", 0)
        return when (fqn) {
            // Samplers
            fqn(Sampler::class) -> Type.Sampler(group, binding)
            fqn(SamplerShadow::class) -> Type.SamplerShadow(group, binding)
            // Textures
            fqn(Texture2D::class) -> Type.Texture2(Type.Float, group, binding)
            fqn(Texture2DInt::class) -> Type.Texture2(Type.Int, group, binding)
            fqn(Texture2DUInt::class) -> Type.Texture2(Type.UInt, group, binding)
            fqn(Texture3D::class) -> Type.Texture3(Type.Float, group, binding)
            fqn(Texture2DArray::class) -> Type.Texture2Array(Type.Float, group, binding)
            fqn(TextureCube::class) -> Type.TextureCube(Type.Float, group, binding)
            fqn(TextureCubeArray::class) -> Type.TextureCubeArray(Type.Float, group, binding)
            fqn(Texture2DMultisample::class) -> Type.TextureMultisample(Type.Float, group, binding)
            else -> {
                KslLogger.f("Unsupported shader type: ${irField.type.render()}")
            }
        }
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    fun map(irType: IrType): Type {
        if (irType.isFloat() || irType.isDouble()) return Type.Float
        if (irType.isInt() || irType.isLong())     return Type.Int
        if (irType.isUInt() || irType.isULong())   return Type.UInt
        if (irType.isBoolean()) return Type.Boolean
        if (irType.isUnit())    return Type.Void

        val fqn = irType.classOrNull?.owner?.fqNameWhenAvailable?.asString()
        val owner = irType.classOrNull?.owner

        runtimeTypes[fqn]?.let { return it }

        return when {
            owner?.hasAnnotation(shaderStruct) == true -> owner.toStruct()
            owner?.hasAnnotation(shaderInput) == true -> owner.toStage(Type.Stage.Mode.Input)
            owner?.hasAnnotation(shaderOutput) == true -> owner.toStage(Type.Stage.Mode.Output)
            owner?.hasAnnotation(uniformBuffer) == true -> owner.toUniformBuffer()
            owner?.hasAnnotation(storageBuffer) == true -> owner.toStorageBuffer()
            else -> {
                KslLogger.f("Unsupported shader type: ${irType.render()}")
            }
        }
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class, DeprecatedForRemovalCompilerApi::class)
    private fun IrClass.toStage(
        mode: Type.Stage.Mode
    ): Type.Stage {
        val fields = declarations
            .filterIsInstance<IrProperty>()
            .mapIndexed { i, prop ->
                val location = prop.backingField.getAnnotationValue(location, Location::index.name, i)
                Type.Stage.Field(prop.name.asString(), map(prop.getter!!.returnType), location)
            }
        return Type.Stage(name.asString(), fields.toTypedArray(), mode)
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    private fun IrClass.toStruct(): Type.Struct {
        val fields = declarations
            .filterIsInstance<IrProperty>()
            .map {
                Type.Struct.Field(it.name.asString(), map(it.getter!!.returnType))
            }
        return Type.Struct(name.asString(), fields.toTypedArray())
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class, DeprecatedForRemovalCompilerApi::class)
    private fun IrClass.toUniformBuffer(): Type.UniformBuffer {
        return Type.UniformBuffer(
            toStruct(),
            getAnnotationValue(uniformBuffer, UniformBuffer::group.name, 0),
            getAnnotationValue(uniformBuffer, UniformBuffer::binding.name, 0),
        )
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class, DeprecatedForRemovalCompilerApi::class)
    private fun IrClass.toStorageBuffer(): Type.StorageBuffer {
        return Type.StorageBuffer(
            toStruct(),
            getAnnotationValue(storageBuffer, StorageBuffer::group.name, 0),
            getAnnotationValue(storageBuffer, StorageBuffer::binding.name, 0),
            getAnnotationValue(storageBuffer, StorageBuffer::readOnly.name, false),
        )
    }
}