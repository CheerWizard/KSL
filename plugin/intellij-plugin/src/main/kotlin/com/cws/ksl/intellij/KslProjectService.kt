package com.cws.ksl.intellij

import com.cws.ksl.core.KslConfigs
import com.cws.ksl.core.translation.ShaderLanguage
import com.cws.ksl.plugin.KslCompilerConfig
import com.intellij.notification.NotificationType
import com.intellij.openapi.Disposable
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import java.io.File

@Service(Service.Level.PROJECT)
class KslProjectService(private val project: Project) : Disposable {

    var configs = KslConfigs()

    private val watcher = KslWatcher(project)

    init {
        if (isKslProject()) {
            loadConfig()
            watcher.start()
        }
    }

    private fun loadConfig() {
        val projectPath = project.basePath ?: return
        val buildFile = File(projectPath).resolve("build.gradle.kts")

        if (!buildFile.exists()) return

        val content = buildFile.readText()

        val languages = buildList {
            if (parseBoolFlag(content, KslCompilerConfig.GLSL.key)) add(ShaderLanguage.GLSL)
            if (parseBoolFlag(content, KslCompilerConfig.WGSL.key)) add(ShaderLanguage.WGSL)
            if (parseBoolFlag(content, KslCompilerConfig.MSL.key)) add(ShaderLanguage.MSL)
        }

        configs = KslConfigs(
            spirv = parseBoolFlag(content, KslCompilerConfig.SPIRV.key),
            languages = languages,
        )

        println("KSL: loaded config $configs")
    }

    private fun parseBoolFlag(content: String, flag: String): Boolean {
        val match = Regex("""$flag\s*=\s*(true|false)""").find(content)
        return match?.groupValues?.get(1) == "true"
    }

    private fun isKslProject(): Boolean {
        val projectPath = project.basePath ?: return false
        val projectDir = File(projectPath)
        val buildFile = projectDir.resolve("build.gradle.kts")
        if (!buildFile.exists()) return false
        val content = buildFile.readText()
        // KSL gradle plugin must be applied
        return content.contains("id(\"com.cws.ksl\")") || content.contains("id('com.cws.ksl')")
    }

    override fun dispose() {
        if (isKslProject()) {
            watcher.stop()
            watcher.showNotification("KSL watcher is stopped", NotificationType.INFORMATION)
        }
    }

}