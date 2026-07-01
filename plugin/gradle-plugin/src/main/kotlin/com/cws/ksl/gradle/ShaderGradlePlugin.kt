package com.cws.ksl.gradle

import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.gradle.plugin.*

class ShaderGradlePlugin : KotlinCompilerPluginSupportPlugin {

    override fun apply(target: Project) {
        target.extensions.create("ksl", ShaderExtension::class.java)
        target.dependencies.add(
            "implementation",
            "com.cws.ksl:runtime:0.1.0-SNAPSHOT"
        )
    }

    override fun isApplicable(kotlinCompilation: KotlinCompilation<*>) = true

    override fun getCompilerPluginId() = "com.cws.ksl"

    override fun getPluginArtifact() = SubpluginArtifact(
        groupId    = "com.cws.ksl",
        artifactId = "compiler-plugin",
        version    = "0.1.0-SNAPSHOT"
    )

    override fun applyToCompilation(
        kotlinCompilation: KotlinCompilation<*>
    ): Provider<List<SubpluginOption>> {
        val project = kotlinCompilation.target.project
        return project.provider {
            val extension = project.extensions.getByType(ShaderExtension::class.java)
            listOf(
                SubpluginOption("outputDir", project.file(extension.outputDir).absolutePath),
                SubpluginOption("targets", extension.targets.joinToString(";")),
                SubpluginOption("logLevel", extension.logLevel.name),
            )
        }
    }

}