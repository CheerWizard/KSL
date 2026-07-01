package com.cws.ksl.sample

import com.cws.ksl.*
import com.cws.std.math.matrices.Mat4
import com.cws.std.math.vectors.Float2
import com.cws.std.math.vectors.Float4

@ShaderInput
data class VertexInput(
    @Location(0) val position: Float4,
    @Location(2) val uv: Float2,
)

@ShaderOutput
data class VertexOutput(
    @Location(0) val uv: Float2,
)

@UniformBuffer(group = 0)
data class CameraUniforms(
    val viewMatrix: Mat4,
    val projMatrix: Mat4,
)

@ShaderStruct
data class Light(
    val position: Float4,
    val color: Float4,
)

@StorageBuffer(group = 0)
data class LightBuffer(
    val lights: List<Light>,
)

@Shader
class SimpleVertexShader : VertexShader<VertexInput, VertexOutput>() {

    val camera = CameraUniforms(Mat4(), Mat4())

    override fun main(input: VertexInput): VertexOutput {
        val position = camera.projMatrix * camera.viewMatrix * input.position
        return VertexOutput(uv = input.uv)
    }
}

@Shader
class SimpleFragmentShader : FragmentShader<VertexOutput, FragmentOutput>() {

    val sampler = Sampler()
    val albedo  = Texture2D()

    override fun main(input: VertexOutput): FragmentOutput {
        val color = sampler.sample(albedo, input.uv)
        return FragmentOutput(color = color)
    }
}