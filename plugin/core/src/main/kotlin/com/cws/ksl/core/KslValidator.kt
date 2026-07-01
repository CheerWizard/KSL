package com.cws.ksl.core

import com.cws.ksl.core.scopes.FunctionScope
import com.cws.ksl.core.scopes.Scope
import com.cws.ksl.core.scopes.ShaderScope

class KslValidator {

    val scopeStack = ArrayDeque<Scope>()
    val currentScope get() = scopeStack.lastOrNull()
    val currentShader get() = scopeStack.filterIsInstance<ShaderScope>().lastOrNull()
    val currentFunction get() = scopeStack.filterIsInstance<FunctionScope>().lastOrNull()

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

}