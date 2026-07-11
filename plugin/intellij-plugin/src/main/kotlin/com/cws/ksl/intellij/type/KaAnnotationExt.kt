package com.cws.ksl.intellij.type

import com.cws.ksl.KslArray
import com.cws.ksl.KslInput
import com.cws.ksl.KslLocation
import com.cws.ksl.KslOutput
import com.cws.ksl.KslShader
import com.cws.ksl.KslStorageBuffer
import com.cws.ksl.KslStruct
import com.cws.ksl.KslUniformBuffer
import com.cws.ksl.core.types.fqn
import org.jetbrains.kotlin.analysis.api.KaSession
import org.jetbrains.kotlin.analysis.api.annotations.KaAnnotated
import org.jetbrains.kotlin.analysis.api.annotations.KaAnnotationValue
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.name.FqName

object KaAnnotations {
    val location = FqName(fqn(KslLocation::class))
    val array = FqName(fqn(KslArray::class))
    val shader = FqName(fqn(KslShader::class))
    val shaderInput = FqName(fqn(KslInput::class))
    val shaderOutput = FqName(fqn(KslOutput::class))
    val shaderStruct = FqName(fqn(KslStruct::class))
    val uniformBuffer = FqName(fqn(KslUniformBuffer::class))
    val storageBuffer = FqName(fqn(KslStorageBuffer::class))
}

@OptIn(UnsafeDuringIrConstructionAPI::class)
fun <T> KaAnnotated?.getAnnotationValue(
    annotationName: FqName,
    name: String,
    defaultValue: T
): T {
    val annotation = this?.annotations?.firstOrNull {
        it.classId?.asFqNameString() == annotationName.asString()
    }
    // unchecked cast is safe here, it will return null if it's not T type
    @Suppress("UNCHECKED_CAST")
    return (annotation?.arguments?.firstOrNull { it.name.asString() == name }
        ?.expression as? KaAnnotationValue.ConstantValue)?.value?.value as? T ?: defaultValue
}

context(session: KaSession)
fun KaAnnotated.isAnnotatedArray(): Boolean = hasAnnotation(KaAnnotations.array)

context(session: KaSession)
fun KaAnnotated.hasAnnotation(fqName: FqName): Boolean =
    annotations.any { it.classId?.asFqNameString() == fqName.asString() }
