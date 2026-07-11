package com.cws.ksl.core

import com.cws.ksl.KslArray
import com.cws.ksl.KslShader
import com.cws.ksl.KslInput
import com.cws.ksl.KslOutput
import com.cws.ksl.KslStruct
import com.cws.ksl.KslStorageBuffer
import com.cws.ksl.KslUniformBuffer
import com.cws.ksl.core.quickfix.KslQuickFixes
import com.cws.ksl.core.scopes.FunctionScope
import com.cws.ksl.core.scopes.Scope
import com.cws.ksl.core.scopes.ShaderScope
import com.cws.ksl.core.types.FieldContext
import com.cws.ksl.core.types.KslType
import com.cws.ksl.core.types.KslTypes
import com.cws.ksl.core.types.fqn

class KslAnalyzer(configs: KslConfigs) {

    val scopeStack = ArrayDeque<Scope>()
    val currentScope get() = scopeStack.lastOrNull()
    val previousScope get() = scopeStack.getOrNull(scopeStack.lastIndex - 1)
    val currentShader get() = scopeStack.filterIsInstance<ShaderScope>().lastOrNull()
    val currentFunction get() = scopeStack.filterIsInstance<FunctionScope>().lastOrNull()

    private val reservedKeywords = configs.languages.associateWith { it.reservedKeywords }

    private val shaderAnnotations = setOf(
        KslStruct::class.simpleName,
        KslInput::class.simpleName,
        KslOutput::class.simpleName,
        KslUniformBuffer::class.simpleName,
        KslStorageBuffer::class.simpleName,
    )

    fun analyzeField(
        type: KslType,
        name: String,
        context: FieldContext,
        isLastField: Boolean,
    ) {
        when (context) {
            FieldContext.ShaderField -> when (type) {
                !is KslType.AllowedInShaderField -> {
                    KslLogger.e(
                        "'$name' uses type which cannot be declared " +
                                "as a direct shader field. Wrap it in @UniformBuffer or @StorageBuffer."
                    )
                }
                else -> {
                    // other allowed
                }
            }
            FieldContext.UniformBuffer -> when (type) {
                is KslType.ArrayUnsized -> {
                    KslLogger.e("Unsized arrays are not allowed in @UniformBuffer. Use @KslArray(N) for a fixed size.")
                }
                is KslType.ArraySized -> analyzeArrayElement(type.element, name, context)
                else -> {
                    // other allowed
                }
            }
            FieldContext.StorageBuffer -> when (type) {
                is KslType.ArrayUnsized -> {
                    if (!isLastField) {
                        KslLogger.e("Unsized array '$name' must be the last field in @StorageBuffer.")
                    } else {
                        analyzeArrayElement(type.element, name, context)
                    }
                }
                is KslType.ArraySized -> analyzeArrayElement(type.element, name, context)
                else -> {
                    // other allowed
                }
            }
            else -> {
                // other allowed
            }
        }
    }

    private fun analyzeArrayElement(
        element:  KslType,
        name:     String,
        context:  FieldContext,
    ) {
        when (element) {
            is KslType.Struct if context == FieldContext.ShaderField -> KslLogger.e("Array of @ShaderStruct '${element.name}' in '$name' must be inside @UniformBuffer or @StorageBuffer.")
            is KslType.ArraySized, is KslType.ArrayUnsized -> KslLogger.e("Arrays of arrays are not supported in shader code.")
            is KslType.Boolean -> KslLogger.e("Boolean arrays are not supported. Use IntArray or UIntArray instead.")
            else -> {
                // other allowed
            }
        }
    }

    fun analyzeArray(
        type: KslType,
        name: String,
        annotatedArray: Boolean,
        size: Int?,
        context: FieldContext,
    ) {
        val isArray = type is KslType.ArraySized || type is KslType.ArrayUnsized
        if (!isArray) return

        if (context == FieldContext.ShaderField) {
            KslLogger.e(
                "Array type can't be declared as global field of shader. " +
                        "Array must be a field of KslStruct, KslUniformBuffer, KslStorageBuffer or declared in function body as local variable."
            )
        }

        if (!annotatedArray) {
            KslLogger.e(
                "Array field '$name' requires @KslArray annotation. " +
                        "Use @KslArray(N) for fixed size or @KslArray for unsized (SSBO last field only).",
                quickFixes = KslQuickFixes.addKslArrayAnnotation,
            )
        }

        if (size != null && size <= 0) {
            KslLogger.e("@KslArray size must be greater than 0.")
        }
    }

    inline fun <T : Scope, R> withNewScope(scope: T, block: T.() -> R): R {
        scopeStack.addLast(scope)
        try { return scope.block() }
        finally { scopeStack.removeLast() }
    }

