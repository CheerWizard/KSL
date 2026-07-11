package com.cws.ksl.intellij.type

import com.cws.ksl.KslArray
import com.cws.ksl.KslLocation
import com.cws.ksl.KslStorageBuffer
import com.cws.ksl.KslUniformBuffer
import com.cws.ksl.core.KslLogger
import com.cws.ksl.core.quickfix.KslQuickFixes
import com.cws.ksl.core.types.KslType
import com.cws.ksl.core.types.KslTypes
import com.cws.ksl.core.types.fqn
import org.jetbrains.kotlin.analysis.api.KaExperimentalApi
import org.jetbrains.kotlin.analysis.api.KaSession
import org.jetbrains.kotlin.analysis.api.symbols.KaClassSymbol
import org.jetbrains.kotlin.analysis.api.symbols.KaPropertySymbol
import org.jetbrains.kotlin.analysis.api.types.KaClassType
import org.jetbrains.kotlin.analysis.api.types.KaStarTypeProjection
import org.jetbrains.kotlin.analysis.api.types.KaType
import org.jetbrains.kotlin.analysis.api.types.KaTypeArgumentWithVariance
import org.jetbrains.kotlin.types.Variance
import kotlin.collections.get

class KaTypeMapper {

    @OptIn(KaExperimentalApi::class)
    context(session: KaSession)
    fun map(kaType: KaType, propertySymbol: KaPropertySymbol? = null): KslType {
        with(session) {
            when {
                kaType.isFloatType || kaType.isDoubleType -> return KslType.Float
                kaType.isIntType || kaType.isLongType -> return KslType.Int
                kaType.isUIntType || kaType.isULongType -> return KslType.UInt
                kaType.isBooleanType -> return KslType.Boolean
                kaType.isUnitType -> return KslType.Void
            }

            val classType = kaType as? KaClassType
            val symbol = classType?.symbol as? KaClassSymbol
            val fqn = classType?.classId?.asFqNameString()

            KslTypes.runtimeTypes[fqn]?.let { return it }

            val annotatedArray = propertySymbol?.isAnnotatedArray() == true

            if (kaType.isArrayOrPrimitiveArray) {
                if (!annotatedArray) {
                    KslLogger.e(
                        "${kaType.render(position = Variance.INVARIANT)} must be annotated with @KslArray(N).",
                        quickFixes = KslQuickFixes.addKslArrayAnnotation,
                    )
                }
                return kaType.toArray(fqn)
            }

            return when {
                symbol?.hasAnnotation(KaAnnotations.shaderStruct) == true -> symbol.toStruct()
                symbol?.hasAnnotation(KaAnnotations.shaderInput) == true -> symbol.toStage(KslType.Stage.Mode.Input)
                symbol?.hasAnnotation(KaAnnotations.shaderOutput) == true -> symbol.toStage(KslType.Stage.Mode.Output)
                symbol?.hasAnnotation(KaAnnotations.uniformBuffer) == true -> symbol.toUniformBuffer()
                symbol?.hasAnnotation(KaAnnotations.storageBuffer) == true -> symbol.toStorageBuffer()
                symbol?.hasAnnotation(KaAnnotations.shader) == true -> KslType.Shader(symbol.name?.asString() ?: "")
                else -> KslLogger.e("Type ${kaType.render(position = Variance.INVARIANT)} is not supported in shaders.")
            }
        }
    }

    @OptIn(ExperimentalUnsignedTypes::class, KaExperimentalApi::class)
    context(session: KaSession)
    private fun KaType.toArray(fqn: String?): KslType {
        with(session) {
            if (this !is KaClassType) KslLogger.e("$fqn is not supported in shaders.")

            val size = getAnnotationValue(KaAnnotations.array, KslArray::size.name, KslArray.UNSIZED)

            val elementType = when (fqn) {
                fqn(FloatArray::class) -> KslType.Float
                fqn(IntArray::class) -> KslType.Int
                fqn(UIntArray::class) -> KslType.UInt
                fqn(BooleanArray::class) -> KslLogger.e("BooleanArray is not supported in shaders. Please use UIntArray or IntArray instead.")
                else -> {
                    when (val arg = typeArguments.firstOrNull()) {
                        is KaTypeArgumentWithVariance -> map(arg.type)
                        is KaStarTypeProjection -> KslLogger.e("Array<*> wildcard types are not supported in shaders. Please use concrete types instead.")
                        else -> KslLogger.e("Type ${this.render(position = Variance.INVARIANT)} is not supported in shaders.")
                    }
                }
            }

            return if (size == KslArray.UNSIZED) {
                KslType.ArrayUnsized(elementType)
            } else {
                KslType.ArraySized(elementType, size)
            }
        }
    }

    context(session: KaSession)
    private fun KaClassSymbol.toStruct(): KslType.Struct {
        with(session) {
            val fields = declaredMemberScope
                .callables
                .filterIsInstance<KaPropertySymbol>()
                .map {
                    KslType.Struct.Field(it.name.asString(), map(it.getter!!.returnType, it))
                }
                .toList()
            return KslType.Struct(name?.asString().orEmpty(), fields.toTypedArray())
        }
    }

    context(session: KaSession)
    private fun KaClassSymbol.toStage(mode: KslType.Stage.Mode): KslType.Stage {
        with(session) {
            val fields = declaredMemberScope
                .callables
                .filterIsInstance<KaPropertySymbol>()
                .mapIndexed { i, prop ->
                    val location = prop.getAnnotationValue(KaAnnotations.location, KslLocation::index.name, i)
                    KslType.Stage.Field(
                        name = prop.name.asString(),
                        type = map(prop.getter!!.returnType, prop),
                        location = location,
                    )
                }
                .toList()
            return KslType.Stage(name?.asString().orEmpty(), fields.toTypedArray(), mode)
        }
    }

    context(session: KaSession)
    private fun KaClassSymbol.toUniformBuffer(): KslType.UniformBuffer {
        return KslType.UniformBuffer(
            toStruct(),
            getAnnotationValue(KaAnnotations.uniformBuffer, KslUniformBuffer::group.name, 0),
            getAnnotationValue(KaAnnotations.uniformBuffer, KslUniformBuffer::binding.name, 0),
        )
    }

    context(session: KaSession)
    private fun KaClassSymbol.toStorageBuffer(): KslType.StorageBuffer {
        return KslType.StorageBuffer(
            toStruct(),
            getAnnotationValue(KaAnnotations.storageBuffer, KslStorageBuffer::group.name, 0),
            getAnnotationValue(KaAnnotations.storageBuffer, KslStorageBuffer::binding.name, 0),
            getAnnotationValue(KaAnnotations.storageBuffer, KslStorageBuffer::readOnly.name, false),
        )
    }

}