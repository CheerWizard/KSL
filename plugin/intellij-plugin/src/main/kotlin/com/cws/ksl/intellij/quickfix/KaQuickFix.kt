package com.cws.ksl.intellij.quickfix

import com.cws.ksl.core.quickfix.KslQuickAction
import com.cws.ksl.core.quickfix.KslQuickFix
import com.intellij.codeInspection.LocalQuickFix
import com.intellij.codeInspection.ProblemDescriptor
import com.intellij.codeInspection.util.IntentionFamilyName
import com.intellij.codeInspection.util.IntentionName
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.project.Project
import com.intellij.refactoring.rename.RenameProcessor
import org.jetbrains.kotlin.psi.KtAnnotation
import org.jetbrains.kotlin.psi.KtObjectDeclaration
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtPsiFactory
import org.jetbrains.kotlin.psi.psiUtil.getStrictParentOfType

class KaQuickFix(private val quickFix: KslQuickFix) : LocalQuickFix {

    override fun getName(): @IntentionName String = quickFix.name.ifEmpty { super.getName() }
    override fun getFamilyName(): @IntentionFamilyName String = quickFix.familyName

    override fun applyFix(project: Project, problemDescriptor: ProblemDescriptor) {
        val psiFactory = KtPsiFactory(project)
        quickFix.actions.forEach { action ->
            when (action) {
                is KslQuickAction.AddAnnotation -> {
                    (problemDescriptor.psiElement as? KtProperty)?.let { element ->
                        val annotation = psiFactory.createAnnotationEntry(action.annotation)
                        element.addAnnotationEntry(annotation)
                    }
                }

                is KslQuickAction.RemoveAnnotation -> {
                    (problemDescriptor.psiElement.getStrictParentOfType<KtAnnotation>())?.let { element ->
                        WriteCommandAction.runWriteCommandAction(project) {
                            element.delete()
                        }
                    }
                }

                is KslQuickAction.RemoveCompanionObject -> {
                    val element   = problemDescriptor.psiElement
                    val companion = (element as? KtObjectDeclaration)
                        ?.takeIf { it.isCompanion() }
                        ?: element.getStrictParentOfType<KtObjectDeclaration>()?.takeIf { it.isCompanion() }
                        ?: return

                    WriteCommandAction.runWriteCommandAction(project) {
                        companion.delete()
                    }
                }

                is KslQuickAction.Rename -> {
                    val element = problemDescriptor.psiElement
                    val property = element.getStrictParentOfType<KtProperty>()
                        ?: element.getStrictParentOfType<KtParameter>()
                        ?: return

                    // Show rename dialog with suggested name pre-filled
                    val processor = RenameProcessor(
                        project,
                        property,
                        action.suggestedName,
                        false,
                        false,
                    )

                    // Show preview dialog so user can confirm or change the name
                    processor.setPrepareSuccessfulSwingThreadCallback {}
                    processor.run()
                }
            }
        }
    }

}