    inline fun <reified T : Scope> withScope(block: T.() -> String): String {
        val condition = currentScope is T
        if (!condition) {
            if (currentScope != null) {
                KslLogger.e("Operation only valid in ${T::class.simpleName}, " +
                        "current: ${currentScope?.let { it::class.simpleName } ?: "none"}")
            } else {
                KslLogger.e("Operation outside of any scope")
            }
        }
        return (currentScope as T).block()
    }

    // check current scope with required scope and operation which is only available to that scope
    inline fun <reified T : Scope> requireScope(op: String): Boolean {
        val condition = currentScope is T
        if (!condition) {
            if (currentScope != null) {
                KslLogger.e("'$op' only valid in ${T::class.simpleName}, " +
                        "current: ${currentScope?.let { it::class.simpleName } ?: "none"}")
            } else {
                KslLogger.e("'$op' outside of any scope")
            }
        }
        return true
    }

    // check current scopes with required scope and operation which is only available to that scope
    inline fun <reified T1 : Scope, reified T2 : Scope> requireScopes(op: String): Boolean {
        val condition1 = currentScope is T1
        val condition2 = previousScope is T2
        if (!condition1 || !condition2) {
            if (currentScope != null) {
                KslLogger.e("'$op' only valid in scopes (${T1::class.simpleName}, ${T2::class.simpleName}) " +
                        "current: ${currentScope?.let { it::class.simpleName } ?: "none"} " +
                        "previous: ${previousScope?.let { it::class.simpleName } ?: "none"} ")
            } else {
                KslLogger.e("'$op' outside of any scope")
            }
        }
        return true
    }

    // check current scope is not null for current operation
    fun requireNonNullScope(op: String): Boolean {
        val condition = currentScope != null
        if (!condition) {
            KslLogger.e("'$op' outside of any scope")
        }
        return true
    }

    // check current shader is not null for current operation
    fun requireNonNullShader(op: String): Boolean {
        val condition = currentShader != null
        if (!condition) {
            if (currentScope != null) {
                KslLogger.e("'$op' only valid in ${ShaderScope::class.simpleName}, " +
                        "current: ${currentScope?.let { it::class.simpleName } ?: "none"}")
            } else {
                KslLogger.e("'$op' outside of shader scope")
            }
        }
        return true
    }

    // check if current operation and current scope are valid and inside of function scope
    fun requireInFunction(op: String): Boolean {
        val condition = currentFunction != null
        if (!condition) {
            if (currentScope != null) {
                KslLogger.e("'$op' must be inside a function body")
            } else {
                KslLogger.e("'$op' outside of any function")
            }
        }
        return true
    }

    inline fun <R> withCurrentFunction(block: FunctionScope.() -> R): R {
        requireInFunction("internal")
        return currentFunction!!.block()
    }

    inline fun <R> withCurrentScope(block: Scope.() -> R): R {
        requireNonNullScope("internal")
        return currentScope!!.block()
    }

    inline fun <R> withCurrentShader(block: ShaderScope.() -> R): R {
        requireNonNullScope("internal")
        return currentShader!!.block()
    }

    fun printUnsupportedExpr(expr: String?): String? {
        KslLogger.e("Unsupported expression: $expr")
    }

    fun printUnsupportedStatement(statement: String?): String? {
        KslLogger.e("Unsupported statement: $statement")
    }

    fun printSwitchWithoutSubject(): String {
        KslLogger.e("when operator without subject")
    }

    fun analyzeCompanionObjects(hasCompanionObject: Boolean): Boolean {
        if (hasCompanionObject) {
            KslLogger.e(
                "Companion objects are not supported in shader code.",
                quickFixes = KslQuickFixes.removeCompanionObject,
            )
        }
        return false
    }

    fun analyzeName(name: String) {
        reservedKeywords.forEach { (language, keywords) ->
            if (keywords.contains(name)) {
                KslLogger.e(
                    "'$name' is a reserved keyword in $language and cannot be used as a shader field/variable name.",
                    quickFixes = KslQuickFixes.renameReservedKeyword(name, language)
                )
            }
        }
    }

    fun isVoid(fqn: String?) = fqn == fqn(Unit::class)

    fun isArray(annotation: String?) = annotation == KslArray::class.simpleName

    fun isPrimitiveArray(fqn: String?) = fqn in KslTypes.supportedPrimitiveArrays

    fun isShader(annotation: String?) = annotation == KslShader::class.simpleName

    fun isShaderAnnotation(annotation: String?) = annotation in shaderAnnotations

    fun isSupportedType(fqn: String?) = fqn in KslTypes.supportedTypes ||
            isPrimitiveArray(fqn) ||
            isVoid(fqn)

    // array of arrays not supported and Boolean not supported as array element type
    fun isSupportedElementType(fqn: String?): Boolean = fqn in KslTypes.supportedTypes && fqn != fqn(Boolean::class)

}