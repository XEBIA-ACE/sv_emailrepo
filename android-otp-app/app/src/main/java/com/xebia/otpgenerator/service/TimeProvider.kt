package com.xebia.otpgenerator.service

/**
 * Abstraction for time retrieval, enabling testability of time-dependent TOTP logic.
 */
interface TimeProvider {
    fun currentTimeMillis(): Long
}

/**
 * Default implementation using system clock.
 */
class SystemTimeProvider : TimeProvider {
    override fun currentTimeMillis(): Long = System.currentTimeMillis()
}
