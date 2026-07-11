package com.cws.ksl.intellij.ui

import com.cws.ksl.intellij.KslProjectService
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory

class KslPreviewWindowFactory : ToolWindowFactory {

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val service = project.getService(KslProjectService::class.java) ?: return
        val panel = KslShaderPreviewPanel(project, service.configs, service.absoluteOutputDir ?: return)
        val content = toolWindow.contentManager.factory.createContent(panel, "", false)
        toolWindow.contentManager.addContent(content)
    }

    override fun shouldBeAvailable(project: Project): Boolean {
        return project.getService(KslProjectService::class.java) != null
    }

}