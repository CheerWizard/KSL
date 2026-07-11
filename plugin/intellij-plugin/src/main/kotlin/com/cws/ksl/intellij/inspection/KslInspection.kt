@file:OptIn(KaExperimentalApi::class)

package com.cws.ksl.intellij.inspection

import com.cws.ksl.KslShader
import com.cws.ksl.KslStorageBuffer
import com.cws.ksl.KslStruct
import com.cws.ksl.KslUniformBuffer
import com.cws.ksl.core.KslAnalyzer
import com.cws.ksl.core.KslException
import com.cws.ksl.core.KslLogger
import com.cws.ksl.core.types.FieldContext
import com.cws.ksl.core.types.KslType
import com.cws.ksl.intellij.type.KaTypeMapper
import com.cws.ksl.intellij.KslProjectService
import com.cws.ksl.intellij.type.isAnnotatedArray
import com.intellij.codeInspection.ProblemsHolder
import com.intellij.ui.ComponentUtil.getStrictParentOfType
import org.jetbrains.kotlin.analysis.api.KaExperimentalApi
import org.jetbrains.kotlin.analysis.api.analyze
import org.jetbrains.kotlin.analysis.api.symbols.KaPropertySymbol
import org.jetbrains.kotlin.analysis.api.types.KaClassType
import org.jetbrains.kotlin.analysis.api.types.KaType
import org.jetbrains.kotlin.idea.codeinsight.api.classic.inspections.AbstractKotlinInspection
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtFunction
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtVisitorVoid
import org.jetbrains.kotlin.psi.psiUtil.getStrictParentOfType

class KslInspection : AbstractKotlinInspection() {

    private val logWriter = KslInspectionLogWriter()

    init {
        KslLogger.logWriter = logWriter
    }

    @OptIn(ExperimentalUnsignedTypes::class)
    override fun buildVisitor(holder: ProblemsHolder, isOnTheFly: Boolean): KtVisitorVoid {
        logWriter.holder = holder
        val projectService = holder.project.getService(KslProjectService::class.java)
        val analyzer = KslAnalyzer(projectService.configs)
        val mapper = KaTypeMapper()

        return object : KtVisitorVoid() {

            override fun visitProperty(property: KtProperty) {
                super.visitProperty(property)

                // Only check properties inside @Shader classes
                val containingClass = property.getStrictParentOfType<KtClassOrObject>() ?: return
                if (!containingClass.isShaderClass()) return

                logWriter.currentPsiElement = property

                try {
                    analyze(property) {
                        // analyze name
                        val name = property.name ?: return
                        logWriter.currentPsiElement = property.nameIdentifier ?: property
                        analyzer.analyzeName(name)
                        // analyze type
                        logWriter.currentPsiElement = property.typeReference ?: property
                        val type = mapper.map(property.returnType, property.symbol as? KaPropertySymbol)
                        when (type) {
                            is KslType.ArraySized -> {
                                analyzer.analyzeArray(
                                    type = type,
                                    name = name,
                                    context = property.fieldContext(),
                                    size = type.size,
                                    annotatedArray = property.symbol.isAnnotatedArray(),
                                )
                            }
                            is KslType.ArrayUnsized -> {
                                analyzer.analyzeArray(
                                    type = type,
                                    name = name,
                                    context = property.fieldContext(),
                                    size = null,
                                    annotatedArray = property.symbol.isAnnotatedArray(),
                                )
                            }
                            else -> {
                                analyzer.analyzeField(
                                    type = type,
                                    name = name,
                                    context = property.fieldContext(),
                                    isLastField = true,
                                )
                            }
                        }
                    }
                } catch (e: KslException) {}
            }

            override fun visitClass(klass: KtClass) {
                super.visitClass(klass)

                // Only check @Shader classes
                if (!klass.isShaderClass()) return

                logWriter.currentPsiElement = klass

                try {
                    val companion = klass.companionObjects.firstOrNull()
                    logWriter.currentPsiElement = companion
                    analyzer.analyzeCompanionObjects(companion != null)
                } catch (e: KslException) {}
            }

            private fun KtClassOrObject.isShaderClass(): Boolean = annotationEntries.any {
                analyzer.isShader(it.shortName?.asString())
            }

            private fun KaType.isShader(): Boolean {
                if (this !is KaClassType) return false
                return symbol.annotations.any {
                    analyzer.isShader(it.classId?.shortClassName?.asString())
                }
            }

            private fun KaType.isShaderAnnotation(): Boolean {
                if (this !is KaClassType) return false
                return symbol.annotations.any {
                    analyzer.isShaderAnnotation(it.classId?.shortClassName?.asString())
                }
            }

            private fun KtProperty.fieldContext(): FieldContext {
                // Check if inside a function body
                if (getStrictParentOfType<KtFunction>() != null) {
                    return FieldContext.FunctionBody
                }

                // Otherwise check the containing class annotation
                val containingClass = getStrictParentOfType<KtClassOrObject>() ?: return FieldContext.ShaderField

                return containingClass.fieldContext()
            }

            private fun KtClassOrObject.fieldContext(): FieldContext {
                for (annotation in annotationEntries) {
                    return when (annotation.shortName?.asString()) {
                        KslStorageBuffer::class.simpleName -> FieldContext.StorageBuffer
                        KslUniformBuffer::class.simpleName -> FieldContext.UniformBuffer
                        KslStruct::class.simpleName        -> FieldContext.Struct
                        KslShader::class.simpleName        -> FieldContext.ShaderField
                        else -> continue
                    }
                }
                return FieldContext.ShaderField
            }
        }
    }
}
