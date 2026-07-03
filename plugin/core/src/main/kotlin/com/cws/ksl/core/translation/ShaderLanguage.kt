package com.cws.ksl.core.translation

import com.cws.ksl.core.reserved.GLSLReservedKeywords
import com.cws.ksl.core.reserved.MSLReservedKeywords
import com.cws.ksl.core.reserved.WGSLReservedKeywords

enum class ShaderLanguage(val output: String, val reservedKeywords: Set<String>) {
    GLSL("glsl", GLSLReservedKeywords),
    WGSL("wgsl", WGSLReservedKeywords),
    MSL("msl", MSLReservedKeywords)
}
