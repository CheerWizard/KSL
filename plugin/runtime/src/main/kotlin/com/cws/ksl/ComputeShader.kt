package com.cws.ksl

import com.cws.std.math.vectors.UInt3

abstract class ComputeShader(val workgroupSize: Int = DEFAULT_WORKGROUP_SIZE) {

    companion object {
        const val DEFAULT_WORKGROUP_SIZE = 64
    }

    val globalInvocationId = UInt3()
    val localInvocationId = UInt3()
    val workgroupId = UInt3()
    val localInvocationIndex = 0u

    abstract fun main()

    // Barriers
    fun barrier()            {}
    fun memoryBarrier()      {}
    fun groupMemoryBarrier() {}

    // Atomics - operate on storage buffer fields
    fun atomicAdd(ref: Int,  value: Int):  Int  = 0
    fun atomicAdd(ref: UInt, value: UInt): UInt = 0u
    fun atomicSub(ref: Int,  value: Int):  Int  = 0
    fun atomicMin(ref: Int,  value: Int):  Int  = 0
    fun atomicMin(ref: UInt, value: UInt): UInt = 0u
    fun atomicMax(ref: Int,  value: Int):  Int  = 0
    fun atomicMax(ref: UInt, value: UInt): UInt = 0u
    fun atomicAnd(ref: Int,  value: Int):  Int  = 0
    fun atomicOr(ref: Int,   value: Int):  Int  = 0
    fun atomicXor(ref: Int,  value: Int):  Int  = 0
    fun atomicExchange(ref: Int,  value: Int):  Int  = 0
    fun atomicExchange(ref: UInt, value: UInt): UInt = 0u
    fun atomicLoad(ref: Int):  Int  = 0
    fun atomicLoad(ref: UInt): UInt = 0u
    fun atomicStore(ref: Int,  value: Int)  {}
    fun atomicStore(ref: UInt, value: UInt) {}
}