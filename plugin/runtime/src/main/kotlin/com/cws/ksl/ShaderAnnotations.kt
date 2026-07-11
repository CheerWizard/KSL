package com.cws.ksl

// Marks a class as a shader (entry point or utility)
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class KslShader

// Marks a data class as a uniform buffer - binding slots auto-assigned by field order
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class KslUniformBuffer(val group: Int = 0, val binding: Int = 0)

// Marks a data class as a storage buffer - binding slots auto-assigned by field order
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class KslStorageBuffer(val group: Int = 0, val binding: Int = 0, val readOnly: Boolean = false)

// Marks a data class as vertex/fragment I/O struct
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class KslInput

@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class KslOutput

// Marks a data class as a shader struct, which can be defined by user
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class KslStruct

// Field-level location for I/O structs
@Target(AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.BINARY)
annotation class KslLocation(val index: Int)

// Field-level array size for arrays
@Target(AnnotationTarget.PROPERTY, AnnotationTarget.FIELD)
@Retention(AnnotationRetention.BINARY)
annotation class KslArray(val size: Int = UNSIZED) {
    companion object {
        const val UNSIZED = -1
    }
}
