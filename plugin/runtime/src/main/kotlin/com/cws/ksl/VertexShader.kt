package com.cws.ksl

import com.cws.std.math.vectors.Float2
import com.cws.std.math.vectors.Float3
import com.cws.std.math.vectors.Float4

abstract class VertexShader<In, Out> {
    var position = Float4()
    val vertexIndex = 0
    val instanceIndex = 0

    abstract fun main(input: In): Out
}

@KslInput
data class VertexInput(
    @KslLocation(0) val position: Float4,
    @KslLocation(1) val uv: Float2,
)

@KslOutput
@KslInput
data class VertexOutput(
    @KslLocation(0) val uv:          Float2,
    @KslLocation(1) val worldNormal: Float3,
    @KslLocation(2) val worldPos:    Float3,
)