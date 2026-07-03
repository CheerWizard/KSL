package com.cws.ksl.sample

import com.cws.ksl.FragmentShader
import com.cws.ksl.Location
import com.cws.ksl.Shader
import com.cws.ksl.ShaderInput
import com.cws.ksl.ShaderOutput
import com.cws.ksl.UniformBuffer
import com.cws.ksl.VertexShader
import com.cws.std.math.vectors.Float2
import com.cws.std.math.vectors.Float4
import kotlin.math.cos
import kotlin.math.sin

@ShaderInput
data class TestInput(
    @Location(0) val position: Float4,
    @Location(1) val uv: Float2,
)

@ShaderOutput
data class TestOutput(
    @Location(0) val color: Float4,
)

@UniformBuffer(group = 0)
data class TestUniforms(
    val time:  Float  = 0f,
    val color: Float4 = Float4(),
)

@Shader
class TestVertexShader : VertexShader<TestInput, TestOutput>() {

    val uniforms = TestUniforms()

    override fun main(input: TestInput): TestOutput {
        position = input.position

        return TestOutput(color = uniforms.color)
    }

}

@Shader
class TestFragmentShader : FragmentShader<TestOutput, TestOutput>() {

    val uniforms = TestUniforms()

    override fun main(input: TestOutput): TestOutput {
        val r = sin(uniforms.time)
        val g = cos(uniforms.time * 0.5f)
        val b = sin(uniforms.time * 0.25f + 1f)
        return TestOutput(color = Float4(r, g, b, 1f))
    }

}