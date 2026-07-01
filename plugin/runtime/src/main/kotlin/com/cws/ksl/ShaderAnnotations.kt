package com.cws.ksl

// Marks a class as a shader (entry point or utility)
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class Shader

// Marks a data class as a uniform buffer - binding slots auto-assigned by field order
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class UniformBuffer(val group: Int = 0, val binding: Int = 0)

// Marks a data class as a storage buffer - binding slots auto-assigned by field order
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class StorageBuffer(val group: Int = 0, val binding: Int = 0, val access: Access = Access.ReadWrite) {
    enum class Access {
        ReadOnly, ReadWrite;
    }
}

// Marks a data class as vertex/fragment I/O struct
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class ShaderInput

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class ShaderOutput

// Marks a data class as a shader struct, which can be defined by user
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class ShaderStruct

// Field-level location for I/O structs
@Target(AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.BINARY)
annotation class Location(val index: Int)