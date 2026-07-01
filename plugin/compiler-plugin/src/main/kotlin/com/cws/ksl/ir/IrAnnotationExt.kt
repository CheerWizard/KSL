package com.cws.ksl.ir

import org.jetbrains.kotlin.DeprecatedForRemovalCompilerApi
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrDeclarationBase
import org.jetbrains.kotlin.ir.declarations.IrField
import org.jetbrains.kotlin.ir.expressions.IrConst
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.util.isAnnotation
import org.jetbrains.kotlin.name.FqName

@OptIn(DeprecatedForRemovalCompilerApi::class, UnsafeDuringIrConstructionAPI::class)
fun <T> IrDeclarationBase?.getAnnotationValue(
    annotationName: FqName,
    name: String,
    defaultValue: T
): T {
    val annotation = this?.annotations?.firstOrNull { it.isAnnotation(annotationName) }
    val arg = annotation?.getValueArgument(
        annotation.symbol.owner.valueParameters.indexOfFirst { it.name.asString() == name }
    )
    @Suppress("UNCHECKED_CAST")
    // unchecked cast is safe here, it will return null if it's not T type
    return (arg as? IrConst)?.value as? T ?: defaultValue
}