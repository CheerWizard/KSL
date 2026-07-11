package com.cws.ksl.core

import com.cws.ksl.core.KslLogger.sourceLocation
import com.cws.ksl.core.quickfix.KslQuickFix
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.jvm.Throws

enum class KslLogLevel {
    NONE,
    VERBOSE,
    INFO,
    DEBUG,
    WARNING,
    ERROR;

    override fun toString(): String {
        return when (this) {
            NONE -> ""
            VERBOSE -> "[VERBOSE]"
            DEBUG -> "[DEBUG]"
            INFO -> "[INFO]"
            WARNING -> "[WARNING]"
            ERROR -> "[ERROR]"
        }
    }

    fun toColorCode(): String {
        return when (this) {
            NONE, VERBOSE -> "\u001B[0m"
            DEBUG, INFO -> "\u001B[32m"
            WARNING -> "\u001B[33m"
            ERROR -> "\u001B[31m"
        }
    }
}

data class KslSourceLocation(
    var path: String,
    var file: String,
    var line: Int,
    var column: Int,
) {
    override fun toString() = "$file:$line:$column"
}

data class KslLog(
    val timestamp: String = KslTimeFormatter.format(),
    val threadName: String = Thread.currentThread().name,
    val message: String,
    val logLevel: KslLogLevel,
)

object KslTimeFormatter {

    private val formatter = DateTimeFormatter.ofPattern("HH:mm:ss:SSS")

    fun format(time: LocalDateTime = LocalDateTime.now()) = time.format(formatter)

}

interface KslLogWriter {
    fun write(
        logLevel: KslLogLevel,
        tag: String,
        message: String,
        exception: Throwable? = null,
        showStackTrace: Boolean = false,
        quickFixes: List<KslQuickFix> = emptyList(),
    )
}

class DefaultKslLogWriter : KslLogWriter {

    override fun write(
        logLevel: KslLogLevel,
        tag: String,
        message: String,
        exception: Throwable?,
        showStackTrace: Boolean,
        quickFixes: List<KslQuickFix>,
    ) {
        val log = createLog(logLevel, tag, message)

        if (logLevel.ordinal >= KslLogLevel.ERROR.ordinal) {
            System.err.println("${logLevel.toColorCode()}$log")
        } else {
            println("${logLevel.toColorCode()}$log")
        }

        if (KslLogger.showStackTrace) {
            exception?.printStackTrace()
        }
    }

    private fun createLog(
        logLevel: KslLogLevel,
        tag: String,
        message: String
    ): String {
        val log = KslLog(logLevel = logLevel, message = message)
        return buildString {
            appendLine()
            append("[${log.timestamp}]")
            append("[$tag]")
            append(log.logLevel.toString())
            append(" ")
            if (logLevel >= KslLogLevel.WARNING) {
                sourceLocation?.let { location ->
                    append(location.toString())
                    append(" - ")
                }
            }
            append(log.message)
        }
    }

}

class KslException : Exception()

object KslLogger {

    private const val TAG = "KSL"

    var logLevel = KslLogLevel.VERBOSE
    var sourceLocation: KslSourceLocation? = null
    var logWriter: KslLogWriter = DefaultKslLogWriter()
    var showStackTrace = false

    fun v(message: String) = log(KslLogLevel.VERBOSE, TAG, message)
    fun i(message: String) = log(KslLogLevel.INFO, TAG, message)
    fun d(message: String) = log(KslLogLevel.DEBUG, TAG, message)
    fun w(
        message: String,
        exception: Throwable? = null,
        quickFixes: List<KslQuickFix> = emptyList()
    ) = log(KslLogLevel.WARNING, TAG, message, exception, quickFixes = quickFixes)

    @Throws(KslException::class)
    fun e(
        message: String,
        exception: Throwable? = null,
        quickFixes: List<KslQuickFix> = emptyList(),
    ): Nothing {
        log(KslLogLevel.ERROR, TAG, message, exception, quickFixes = quickFixes)
        throw KslException()
    }

    fun log(
        logLevel: KslLogLevel,
        tag: String,
        message: String,
        exception: Throwable? = null,
        quickFixes: List<KslQuickFix> = emptyList()
    ) {
        if (logLevel < this.logLevel || this.logLevel == KslLogLevel.NONE) return
        logWriter.write(logLevel, tag, message, exception, showStackTrace, quickFixes)
    }

}
