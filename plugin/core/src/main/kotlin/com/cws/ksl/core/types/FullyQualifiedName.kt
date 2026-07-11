package com.cws.ksl.core.types

import com.cws.ksl.core.KslLogger
import kotlin.reflect.KClass

fun fqn(clazz: KClass<*>): String {
    val fqn = clazz.qualifiedName
    if (fqn == null) {
        KslLogger.e("Class ${clazz.simpleName} has no qualified name!")
        return ""
    }
    return fqn
}

fun fqn(clazz: KClass<*>, propertyName: String): String {
    return "${fqn(clazz)}.$propertyName"
}
