package com.cws.ksl.plugin

import com.cws.ksl.core.KslLogLevel
import com.cws.ksl.core.KslLogWriter
import com.cws.ksl.core.KslLogger
import com.cws.ksl.core.KslSourceLocation
import com.cws.ksl.core.quickfix.KslQuickFix
import org.jetbrains.kotlin.cli.common.messages.CompilerMessageLocation
import org.jetbrains.kotlin.cli.common.messages.CompilerMessageSeverity
import org.jetbrains.kotlin.cli.common.messages.MessageCollector
import java.io.File

class KslCompilerLogWriter(
    private val messageCollector: MessageCollector,
) : KslLogWriter {

    override fun write(
        logLevel: KslLogLevel,
        tag: String,
        message: String,
        exception: Throwable?,
        showStackTrace: Boolean,
        quickFixes: List<KslQuickFix>,
    ) {
        messageCollector.report(
            severity = logLevel.toCompilerMessageSeverity(),
            message = "[$tag] $message",
            location = KslLogger.sourceLocation?.toCompilerSourceLocation(),
        )
    }

}

fun KslLogLevel.toCompilerMessageSeverity() = when (this) {
    KslLogLevel.ERROR -> CompilerMessageSeverity.ERROR
    KslLogLevel.WARNING -> CompilerMessageSeverity.WARNING
    else -> CompilerMessageSeverity.INFO
}

fun KslSourceLocation.toCompilerSourceLocation(): CompilerMessageLocation? {
    val lineContent = try {
        File(path).readLines().getOrNull(line - 1)
    } catch (e: Exception) {
        null
    }

    return CompilerMessageLocation.create(
        path = path,
        line = line,
        column = column,
        lineContent = lineContent,
    )
}
