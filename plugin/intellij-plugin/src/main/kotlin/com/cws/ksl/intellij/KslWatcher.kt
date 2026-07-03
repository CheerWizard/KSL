package com.cws.ksl.intellij

import com.intellij.notification.Notification
import com.intellij.notification.NotificationType
import com.intellij.notification.Notifications
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFileManager
import com.intellij.openapi.vfs.newvfs.BulkFileListener
import com.intellij.openapi.vfs.newvfs.events.VFileEvent
import java.io.File
import java.nio.file.FileSystems
import java.nio.file.Path
import java.nio.file.StandardWatchEventKinds
import java.util.concurrent.Executors
import kotlin.concurrent.thread

class KslWatcher(private val project: Project) {

    private var isStarted = false

    fun start() {
        if (isStarted) {
            showNotification("KSL watcher already running", NotificationType.INFORMATION)
            return
        }
        isStarted = true

        val projectPath = project.basePath
        if (projectPath == null) {
            showNotification("Project path for KSL is null", NotificationType.ERROR)
            return
        }

        val projectDir = File(projectPath)

        // Only run watcher if Gradle setup exists
        if (!projectDir.resolve("build.gradle.kts").exists()) {
            showNotification("Project is not configured with Gradle setup for KSL. 'build.gradle.kts' is absent", NotificationType.ERROR)
            return
        }
        if (!projectDir.resolve("gradlew").exists()) {
            showNotification("Project is not configured with Gradle setup for KSL. 'gradlew' is absent", NotificationType.ERROR)
            return
        }

        // run watcher connection for .kt file changes and notify user in IDE and recompile
        val connection = project.messageBus.connect()
        connection.subscribe(
            VirtualFileManager.VFS_CHANGES,
            object : BulkFileListener {
                override fun after(events: List<VFileEvent>) {
                    val hasKtChange = events.any { event ->
                        event.file?.extension == "kt" &&
                        event.file?.path?.startsWith(projectDir.path) == true
                    }
                    if (hasKtChange) {
                        println("KSL: .kt file changed via VFS")
                        gradleCompile(projectDir)
                    }
                }
            }
        )

        showNotification("KSL watcher is started", NotificationType.INFORMATION)
    }

    fun stop() {
        isStarted = false
    }

    private fun gradleCompile(projectDir: File) {
        val gradlew = projectDir.resolve(
            if (System.getProperty("os.name").contains("Windows")) "gradlew.bat" else "gradlew"
        )

        if (!gradlew.exists()) {
            println("KSL: gradlew not found at ${gradlew.absolutePath}")
            return
        }

        println("KSL: running ${gradlew.absolutePath} compileKotlin")

        val process = ProcessBuilder(gradlew.absolutePath, "compileKotlin", "--daemon")
            .directory(projectDir)
            .redirectErrorStream(true)
            .start()

        thread(isDaemon = true) {
            val output = process.inputStream.bufferedReader().readText()
            val exitCode = process.waitFor()
            println("KSL: gradle exit=$exitCode output=$output")

            ApplicationManager.getApplication().invokeLater {
                if (exitCode == 0) {
                    showNotification("Shaders compiled", NotificationType.INFORMATION)
                } else {
                    // Extract KSL errors from output
                    val errors = output.lines()
                        .filter { it.contains("[KSL]") || it.contains("error:") }
                        .joinToString("\n")
                    showNotification("KSL compile failed:\n$errors", NotificationType.ERROR)
                }
            }
        }
    }

    fun showNotification(message: String, type: NotificationType) {
        Notifications.Bus.notify(Notification("KSL", "Kotlin Shading Language", message, type))
    }

}