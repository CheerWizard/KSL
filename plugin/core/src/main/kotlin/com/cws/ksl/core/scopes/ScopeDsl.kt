package com.cws.ksl.core.scopes

import kotlin.annotation.AnnotationRetention.BINARY

@DslMarker
@Target(AnnotationTarget.CLASS)
@Retention(BINARY)
@MustBeDocumented
annotation class ScopeDsl