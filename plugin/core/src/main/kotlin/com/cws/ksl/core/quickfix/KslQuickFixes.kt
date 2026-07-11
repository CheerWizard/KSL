package com.cws.ksl.core.quickfix

import com.cws.ksl.KslArray
import com.cws.ksl.core.translation.ShaderLanguage

object KslQuickFixes {

    val addKslArrayAnnotation = listOf(
        KslQuickFix(
            familyName = "Add @${KslArray::class.simpleName} annotation",
            actions = listOf(
                KslQuickAction.AddAnnotation("@${KslArray::class.simpleName}"),
            )
        )
    )

    val removeCompanionObject = listOf(
        KslQuickFix(
            familyName = "Remove companion object",
            actions = listOf(
                KslQuickAction.RemoveCompanionObject,
            )
        )
    )

    fun renameReservedKeyword(name: String, language: ShaderLanguage) = listOf(
        KslQuickFix(
            name = "Rename '$name' (reserved in ${language})",
            familyName = "Rename reserved shader keyword",
            actions = listOf(
                KslQuickAction.Rename("_$name"),
            )
        )
    )

}
