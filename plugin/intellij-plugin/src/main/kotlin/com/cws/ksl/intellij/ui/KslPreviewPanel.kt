package com.cws.ksl.intellij.ui

import com.cws.ksl.core.KslConfigs
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.fileTypes.PlainTextFileType
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.VirtualFileEvent
import com.intellij.openapi.vfs.VirtualFileListener
import com.intellij.openapi.vfs.VirtualFileManager
import com.intellij.ui.EditorTextField
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTabbedPane
import java.awt.BorderLayout
import java.awt.Font
import java.io.File
import javax.swing.JPanel

data class KslPreviewTab(
    val title: String,
    val extension: String,
    val textField: EditorTextField,
)

class KslShaderPreviewPanel(
    private val project: Project,
    private val configs: KslConfigs,
    private val absoluteOutputDir: File,
) : JPanel(BorderLayout()), Disposable {

    private val tabs = JBTabbedPane()

    private val previewTabs = buildList {
        configs.languages.forEach {
            add(
                KslPreviewTab(
                    title = it.name,
                    extension = it.extension,
                    textField = createCodeArea(),
                )
            )
        }
        if (configs.spirv) {
            add(
                KslPreviewTab(
                    title = "SPIR-V",
                    extension = "spirv",
                    textField = createCodeArea(),
                )
            )
        }
    }

    init {
        previewTabs.forEach {
            tabs.addTab(it.title, JBScrollPane(it.textField))
        }
        add(tabs, BorderLayout.CENTER)

        VirtualFileManager.getInstance().addVirtualFileListener(
            object : VirtualFileListener {
                override fun contentsChanged(event: VirtualFileEvent) {
                    if (event.file.parent?.path == absoluteOutputDir.absolutePath) {
                        refreshFromFile(event.file)
                    }
                }
                override fun fileCreated(event: VirtualFileEvent) {
                    if (event.file.parent?.path == absoluteOutputDir.absolutePath) {
                        refreshFromFile(event.file)
                    }
                }
            },
            this
        )
    }

    override fun dispose() {
        // no-op
    }

    private fun refreshFromFile(file: VirtualFile) {
        ApplicationManager.getApplication().invokeLater {
            val content = String(file.contentsToByteArray())
            previewTabs.forEachIndexed { i, tab ->
                if (file.extension == tab.extension) {
                    tab.textField.text = content
                    tabs.selectedIndex = i
                    return@forEachIndexed
                }
            }
        }
    }

    private fun createCodeArea(): EditorTextField {x
        val fileType = PlainTextFileType.INSTANCE
        return EditorTextField("", project, fileType).apply {
            setOneLineMode(false)
            isEnabled = false
            font = Font("JetBrains Mono", Font.PLAIN, 12)
        }
    }

}
