package com.cws.ksl.core.reserved

// ── WGSL — from gpuweb spec + naga's wgsl keywords.rs ────────────────────
val WGSLReservedKeywords = setOf(
    // Type-defining keywords
    "array", "atomic", "bool", "f16", "f32", "i32", "i64", "u32",
    "mat2x2", "mat2x3", "mat2x4",
    "mat3x2", "mat3x3", "mat3x4",
    "mat4x2", "mat4x3", "mat4x4",
    "ptr", "struct",
    "sampler", "sampler_comparison",
    "texture_1d", "texture_2d", "texture_2d_array", "texture_3d",
    "texture_cube", "texture_cube_array", "texture_external",
    "texture_multisampled_2d", "texture_depth_multisampled_2d",
    "texture_storage_1d", "texture_storage_2d",
    "texture_storage_2d_array", "texture_storage_3d",
    "texture_depth_2d", "texture_depth_2d_array",
    "texture_depth_cube", "texture_depth_cube_array",
    "vec2", "vec3", "vec4",
    // Control flow
    "break", "case", "const", "continue", "continuing",
    "default", "discard", "else", "enable", "false", "fn",
    "for", "function", "if", "let", "loop", "override",
    "private", "return", "storage", "struct", "switch",
    "true", "type", "uniform", "var", "workgroup",
    // Builtin values (context-dependent but safer to avoid)
    "position", "vertex_index", "instance_index",
    "front_facing", "frag_depth",
    "local_invocation_id", "local_invocation_index",
    "global_invocation_id", "workgroup_id", "num_workgroups",
)