package com.cws.ksl.core.reserved

// ── GLSL 4.6 — from GLSL spec + naga's keywords.rs ───────────────────────
val GLSLReservedKeywords = setOf(
    // Control flow
    "if", "else", "for", "while", "do", "switch", "case", "default",
    "break", "continue", "return", "discard",
    // Storage qualifiers
    "const", "in", "out", "inout", "uniform", "buffer", "shared",
    "attribute", "varying", "centroid", "patch", "sample", "flat",
    "smooth", "noperspective", "coherent", "volatile", "restrict",
    "readonly", "writeonly", "layout", "location", "precision",
    "highp", "mediump", "lowp", "invariant", "precise",
    // Types — scalars
    "void", "bool", "int", "uint", "float", "double",
    // Types — vectors
    "bvec2", "bvec3", "bvec4",
    "ivec2", "ivec3", "ivec4",
    "uvec2", "uvec3", "uvec4",
    "vec2",  "vec3",  "vec4",
    "dvec2", "dvec3", "dvec4",
    // Types — matrices
    "mat2", "mat3", "mat4",
    "mat2x2", "mat2x3", "mat2x4",
    "mat3x2", "mat3x3", "mat3x4",
    "mat4x2", "mat4x3", "mat4x4",
    "dmat2", "dmat3", "dmat4",
    "dmat2x2", "dmat2x3", "dmat2x4",
    "dmat3x2", "dmat3x3", "dmat3x4",
    "dmat4x2", "dmat4x3", "dmat4x4",
    // Types — samplers (combined)
    "sampler", "samplerShadow",
    "sampler1D", "sampler1DArray", "sampler1DShadow", "sampler1DArrayShadow",
    "sampler2D", "sampler2DArray", "sampler2DShadow", "sampler2DArrayShadow",
    "sampler2DRect", "sampler2DRectShadow",
    "sampler2DMS", "sampler2DMSArray",
    "sampler3D", "samplerCube", "samplerCubeShadow", "samplerCubeArray", "samplerCubeArrayShadow",
    "samplerBuffer",
    "isampler1D", "isampler1DArray", "isampler2D", "isampler2DArray",
    "isampler2DRect", "isampler2DMS", "isampler2DMSArray",
    "isampler3D", "isamplerCube", "isamplerCubeArray", "isamplerBuffer",
    "usampler1D", "usampler1DArray", "usampler2D", "usampler2DArray",
    "usampler2DRect", "usampler2DMS", "usampler2DMSArray",
    "usampler3D", "usamplerCube", "usamplerCubeArray", "usamplerBuffer",
    // Types — textures (separate, Vulkan GLSL)
    "texture1D", "texture1DArray",
    "texture2D", "texture2DArray", "texture2DRect", "texture2DMS", "texture2DMSArray",
    "texture3D", "textureCube", "textureCubeArray", "textureBuffer",
    "itexture1D", "itexture1DArray", "itexture2D", "itexture2DArray",
    "itexture2DRect", "itexture2DMS", "itexture2DMSArray",
    "itexture3D", "itextureCube", "itextureCubeArray", "itextureBuffer",
    "utexture1D", "utexture1DArray", "utexture2D", "utexture2DArray",
    "utexture2DRect", "utexture2DMS", "utexture2DMSArray",
    "utexture3D", "utextureCube", "utextureCubeArray", "utextureBuffer",
    // Types — images
    "image1D", "image1DArray", "image2D", "image2DArray", "image2DRect",
    "image2DMS", "image2DMSArray", "image3D", "imageCube", "imageCubeArray", "imageBuffer",
    "iimage1D", "iimage1DArray", "iimage2D", "iimage2DArray", "iimage2DRect",
    "iimage2DMS", "iimage2DMSArray", "iimage3D", "iimageCube", "iimageCubeArray", "iimageBuffer",
    "uimage1D", "uimage1DArray", "uimage2D", "uimage2DArray", "uimage2DRect",
    "uimage2DMS", "uimage2DMSArray", "uimage3D", "uimageCube", "uimageCubeArray", "uimageBuffer",
    // Types — subpass
    "subpassInput", "isubpassInput", "usubpassInput",
    "subpassInputMS", "isubpassInputMS", "usubpassInputMS",
    // Other
    "struct", "true", "false", "main",
    // Reserved for future use
    "common", "partition", "active", "asm", "class", "union", "enum",
    "typedef", "template", "this", "resource", "goto", "inline", "noinline",
    "public", "static", "extern", "external", "interface",
    "long", "short", "half", "fixed", "unsigned", "superp",
    "input", "output",
    "hvec2", "hvec3", "hvec4", "fvec2", "fvec3", "fvec4",
    "filter", "sizeof", "cast", "namespace", "using",
)