@file:OptIn(KaExperimentalApi::class)

package com.cws.ksl.inspection

import com.cws.ksl.Shader
import com.cws.ksl.ShaderInput
import com.cws.ksl.ShaderOutput
import com.cws.ksl.StorageBuffer
import com.cws.ksl.UniformBuffer
import com.cws.ksl.core.types.fqn
import com.cws.ksl.core.types.supportedTypes
import com.intellij.codeInspection.ProblemHighlightType
import com.intellij.codeInspection.ProblemsHolder
import org.jetbrains.kotlin.analysis.api.KaExperimentalApi
import org.jetbrains.kotlin.analysis.api.analyze
import org.jetbrains.kotlin.analysis.api.types.KaClassType
import org.jetbrains.kotlin.analysis.api.types.KaType
import org.jetbrains.kotlin.analysis.api.types.symbol
import org.jetbrains.kotlin.idea.codeinsight.api.classic.inspections.AbstractKotlinInspection
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtClass
import org.jetbrains.kotlin.psi.KtClassOrObject
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtVisitorVoid
import org.jetbrains.kotlin.psi.psiUtil.getStrictParentOfType
import org.jetbrains.kotlin.types.Variance

class ShaderInspection : AbstractKotlinInspection() {

    override fun buildVisitor(holder: ProblemsHolder, isOnTheFly: Boolean): KtVisitorVoid {
        return object : KtVisitorVoid() {

            override fun visitProperty(property: KtProperty) {
                super.visitProperty(property)

                // Only check properties inside @Shader classes
                val containingClass = property.getStrictParentOfType<KtClassOrObject>() ?: return
                if (!containingClass.isShaderClass()) return

                analyze(property) {
                    val type = property.returnType

                    val valid = type.fqn() in supportedTypes
                            || type.isShader()
                            || type.isVoid()
                            || type.isCustomStruct()

                    if (!valid) {
                        holder.registerProblem(
                            property.typeReference ?: property,
                            "Type '${type.render(position = Variance.INVARIANT)}' is not supported in shader code.",
                            ProblemHighlightType.GENERIC_ERROR
                        )
                    }
                }
            }

            override fun visitCallExpression(expression: KtCallExpression) {
                super.visitCallExpression(expression)
                val callName = expression.calleeExpression?.text ?: return
            }

            override fun visitClass(klass: KtClass) {
                super.visitClass(klass)
                if (klass.isShaderClass()) {

                }
            }

            private fun KaType.fqn(): String? {
                if (this !is KaClassType) return null
                return this.classId.asFqNameString()
            }

            private fun KtClassOrObject.isShaderClass(): Boolean = annotationEntries.any {
                it.shortName?.asString() == Shader::class.simpleName
            }

            private fun KaType.isShader(): Boolean {
                if (this !is KaClassType) return false
                return symbol.annotations.any {
                    it.classId?.shortClassName?.asString() == Shader::class.simpleName
                }
            }

            private fun KaType.isCustomStruct(): Boolean {
                if (this !is KaClassType) return false
                return symbol.annotations.any {
                    it.classId?.shortClassName?.asString() in setOf(
                        ShaderInput::class.simpleName,
                        ShaderOutput::class.simpleName,
                        UniformBuffer::class.simpleName,
                        StorageBuffer::class.simpleName,
                    )
                }
            }

            private fun KaType.isVoid(): Boolean =
                this is KaClassType && classId.asFqNameString() == fqn(Unit::class)
        }
    }
}
