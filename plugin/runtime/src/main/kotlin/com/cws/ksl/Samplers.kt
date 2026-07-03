package com.cws.ksl

import com.cws.std.math.vectors.Float2
import com.cws.std.math.vectors.Float3
import com.cws.std.math.vectors.Float4

class Sampler(val group: Int = 0, val binding: Int = 0) {
    // Regular sampling
    fun sample(texture: Texture2D, uv: Float2): Float4 = Float4()
    fun sample(texture: Texture3D, uv: Float3): Float4 = Float4()
    fun sample(texture: TextureCube, uv: Float3): Float4 = Float4()
    fun sample(texture: Texture2DArray, uv: Float2, arrayIndex: Int): Float4 = Float4()
    fun sample(texture: TextureCubeArray, uv: Float3, arrayIndex: Int): Float4 = Float4()

    // With explicit LOD
    fun sampleLod(texture: Texture2D, uv: Float2, lod: Float): Float4 = Float4()
    fun sampleLod(texture: Texture3D, uv: Float3, lod: Float): Float4 = Float4()
    fun sampleLod(texture: TextureCube, uv: Float3, lod: Float): Float4 = Float4()

    // With bias
    fun sampleBias(texture: Texture2D, uv: Float2, bias: Float): Float4 = Float4()

    // With explicit gradients
    fun sampleGrad(texture: Texture2D, uv: Float2, dx: Float2, dy: Float2): Float4 = Float4()
}

class SamplerShadow(val group: Int = 0, val binding: Int = 0) {
    // Depth comparison sampling - refZ is the reference depth value
    fun sample(texture: Texture2D, uv: Float2, refZ: Float): Float = 0f
    fun sample(texture: TextureCube, uv: Float3, refZ: Float): Float = 0f
    fun sample(texture: Texture2DArray, uv: Float2, arrayIndex: Int, refZ: Float): Float = 0f
}