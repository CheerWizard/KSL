package com.cws.ksl

import com.cws.std.math.vectors.Float4

abstract class FragmentShader<In, Out> {
    val fragCoord = Float4()
    val frontFacing = true

    abstract fun main(input: In): Out

    fun discard() = Unit // just a stub for translation
}

@KslOutput
data class FragmentOutput(
    @KslLocation(0) val color: Float4,
)