package com.xebia.otpgenerator.service

import com.xebia.otpgenerator.model.OtpResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for TotpGenerator verifying:
 * - OTP generation produces valid 6-digit codes
 * - OTP becomes invalid when time period expires (acceptance criteria)
 * - Same time step produces same OTP (deterministic)
 * - Different time steps produce different OTPs
 */
class TotpGeneratorTest {

    private lateinit var generator: TotpGenerator
    private lateinit var mockTimeProvider: MockTimeProvider

    private val testSecret = "12345678901234567890".toByteArray()

    @Before
    fun setUp() {
        mockTimeProvider = MockTimeProvider()
        generator = TotpGenerator(timeProvider = mockTimeProvider)
    }

    @Test
    fun `generateOtp produces 6-digit code`() {
        mockTimeProvider.currentTime = 1000000L * 1000 // 1,000,000 seconds in millis
        val result = generator.generateOtp(testSecret)
        assertEquals(6, result.code.length)
        assertTrue(result.code.all { it.isDigit() })
    }

    @Test
    fun `generateOtp produces consistent results within same time step`() {
        // Both timestamps are within the same 30-second window
        val timeStep30Start = 30000L * 1000 // start of a 30s step
        mockTimeProvider.currentTime = timeStep30Start + 5000 // 5 seconds in
        val result1 = generator.generateOtp(testSecret)

        mockTimeProvider.currentTime = timeStep30Start + 25000 // 25 seconds in
        val result2 = generator.generateOtp(testSecret)

        assertEquals(result1.code, result2.code)
    }

    @Test
    fun `OTP becomes invalid when time period expires - acceptance criteria`() {
        // Given: OTP is generated at time T
        val generationTime = 60000L * 1000 // 60,000 seconds in millis
        mockTimeProvider.currentTime = generationTime
        val otpResult = generator.generateOtp(testSecret)

        // Verify OTP is initially valid
        assertFalse("OTP should be valid immediately after generation",
            otpResult.isExpiredAt(generationTime))

        // When: The time period expires (move past the 30-second window)
        val afterExpiry = otpResult.validUntilMillis + 1

        // Then: The OTP should become invalid
        assertTrue("OTP should become invalid after time period expires",
            otpResult.isExpiredAt(afterExpiry))
    }

    @Test
    fun `validateOtp returns false for expired OTP`() {
        // Generate OTP at time T
        val timeT = 90000L * 1000
        mockTimeProvider.currentTime = timeT
        val otpResult = generator.generateOtp(testSecret)

        // Move time to next period (OTP expired)
        val nextPeriod = otpResult.validUntilMillis + 1000
        mockTimeProvider.currentTime = nextPeriod

        // Validate the old OTP code at new time - should fail
        assertFalse("Expired OTP should not validate",
            generator.validateOtp(testSecret, otpResult.code))
    }

    @Test
    fun `validateOtpAt returns false when validated at different time step`() {
        // Generate at time T
        val timeT = 120000L * 1000
        val otpResult = generator.generateOtpAt(testSecret, timeT)

        // Validate at a later time step (expired)
        val laterTime = timeT + 60000 // 60 seconds later (different time step)
        assertFalse("OTP should not validate at a different time step",
            generator.validateOtpAt(testSecret, otpResult.code, laterTime))
    }

    @Test
    fun `different time steps produce different OTPs`() {
        val time1 = 0L
        val time2 = 31000L * 1000 // 31 seconds later (next 30s step)

        val otp1 = generator.generateOtpAt(testSecret, time1)
        val otp2 = generator.generateOtpAt(testSecret, time2)

        assertNotEquals("Different time steps should produce different OTPs",
            otp1.code, otp2.code)
    }

    @Test
    fun `OTP result contains correct validity window`() {
        val generationTime = 45000L * 1000 // 45,000 seconds
        mockTimeProvider.currentTime = generationTime
        val result = generator.generateOtp(testSecret)

        assertTrue(result.validUntilMillis > result.generatedAtMillis)
        assertEquals(30, result.timeStepSeconds)
    }

    @Test
    fun `remainingSeconds decreases over time within a period`() {
        val startOfPeriod = 30000L * 1000
        mockTimeProvider.currentTime = startOfPeriod
        val remaining1 = generator.getRemainingSeconds()

        mockTimeProvider.currentTime = startOfPeriod + 10000 // 10 seconds later
        val remaining2 = generator.getRemainingSeconds()

        assertTrue("Remaining seconds should decrease over time",
            remaining2 < remaining1)
    }

    @Test
    fun `OtpResult remainingSeconds returns 0 when expired`() {
        val generationTime = 60000L * 1000
        mockTimeProvider.currentTime = generationTime
        val result = generator.generateOtp(testSecret)

        val afterExpiry = result.validUntilMillis + 5000
        assertEquals(0, result.remainingSecondsAt(afterExpiry))
    }

    @Test
    fun `generateOtp works with different secret keys`() {
        val secret1 = "ABCDEFGHIJ1234567890".toByteArray()
        val secret2 = "0987654321JIHGFEDCBA".toByteArray()

        mockTimeProvider.currentTime = 100000L * 1000
        val otp1 = generator.generateOtp(secret1)
        val otp2 = generator.generateOtp(secret2)

        assertNotEquals("Different secrets should produce different OTPs",
            otp1.code, otp2.code)
    }

    @Test
    fun `validateOtp returns true for current valid OTP`() {
        mockTimeProvider.currentTime = 150000L * 1000
        val otpResult = generator.generateOtp(testSecret)

        assertTrue("Current OTP should validate successfully",
            generator.validateOtp(testSecret, otpResult.code))
    }

    /**
     * Verifies the known TOTP test vector from RFC 6238.
     * Secret: "12345678901234567890" (ASCII)
     * Time: 59 seconds (time step 1)
     * Expected for SHA1, 8 digits: 94287082
     * For 6 digits: 287082
     */
    @Test
    fun `RFC 6238 test vector validation`() {
        val rfcSecret = "12345678901234567890".toByteArray()
        val rfcGenerator = TotpGenerator(
            timeStepSeconds = 30,
            codeDigits = 8,
            timeProvider = mockTimeProvider
        )

        mockTimeProvider.currentTime = 59L * 1000
        val result = rfcGenerator.generateOtp(rfcSecret)
        assertEquals("94287082", result.code)
    }
}

/**
 * Mock time provider for deterministic testing.
 */
class MockTimeProvider(var currentTime: Long = 0L) : TimeProvider {
    override fun currentTimeMillis(): Long = currentTime
}
