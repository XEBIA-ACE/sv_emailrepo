package com.xebia.otpgenerator.model

/**
 * Represents a generated OTP with its metadata.
 *
 * @property code The generated OTP code (6 digits).
 * @property generatedAtMillis Timestamp when the OTP was generated (Unix epoch millis).
 * @property validUntilMillis Timestamp when the OTP expires (Unix epoch millis).
 * @property timeStepSeconds The time step duration in seconds.
 */
data class OtpResult(
    val code: String,
    val generatedAtMillis: Long,
    val validUntilMillis: Long,
    val timeStepSeconds: Int
) {
    /**
     * Returns true if the OTP has expired based on the current system time.
     */
    fun isExpired(): Boolean = isExpiredAt(System.currentTimeMillis())

    /**
     * Returns true if the OTP has expired at the given timestamp.
     */
    fun isExpiredAt(currentTimeMillis: Long): Boolean = currentTimeMillis >= validUntilMillis

    /**
     * Returns remaining validity in seconds, or 0 if expired.
     */
    fun remainingSeconds(): Int = remainingSecondsAt(System.currentTimeMillis())

    /**
     * Returns remaining validity in seconds at the given timestamp, or 0 if expired.
     */
    fun remainingSecondsAt(currentTimeMillis: Long): Int {
        val remaining = (validUntilMillis - currentTimeMillis) / 1000
        return if (remaining > 0) remaining.toInt() else 0
    }
}
