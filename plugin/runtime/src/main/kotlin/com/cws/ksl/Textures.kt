package com.cws.ksl

// 2D textures
class Texture2D(val group: Int = 0, val binding: Int = 0)
class Texture2DInt(val group: Int = 0, val binding: Int = 0)
class Texture2DUInt(val group: Int = 0, val binding: Int = 0)

// 3D texture
class Texture3D(val group: Int = 0, val binding: Int = 0)

// Array textures
class Texture2DArray(val group: Int = 0, val binding: Int = 0)

// Cube textures
class TextureCube(val group: Int = 0, val binding: Int = 0)
class TextureCubeArray(val group: Int = 0, val binding: Int = 0)

// Multisampled
class Texture2DMultisample(val group: Int = 0, val binding: Int = 0)

// Depth textures - used with SamplerShadow
class TextureDepth2D(val group: Int = 0, val binding: Int = 0)         // texture_depth_2d     / depth2d<float>
class TextureDepthCube(val group: Int = 0, val binding: Int = 0)       // texture_depth_cube   / depthcube<float>
class TextureDepth2DArray(val group: Int = 0, val binding: Int = 0)    // texture_depth_2d_array