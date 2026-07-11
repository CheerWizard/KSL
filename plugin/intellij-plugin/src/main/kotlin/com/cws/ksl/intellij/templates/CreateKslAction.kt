package com.cws.ksl.intellij.templates

import com.cws.ksl.intellij.ui.KslBundle
import com.cws.ksl.intellij.ui.KslIcons
import com.intellij.ide.actions.CreateFileFromTemplateAction
import com.intellij.ide.actions.CreateFileFromTemplateDialog
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.NlsContexts
import com.intellij.psi.PsiDirectory
import org.jetbrains.annotations.NonNls

class CreateKslAction : CreateFileFromTemplateAction(
    KslBundle.NewKslShaderTitle,
    KslBundle.NewKslShaderDescription,
    KslIcons.Logo,
) {

    override fun getActionName(
        directory: PsiDirectory?,
        p1: @NonNls String,
        p2: @NonNls String?
    ): @NlsContexts.Command String = KslBundle.NewKslDialogTitle

    override fun buildDialog(
        project: Project,
        directory: PsiDirectory,
        builder: CreateFileFromTemplateDialog.Builder
    ) {
        builder.addKind(
            KslBundle.VertexShaderTitle,
            KslIcons.Logo,
            KslBundle.VertexShaderDescription,
        )
        builder.addKind(
            KslBundle.FragmentShaderTitle,
            KslIcons.Logo,
            KslBundle.FragmentShaderDescription,
        )
        builder.addKind(
            KslBundle.ComputeShaderTitle,
            KslIcons.Logo,
            KslBundle.ComputeShaderDescription,
        )
    }

}