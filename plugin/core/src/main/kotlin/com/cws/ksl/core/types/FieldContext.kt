package com.cws.ksl.core.types

enum class FieldContext {
    ShaderField,         // top-level field in @Shader class
    UniformBuffer,       // field inside @UniformBuffer
    StorageBuffer,       // field inside @StorageBuffer
    Struct,              // field inside @ShaderStruct
    FunctionBody,        // local variable in shader function
}
