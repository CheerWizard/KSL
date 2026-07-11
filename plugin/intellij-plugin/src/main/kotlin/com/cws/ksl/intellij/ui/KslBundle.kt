package com.cws.ksl.intellij.ui

import com.intellij.AbstractBundle
import org.jetbrains.annotations.PropertyKey
import java.util.ResourceBundle

object KslBundle {

    private const val BUNDLE = "messages.KslBundle"
    private val resourceBundle = ResourceBundle.getBundle(BUNDLE)

    val NewKslDialogTitle: String get() = getMessage("ksl.dialog.newShader.title")

    val NewKslShaderTitle: String get() = getMessage("ksl.action.newShader.text")
    val NewKslShaderDescription: String get() = getMessage("ksl.action.newShader.description")

    val VertexShaderTitle: String get() = getMessage("ksl.action.vertex.text")
    val VertexShaderDescription: String get() = getMessage("ksl.action.vertex.description")

    val FragmentShaderTitle: String get() = getMessage("ksl.action.fragment.text")
    val FragmentShaderDescription: String get() = getMessage("ksl.action.fragment.description")

    val ComputeShaderTitle: String get() = getMessage("ksl.action.compute.text")
    val ComputeShaderDescription: String get() = getMessage("ksl.action.compute.description")

    @JvmStatic
    fun getMessage(
        @PropertyKey(resourceBundle = BUNDLE)
        key: String,
        vararg params: Any
    ) = AbstractBundle.message(resourceBundle, key, *params)

}