package com.cws.ksl.plugin

import com.cws.ksl.core.KslLogLevel

fun String.toKslLogLevel(): KslLogLevel = KslLogLevel.entries.find { it.name == this } ?: KslLogLevel.VERBOSE