package com.cws.ksl.core.types

import com.cws.ksl.core.KslLogger
import kotlin.reflect.KClass
import kotlin.reflect.KProperty1

fun fqn(clazz: KClass<*>): String = clazz.qualifiedName
    ?: KslLogger.f("Class ${clazz.simpleName} has no qualified name!")

fun fqn(clazz: KClass<*>, propertyName: String): String {
    return "${fqn(clazz)}.$propertyName"
}
