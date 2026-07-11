package com.cws.ksl.core.quickfix

data class KslQuickFix(
    val name: String = "",
    val familyName: String,
    val actions: List<KslQuickAction>,
)

sealed interface KslQuickAction {
    data class AddAnnotation(val annotation: String) : KslQuickAction
    data class RemoveAnnotation(val annotation: String) : KslQuickAction
    data object RemoveCompanionObject : KslQuickAction
    data class Rename(val suggestedName: String) : KslQuickAction
}
