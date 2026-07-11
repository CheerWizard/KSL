package com.cws.ksl.sample

import com.cws.ksl.*
import com.cws.std.math.matrices.*
import com.cws.std.math.operators.*
import com.cws.std.math.vectors.*

@KslInput
data class CubeVertexInput(
    @KslLocation(0) val position: Float3,
)

@KslOutput
data class CubeVertexOutput(
    @KslLocation(0) val position: Float4,
)

@KslShader
class Cube : VertexShader<CubeVertexInput, CubeVertexOutput>() {

    override fun main(input: CubeVertexInput): CubeVertexOutput {
        position = Float4(input.position, 1.0f)
        return CubeVertexOutput(position = Float4(input.position, 1.0f))
    }

}
