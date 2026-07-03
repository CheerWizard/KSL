package com.cws.ksl.core

import com.cws.ksl.core.scopes.FunctionScope
import com.cws.ksl.core.scopes.Scope
import com.cws.ksl.core.scopes.ShaderScope
import com.cws.ksl.core.translation.ShaderLanguage

class KslValidator(configs: KslConfigs) {

    val scopeStack = ArrayDeque<Scope>()
    val currentScope get() = scopeStack.lastOrNull()
    val previousScope get() = scopeStack.getOrNull(scopeStack.lastIndex - 1)
    val currentShader get() = scopeStack.filterIsInstance<ShaderScope>().lastOrNull()
    val currentFunction get() = scopeStack.filterIsInstance<FunctionScope>().lastOrNull()

    private val reservedKeywords = configs.languages.associateWith { it.reservedKeywords }

    inline fun <T : Scope, R> withNewScope(scope: T, block: T.() -> R): R {
        scopeStack.addLast(scope)
        try { return scope.block() }
        finally { scopeStack.removeLast() }
    }

    inline fun <reified T : Scope> withScope(block: T.() -> String): String {
        val condition = currentScope is T
        if (!condition) {
            if (currentScope != null) {
                KslLogger.f("Operation only valid in ${T::class.simpleName}, " +
                        "current: ${currentScope?.let { it::class.simpleName } ?: "none"}")
            } else {
                KslLogger.f("Operation outside of any scope")
            }
        }
        return (currentScope as T).block()
    }

    // check current scope with required scope and operation which is only available to that scope
    inline fun <reified T : Scope> requireScope(op: String): Boolean {
        val condition = currentScope is T
        if (!condition) {
            if (currentScope != null) {
                KslLogger.f("'$op' only valid in ${T::class.simpleName}, " +
                        "current: ${currentScope?.let { it::class.simpleName } ?: "none"}")
            } else {
                KslLogger.f("'$op' outside of any scope")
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
                KslLogger.f("'$op' only valid in scopes (${T1::class.simpleName}, ${T2::class.simpleName}) " +
                        "current: ${currentScope?.let { it::class.simpleName } ?: "none"} " +
                        "previous: ${previousScope?.let { it::class.simpleName } ?: "none"} ")
            } else {
                KslLogger.f("'$op' outside of any scope")
            }
        }
        return true
    }

    // check current scope is not null for current operation
    fun requireNonNullScope(op: String): Boolean {
        val condition = currentScope != null
        if (!condition) {
            KslLogger.f("'$op' outside of any scope")
        }
        return true
    }

    // check current shader is not null for current operation
    fun requireNonNullShader(op: String): Boolean {
        val condition = currentShader != null
        if (!condition) {
            if (currentScope != null) {
                KslLogger.f("'$op' only valid in ${ShaderScope::class.simpleName}, " +
                        "current: ${currentScope?.let { it::class.simpleName } ?: "none"}")
            } else {
                KslLogger.f("'$op' outside of shader scope")
            }
        }
        return true
    }

    // check if current operation and current scope are valid and inside of function scope
    fun requireInFunction(op: String): Boolean {
        val condition = currentFunction != null
        if (!condition) {
            if (currentScope != null) {
                KslLogger.f("'$op' must be inside a function body")
            } else {
                KslLogger.f("'$op' outside of any function")
            }
        }
        return condition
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
        return expr
    }

    fun printUnsupportedStatement(statement: String?): String? {
        KslLogger.e("Unsupported statement: $statement")
        return statement
    }

    fun printSwitchWithoutSubject(): String {
        KslLogger.e("when operator without subject")
        return ""
    }

    fun reservedInLanguage(keyword: String): ShaderLanguage? {
        reservedKeywords.forEach { (language, keywords) ->
            if (keywords.contains(keyword)) return language
        }
        return null
    }

}