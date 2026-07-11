package com.cws.ksl.core.translation

import com.cws.ksl.core.reserved.GLSLReservedKeywords
import com.cws.ksl.core.reserved.MSLReservedKeywords
import com.cws.ksl.core.reserved.WGSLReservedKeywords

enum class ShaderLanguage(val config: String, val extension: String, val reservedKeywords: Set<String>) {
    GLSL("glsl", "glsl", GLSLReservedKeywords),
    WGSL("wgsl", "wgsl", WGSLReservedKeywords),
    MSL("msl", "metal", MSLReservedKeywords)
}
