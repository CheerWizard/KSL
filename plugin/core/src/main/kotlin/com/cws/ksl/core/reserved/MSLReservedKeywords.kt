package com.cws.ksl.core.reserved

// ── MSL — C++14 keywords + Metal-specific ─────────────────────────────────
// MSL is C++14 based so all C++ keywords are reserved
val MSLReservedKeywords = setOf(
    // C++ keywords
    "alignas", "alignof", "and", "and_eq", "asm", "auto",
    "bitand", "bitor", "bool", "break", "case", "catch",
    "char", "char16_t", "char32_t", "class", "compl",
    "const", "constexpr", "const_cast", "continue",
    "decltype", "default", "delete", "do", "double",
    "dynamic_cast", "else", "enum", "explicit", "export",
    "extern", "false", "float", "for", "friend",
    "goto", "if", "inline", "int", "long",
    "mutable", "namespace", "new", "noexcept", "not", "not_eq",
    "nullptr", "operator", "or", "or_eq",
    "private", "protected", "public",
    "register", "reinterpret_cast", "return",
    "short", "signed", "sizeof", "static", "static_assert",
    "static_cast", "struct", "switch", "template",
    "this", "thread_local", "throw", "true", "try",
    "typedef", "typeid", "typename", "union", "unsigned",
    "using", "virtual", "void", "volatile",
    "wchar_t", "while", "xor", "xor_eq",
    // MSL scalar types
    "half", "uchar", "ushort", "uint", "ulong",
    "char2", "char3", "char4",
    "uchar2", "uchar3", "uchar4",
    "short2", "short3", "short4",
    "ushort2", "ushort3", "ushort4",
    "int2", "int3", "int4",
    "uint2", "uint3", "uint4",
    "long2", "long3", "long4",
    "ulong2", "ulong3", "ulong4",
    "half2", "half3", "half4",
    "float2", "float3", "float4",
    "bool2", "bool3", "bool4",
    // MSL matrix types
    "half2x2", "half2x3", "half2x4",
    "half3x2", "half3x3", "half3x4",
    "half4x2", "half4x3", "half4x4",
    "float2x2", "float2x3", "float2x4",
    "float3x2", "float3x3", "float3x4",
    "float4x2", "float4x3", "float4x4",
    // MSL texture types
    "texture1d", "texture1d_array",
    "texture2d", "texture2d_array", "texture2d_ms", "texture2d_ms_array",
    "texture3d", "texturecube", "texturecube_array",
    "depth2d", "depth2d_array", "depth2d_ms", "depth2d_ms_array",
    "depthcube", "depthcube_array",
    "texture_buffer",
    // MSL address spaces
    "device", "constant", "threadgroup", "threadgroup_imageblock",
    "thread", "ray_data", "object_data",
    // MSL function qualifiers
    "kernel", "vertex", "fragment", "tile",
    // MSL attributes (common ones)
    "sampler",
    // Metal stdlib names to avoid
    "metal", "main",
)