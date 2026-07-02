package com.xebia.otpgenerator.service

import com.xebia.otpgenerator.model.OtpResult
import java.nio.ByteBuffer
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Time-based One-Time Password (TOTP) generator implementing RFC 6238.
 *
 * Generates a 6-digit OTP that is valid for a configurable time step (default 30 seconds).
 * The OTP becomes invalid once the time period expires, satisfying the acceptance criteria:
 * "Given the OTP is generated, When the time period expires, Then the OTP should become invalid."
 */
class TotpGenerator(
    private val timeStepSeconds: Int = DEFAULT_TIME_STEP_SECONDS,
    private val codeDigits: Int = DEFAULT_CODE_DIGITS,
    private val algorithm: String = DEFAULT_ALGORITHM,
    private val timeProvider: TimeProvider = SystemTimeProvider()
) {

    companion object {
        const val DEFAULT_TIME_STEP_SECONDS = 30
        const val DEFAULT_CODE_DIGITS = 6
        const val DEFAULT_ALGORITHM = "HmacSHA1"
        private val DIGITS_POWER = intArrayOf(
            1, 10, 100, 1000, 10000, 100000, 1000000, 10000000, 100000000
        )
    }

    /**
     * Generates a TOTP code for the given secret key at the current time.
     *
     * @param secretKey The shared secret key (raw bytes).
     * @return OtpResult containing the OTP code and validity information.
     */
    fun generateOtp(secretKey: ByteArray): OtpResult {
        val currentTimeMillis = timeProvider.currentTimeMillis()
        return generateOtpAt(secretKey, currentTimeMillis)
    }

    /**
     * Generates a TOTP code for the given secret key at a specific timestamp.
     *
     * @param secretKey The shared secret key (raw bytes).
     * @param timeMillis The timestamp to generate the OTP for (Unix epoch millis).
     * @return OtpResult containing the OTP code and validity information.
     */
    fun generateOtpAt(secretKey: ByteArray, timeMillis: Long): OtpResult {
        val timeStep = timeMillis / (timeStepSeconds * 1000L)
        val code = generateCode(secretKey, timeStep)

        val stepStartMillis = timeStep * timeStepSeconds * 1000L
        val stepEndMillis = stepStartMillis + (timeStepSeconds * 1000L)

        return OtpResult(
            code = code,
            generatedAtMillis = timeMillis,
            validUntilMillis = stepEndMillis,
            timeStepSeconds = timeStepSeconds
        )
    }

    /**
     * Validates whether a given OTP code is currently valid for the given secret.
     *
     * @param secretKey The shared secret key (raw bytes).
     * @param otpCode The OTP code to validate.
     * @return true if the code matches the current time step's expected OTP.
     */
    fun validateOtp(secretKey: ByteArray, otpCode: String): Boolean {
        val currentOtp = generateOtp(secretKey)
        return currentOtp.code == otpCode && !currentOtp.isExpired()
    }

    /**
     * Validates whether a given OTP code is valid at a specific time.
     * Demonstrates the time-expiration behavior: an OTP generated at one time step
     * will NOT validate at a different time step.
     *
     * @param secretKey The shared secret key (raw bytes).
     * @param otpCode The OTP code to validate.
     * @param timeMillis The timestamp to validate against (Unix epoch millis).
     * @return true if the code matches the expected OTP for the given time step.
     */
    fun validateOtpAt(secretKey: ByteArray, otpCode: String, timeMillis: Long): Boolean {
        val expectedOtp = generateOtpAt(secretKey, timeMillis)
        return expectedOtp.code == otpCode
    }

    /**
     * Returns the number of seconds remaining before the current OTP expires.
     */
    fun getRemainingSeconds(): Int {
        val currentTimeMillis = timeProvider.currentTimeMillis()
        val elapsed = (currentTimeMillis / 1000) % timeStepSeconds
        return timeStepSeconds - elapsed.toInt()
    }

    private fun generateCode(secretKey: ByteArray, timeStep: Long): String {
        val timeBytes = ByteBuffer.allocate(8).putLong(timeStep).array()

        val mac = Mac.getInstance(algorithm)
        mac.init(SecretKeySpec(secretKey, algorithm))
        val hash = mac.doFinal(timeBytes)

        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)

        val otp = binary % DIGITS_POWER[codeDigits]
        return otp.toString().padStart(codeDigits, '0')
    }
}
