package com.cws.ksl.core

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

enum class KslLogLevel {
    NONE,
    VERBOSE,
    INFO,
    DEBUG,
    WARNING,
    ERROR,
    FATAL;

    override fun toString(): String {
        return when (this) {
            NONE -> ""
            VERBOSE -> "[VERBOSE]"
            DEBUG -> "[DEBUG]"
            INFO -> "[INFO]"
            WARNING -> "[WARNING]"
            ERROR -> "[ERROR]"
            FATAL -> "[FATAL]"
        }
    }

    fun toColorCode(): String {
        return when (this) {
            NONE, VERBOSE -> "\u001B[0m"
            DEBUG, INFO -> "\u001B[32m"
            WARNING -> "\u001B[33m"
            ERROR, FATAL -> "\u001B[31m"
        }
    }
}

data class KslSourceLocation(
    val file: String,
    val line: Int,
    val column: Int,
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

class ShaderCompileException(message: String) : Exception(message)

object KslLogger {

    private const val TAG = "KSL"

    var logLevel = KslLogLevel.VERBOSE
    var sourceLocation: KslSourceLocation? = null
    var showStackTrace = false

    fun v(message: String) = log(KslLogLevel.VERBOSE, TAG, message)
    fun i(message: String) = log(KslLogLevel.INFO, TAG, message)
    fun d(message: String) = log(KslLogLevel.DEBUG, TAG, message)
    fun w(message: String, exception: Throwable? = null) = log(KslLogLevel.WARNING, TAG, message, exception)
    fun e(message: String, exception: Throwable? = null) = log(KslLogLevel.ERROR, TAG, message, exception)
    @Throws(ShaderCompileException::class)
    fun f(message: String, exception: Throwable? = null): Nothing {
        log(KslLogLevel.FATAL, TAG, message, exception)
        if (showStackTrace) {
            ShaderCompileException(message).printStackTrace()
        }
        throw ShaderCompileException(message)
    }

    fun log(logLevel: KslLogLevel, tag: String, message: String, exception: Throwable? = null) {
        if (logLevel < this.logLevel || this.logLevel == KslLogLevel.NONE) return

        val log = createLog(logLevel, tag, message)

        if (logLevel.ordinal >= KslLogLevel.ERROR.ordinal) {
            System.err.println("${logLevel.toColorCode()}$log")
        } else {
            println("${logLevel.toColorCode()}$log")
        }

        if (logLevel == KslLogLevel.FATAL) {
            if (showStackTrace) {
                ShaderCompileException(message).printStackTrace()
            }
            throw ShaderCompileException(message)
        }

        if (showStackTrace) {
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
