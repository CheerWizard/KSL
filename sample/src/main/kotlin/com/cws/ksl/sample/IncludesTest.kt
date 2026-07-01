package com.cws.ksl.sample

import com.cws.ksl.*
import com.cws.std.math.matrices.Mat3
import com.cws.std.math.matrices.Mat4
import com.cws.std.math.operators.*
import com.cws.std.math.vectors.*
import kotlin.math.max

@Shader
class MathUtils {

    fun saturate(value: Float): Float = clamp(0f, 1f, value)

    fun luminance(color: Float3): Float =
        dot(color, Float3(0.2126f, 0.7152f, 0.0722f))

    fun toLinear(color: Float3): Float3 = pow(color, 2.2f)

    fun toGamma(color: Float3): Float3  = pow(color, 1f / 2.2f)
}

@Shader
class LightingUtils {

    fun diffuse(normal: Float3, lightDir: Float3): Float =
        max(0f, dot(normalize(normal), normalize(-lightDir)))

    fun specular(normal: Float3, lightDir: Float3, viewDir: Float3, shininess: Float): Float {
        val halfVec = normalize(-lightDir + viewDir)
        val spec    = max(0f, dot(normalize(normal), halfVec))
        return pow(spec, shininess)
    }
}

@ShaderInput
data class IncludeTestVertexInput(
    @Location(0) val position: Float4,
    @Location(1) val normal:   Float3,
    @Location(2) val uv:       Float2,
)

@ShaderOutput
data class IncludeTestVertexOutput(
    @Location(0) val uv:          Float2,
    @Location(1) val worldNormal: Float3,
    @Location(2) val worldPos:    Float3,
)

@ShaderOutput
data class IncludeTestFragmentOutput(
    @Location(0) val color: Float4,
)

@UniformBuffer(group = 0)
data class IncludeTestCameraUniforms(
    val position:   Float3 = Float3(),
    val viewMatrix: Mat4   = Mat4(),
    val projMatrix: Mat4   = Mat4(),
)

@UniformBuffer(group = 1)
data class IncludeTestObjectUniforms(
    val modelMatrix:  Mat4 = Mat4(),
    val normalMatrix: Mat3 = Mat3(),
)

@UniformBuffer(group = 2)
data class IncludeTestLightUniforms(
    val direction: Float3 = Float3(),
    val color:     Float3 = Float3(),
    val intensity: Float  = 0f,
)

@Shader
class IncludeTestVertexShader : VertexShader<IncludeTestVertexInput, IncludeTestVertexOutput>() {

    val camera  = IncludeTestCameraUniforms()
    val object_ = IncludeTestObjectUniforms()
    val math    = MathUtils()

    override fun main(input: IncludeTestVertexInput): IncludeTestVertexOutput {
        val worldPos    = object_.modelMatrix * input.position
        val worldNormal = object_.normalMatrix * input.normal.xyz
        position        = camera.projMatrix * camera.viewMatrix * worldPos

        val safeNormal = Float3(
            math.saturate(worldNormal.x),
            math.saturate(worldNormal.y),
            math.saturate(worldNormal.z)
        )

        return IncludeTestVertexOutput(
            uv          = input.uv,
            worldNormal = safeNormal,
            worldPos    = worldPos.xyz,
        )
    }
}

@Shader
class IncludeTestFragmentShader : FragmentShader<IncludeTestVertexOutput, IncludeTestFragmentOutput>() {

    val camera   = IncludeTestCameraUniforms()
    val light    = IncludeTestLightUniforms()
    val math     = MathUtils()
    val lighting = LightingUtils()

    val albedoSampler = Sampler()
    val albedoTex     = Texture2D()

    override fun main(input: IncludeTestVertexOutput): IncludeTestFragmentOutput {
        val albedo  = albedoSampler.sample(albedoTex, input.uv).xyz
        val linear  = math.toLinear(albedo)
        val diff    = lighting.diffuse(input.worldNormal, light.direction)
        val viewDir = normalize(camera.position - input.worldPos)
        val spec    = lighting.specular(input.worldNormal, light.direction, viewDir, 32f)
        val lit     = linear * light.color * light.intensity * (diff + spec)
        val gamma   = math.toGamma(lit)

        return IncludeTestFragmentOutput(color = Float4(gamma, 1f))
    }
}

@StorageBuffer(group = 3, access = StorageBuffer.Access.ReadWrite)
data class ParticleBuffer(
    var position: Float4 = Float4(),
    var velocity: Float4 = Float4(),
    var color:    Float4 = Float4(),
)

@StorageBuffer(group = 4, access = StorageBuffer.Access.Read)
data class MeshBuffer(
    val vertex: Float4 = Float4(),
    val normal: Float3 = Float3(),
    val uv:     Float2 = Float2(),
)

@Shader
class IncludeTestComputeShader : ComputeShader() {

    val camera   = IncludeTestCameraUniforms()
    val light    = IncludeTestLightUniforms()
    val math     = MathUtils()
    val lighting = LightingUtils()

    val particles = ParticleBuffer()
    val meshes    = MeshBuffer()

    override fun main() {
        val id = globalInvocationId.x

        // Read mesh data from read-only storage buffer
        val vertex  = meshes.vertex
        val normal  = meshes.normal
        val uv      = meshes.uv

        // Transform vertex position using camera uniforms
        val worldPos    = camera.viewMatrix * vertex
        val worldNormal = normalize(Float3(worldPos.x, worldPos.y, worldPos.z))

        // Compute lighting using utility shaders
        val diff = lighting.diffuse(worldNormal, light.direction)
        val viewDir = normalize(camera.position - worldPos.xyz)
        val spec = lighting.specular(worldNormal, light.direction, viewDir, 32f)

        // Compute lit color
        val litColor = light.color * light.intensity * (diff + spec)
        val gamma    = math.toGamma(litColor)

        // Write results to read-write storage buffer
        particles.position = worldPos
        particles.velocity = Float4(worldNormal, 0f)
        particles.color    = Float4(gamma, 1f)
    }
}

@Shader
class IncludeTestExtFragmentShader : FragmentShader<IncludeTestVertexOutput, IncludeTestFragmentOutput>() {

    val camera    = IncludeTestCameraUniforms()
    val light     = IncludeTestLightUniforms()
    val math      = MathUtils()
    val lighting  = LightingUtils()

    val albedoSampler = Sampler()
    val albedoTex     = Texture2D()
    val particles     = ParticleBuffer()

    override fun main(input: IncludeTestVertexOutput): IncludeTestFragmentOutput {
        // Sample albedo texture
        val albedo  = albedoSampler.sample(albedoTex, input.uv).xyz
        val linear  = math.toLinear(albedo)

        // Lighting
        val diff    = lighting.diffuse(input.worldNormal, light.direction)
        val viewDir = normalize(camera.position - input.worldPos)
        val spec    = lighting.specular(input.worldNormal, light.direction, viewDir, 32f)
        val lit     = linear * light.color * light.intensity * (diff + spec)

        // Blend with particle color from storage buffer
        val particleColor = particles.color.xyz
        val blended = mix(lit, particleColor, 0.25f)
        val gamma   = math.toGamma(blended)

        return IncludeTestFragmentOutput(color = Float4(gamma, 1f))
    }
}