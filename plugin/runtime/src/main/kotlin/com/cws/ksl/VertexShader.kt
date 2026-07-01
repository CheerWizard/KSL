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

@ShaderInput
data class VertexInput(
    @Location(0) val position: Float4,
    @Location(1) val uv: Float2,
)

@ShaderOutput
@ShaderInput
data class VertexOutput(
    @Location(0) val uv:          Float2,
    @Location(1) val worldNormal: Float3,
    @Location(2) val worldPos:    Float3,
)