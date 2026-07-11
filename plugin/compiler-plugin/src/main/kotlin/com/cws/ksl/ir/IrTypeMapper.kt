@file:OptIn(ExperimentalUnsignedTypes::class)

package com.cws.ksl.ir

import com.cws.ksl.*
import com.cws.ksl.core.KslLogger
import com.cws.ksl.core.KslAnalyzer
import com.cws.ksl.core.types.KslType
import com.cws.ksl.core.types.KslTypes
import com.cws.ksl.core.types.fqn
import org.jetbrains.kotlin.DeprecatedForRemovalCompilerApi
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrField
import org.jetbrains.kotlin.ir.declarations.IrProperty
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.types.*
import org.jetbrains.kotlin.ir.util.*
import org.jetbrains.kotlin.name.FqName

class IrTypeMapper(
    private val analyzer: KslAnalyzer
) {

    val location = FqName(fqn(KslLocation::class))
    val array = FqName(fqn(KslArray::class))
    val shader = FqName(fqn(KslShader::class))
    val shaderInput = FqName(fqn(KslInput::class))
    val shaderOutput = FqName(fqn(KslOutput::class))
    val shaderStruct = FqName(fqn(KslStruct::class))
    val uniformBuffer = FqName(fqn(KslUniformBuffer::class))
    val storageBuffer = FqName(fqn(KslStorageBuffer::class))

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    fun map(irField: IrField): KslType {
        val fqn = irField.type.fqn()
        val group = irField.getField("group", 0)
        val binding = irField.getField("binding", 0)
        return when (fqn) {
            // Samplers
            fqn(Sampler::class) -> KslType.Sampler(group, binding)
            fqn(SamplerShadow::class) -> KslType.SamplerShadow(group, binding)
            // Textures
            fqn(Texture2D::class) -> KslType.Texture2(KslType.Float, group, binding)
            fqn(Texture2DInt::class) -> KslType.Texture2(KslType.Int, group, binding)
            fqn(Texture2DUInt::class) -> KslType.Texture2(KslType.UInt, group, binding)
            fqn(Texture3D::class) -> KslType.Texture3(KslType.Float, group, binding)
            fqn(Texture2DArray::class) -> KslType.Texture2Array(KslType.Float, group, binding)
            fqn(TextureCube::class) -> KslType.TextureCube(KslType.Float, group, binding)
            fqn(TextureCubeArray::class) -> KslType.TextureCubeArray(KslType.Float, group, binding)
            fqn(Texture2DMultisample::class) -> KslType.TextureMultisample(KslType.Float, group, binding)
            else -> map(irField.type)
        }
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    fun map(irType: IrType): KslType {
        val annotatedArray = irType.hasAnnotation(array)

        when {
            irType.isFloat() || irType.isDouble() -> return KslType.Float
            irType.isInt() || irType.isLong() -> return KslType.Int
            irType.isUInt() || irType.isULong() -> return KslType.UInt
            irType.isBoolean() -> return KslType.Boolean
            irType.isUnit() -> return KslType.Void
            irType.isFloatArray() -> {
                if (annotatedArray) {
                    return KslType.ArraySized(KslType.Float, 0)
                } else {
                    KslLogger.e("FloatArray must be annotated with @KslArray(N) annotation.")
                }
            }
            irType.isIntArray() -> {
                if (annotatedArray) {
                    return KslType.ArraySized(KslType.Int, 0)
                } else {
                    KslLogger.e("IntArray must be annotated with @KslArray(N) annotation.")
                }
            }
            irType.isUIntArray() -> {
                if (annotatedArray) {
                    return KslType.ArraySized(KslType.UInt, 0)
                } else {
                    KslLogger.e("UIntArray must be annotated with @KslArray(N) annotation.")
                }
            }
        }

        val fqn = irType.fqn()
        val owner = irType.classOrNull?.owner

        KslTypes.runtimeTypes[fqn]?.let { return it }

        if (irType.isArray()) {
            if (owner == null) KslLogger.e("Unsupported shader type: ${irType.render()}")
            if (annotatedArray) {
                return owner.toArray(irType)
            } else {
                KslLogger.e("$fqn must be annotated with @KslArray(N) annotation.")
            }
        }

        return when {
            owner?.hasAnnotation(shaderStruct) == true -> owner.toStruct()
            owner?.hasAnnotation(shaderInput) == true -> owner.toStage(KslType.Stage.Mode.Input)
            owner?.hasAnnotation(shaderOutput) == true -> owner.toStage(KslType.Stage.Mode.Output)
            owner?.hasAnnotation(uniformBuffer) == true -> owner.toUniformBuffer()
            owner?.hasAnnotation(storageBuffer) == true -> owner.toStorageBuffer()
            else -> KslLogger.e("Unsupported shader type: ${irType.render()}")
        }
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    private fun IrType.fqn(): String? = classOrNull?.owner?.fqNameWhenAvailable?.asString()

    private fun IrType.arrayElementType(): IrType? {
        val simpleType = this as? IrSimpleType ?: return null
        return (simpleType.arguments.firstOrNull() as? IrSimpleType)
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class, DeprecatedForRemovalCompilerApi::class)
    private fun IrClass.toArray(irType: IrType): KslType {
        val size = getAnnotationValue(array, KslArray::size.name, KslArray.UNSIZED)
        val elementType = mapArrayElementType(irType)
        return if (size == KslArray.UNSIZED) {
            KslType.ArrayUnsized(elementType)
        } else {
            KslType.ArraySized(elementType, size)
        }
    }

    private fun mapArrayElementType(irType: IrType): KslType {
        val elementType = irType.arrayElementType()
            ?: KslLogger.e("Unsupported NULL array element shader type of ${irType.render()}")
        val elementTypeName = elementType.fqn()
        if (analyzer.isSupportedElementType(elementTypeName)) {
            return map(elementType)
        } else {
            KslLogger.e("Unsupported array element shader type: ${elementType.render()}")
        }
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class, DeprecatedForRemovalCompilerApi::class)
    private fun IrClass.toStage(
        mode: KslType.Stage.Mode
    ): KslType.Stage {
        val fields = declarations
            .filterIsInstance<IrProperty>()
            .mapIndexed { i, prop ->
                val location = prop.backingField.getAnnotationValue(location, KslLocation::index.name, i)
                KslType.Stage.Field(prop.name.asString(), map(prop.getter!!.returnType), location)
            }
        return KslType.Stage(name.asString(), fields.toTypedArray(), mode)
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class)
    private fun IrClass.toStruct(): KslType.Struct {
        val fields = declarations
            .filterIsInstance<IrProperty>()
            .map {
                KslType.Struct.Field(it.name.asString(), map(it.getter!!.returnType))
            }
        return KslType.Struct(name.asString(), fields.toTypedArray())
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class, DeprecatedForRemovalCompilerApi::class)
    private fun IrClass.toUniformBuffer(): KslType.UniformBuffer {
        return KslType.UniformBuffer(
            toStruct(),
            getAnnotationValue(uniformBuffer, KslUniformBuffer::group.name, 0),
            getAnnotationValue(uniformBuffer, KslUniformBuffer::binding.name, 0),
        )
    }

    @OptIn(UnsafeDuringIrConstructionAPI::class, DeprecatedForRemovalCompilerApi::class)
    private fun IrClass.toStorageBuffer(): KslType.StorageBuffer {
        return KslType.StorageBuffer(
            toStruct(),
            getAnnotationValue(storageBuffer, KslStorageBuffer::group.name, 0),
            getAnnotationValue(storageBuffer, KslStorageBuffer::binding.name, 0),
            getAnnotationValue(storageBuffer, KslStorageBuffer::readOnly.name, false),
        )
    }

    private fun IrType.isUIntArray() = fqn() == fqn(UIntArray::class)
}