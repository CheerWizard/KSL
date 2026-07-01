package com.cws.ksl.core.scopes

@ScopeDsl
open class Scope

@ScopeDsl
open class FunctionScope : Scope()

@ScopeDsl
open class LoopScope : FunctionScope()

@ScopeDsl
open class StatementScope : FunctionScope()

@ScopeDsl
open class SwitchScope : FunctionScope()

@ScopeDsl
open class ShaderScope : Scope()

@ScopeDsl
class VertexScope : ShaderScope()

@ScopeDsl
class VertexMainScope : FunctionScope()

@ScopeDsl
class FragmentScope : ShaderScope()

@ScopeDsl
class FragmentMainScope : FunctionScope()

@ScopeDsl
class ComputeScope : ShaderScope()

@ScopeDsl
class ComputeMainScope : ShaderScope()