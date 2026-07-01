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

    fun barrier() = Unit // just a stub for translation
}