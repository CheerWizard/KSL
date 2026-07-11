package com.cws.ksl.intellij.inspection

import com.cws.ksl.core.KslLogLevel
import com.cws.ksl.core.KslLogWriter
import com.cws.ksl.core.quickfix.KslQuickFix
import com.cws.ksl.intellij.quickfix.KaQuickFix
import com.intellij.codeInspection.ProblemHighlightType
import com.intellij.codeInspection.ProblemsHolder
import com.intellij.psi.PsiElement

class KslInspectionLogWriter : KslLogWriter {

    var holder: ProblemsHolder? = null
    var currentPsiElement: PsiElement? = null

    override fun write(
        logLevel: KslLogLevel,
        tag: String,
        message: String,
        exception: Throwable?,
        showStackTrace: Boolean,
        quickFixes: List<KslQuickFix>,
    ) {
        holder?.let { holder ->
            currentPsiElement?.let { psiElement ->
                holder.registerProblem(
                    psiElement,
                    message,
                    logLevel.toProblemHighlightType(),
                    *quickFixes.map { KaQuickFix(it) }.toTypedArray(),
                )
            }
        }
    }

    private fun KslLogLevel.toProblemHighlightType() = when (this) {
        KslLogLevel.ERROR -> ProblemHighlightType.GENERIC_ERROR
        KslLogLevel.WARNING -> ProblemHighlightType.WARNING
        else -> ProblemHighlightType.INFORMATION
    }

}
