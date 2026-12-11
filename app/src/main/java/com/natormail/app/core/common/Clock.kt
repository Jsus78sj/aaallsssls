package com.natormail.app.core.common

fun interface Clock {
    fun nowEpochMs(): Long

    fun nowEpochSec(): Long = nowEpochMs() / 1_000L

    companion object {
        val System: Clock = Clock { java.lang.System.currentTimeMillis() }
    }
}
