package com.cws.ksl.gradle

import com.cws.ksl.plugin.KslCompilerConfig
import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.gradle.plugin.*

class KslGradlePlugin : KotlinCompilerPluginSupportPlugin {

    override fun apply(target: Project) {
        target.extensions.create("ksl", KslGradleExtension::class.java)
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
            val extension = project.extensions.getByType(KslGradleExtension::class.java)
            listOf(
                SubpluginOption(KslCompilerConfig.OUTPUT_DIR.key, project.file(extension.outputDir).absolutePath),
                SubpluginOption(KslCompilerConfig.LOG_LEVEL.key, extension.logLevel.name),
                SubpluginOption(KslCompilerConfig.GLSL.key, extension.glsl.toString()),
                SubpluginOption(KslCompilerConfig.SPIRV.key, extension.spirv.toString()),
                SubpluginOption(KslCompilerConfig.WGSL.key, extension.wgsl.toString()),
                SubpluginOption(KslCompilerConfig.MSL.key, extension.msl.toString()),
            )
        }
    }

}