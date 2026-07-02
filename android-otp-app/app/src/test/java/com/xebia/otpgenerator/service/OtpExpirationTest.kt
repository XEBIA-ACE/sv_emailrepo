package com.xebia.otpgenerator.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Focused test suite validating the acceptance criteria:
 * "Given the OTP is generated, When the time period expires, Then the OTP should become invalid."
 *
 * Tests multiple scenarios of OTP expiration behavior.
 */
class OtpExpirationTest {

    private val testSecret = "SecureTestKey12345!!".toByteArray()

    @Test
    fun `ACCEPTANCE CRITERIA - OTP valid during time period, invalid after expiry`() {
        val mockTime = MockTimeProvider()
        val generator = TotpGenerator(timeStepSeconds = 30, timeProvider = mockTime)

        // GIVEN: The OTP is generated
        mockTime.currentTime = 1000000L * 1000
        val otpResult = generator.generateOtp(testSecret)
        val generatedCode = otpResult.code

        // Verify: OTP is valid during its time period
        assertFalse("OTP should be valid during its time period",
            otpResult.isExpiredAt(mockTime.currentTime))
        assertTrue("Validation should pass during time period",
            generator.validateOtpAt(testSecret, generatedCode, mockTime.currentTime))

        // WHEN: The time period expires
        val expiredTime = otpResult.validUntilMillis + 1

        // THEN: The OTP should become invalid
        assertTrue("OTP should become invalid after time period expires",
            otpResult.isExpiredAt(expiredTime))
        assertFalse("Validation should fail for expired OTP",
            generator.validateOtpAt(testSecret, generatedCode, expiredTime))
    }

    @Test
    fun `OTP is invalid one second after period boundary`() {
        val mockTime = MockTimeProvider()
        val generator = TotpGenerator(timeStepSeconds = 30, timeProvider = mockTime)

        mockTime.currentTime = 500000L * 1000
        val otpResult = generator.generateOtp(testSecret)

        // One second before expiry - still valid
        val justBeforeExpiry = otpResult.validUntilMillis - 1000
        assertFalse(otpResult.isExpiredAt(justBeforeExpiry))

        // Exactly at expiry boundary - invalid
        assertTrue(otpResult.isExpiredAt(otpResult.validUntilMillis))

        // One second after expiry - invalid
        val justAfterExpiry = otpResult.validUntilMillis + 1000
        assertTrue(otpResult.isExpiredAt(justAfterExpiry))
    }

    @Test
    fun `expired OTP code does not match new time period code`() {
        val mockTime = MockTimeProvider()
        val generator = TotpGenerator(timeStepSeconds = 30, timeProvider = mockTime)

        // Generate OTP in first period
        mockTime.currentTime = 300000L * 1000
        val firstOtp = generator.generateOtp(testSecret)

        // Generate OTP in next period (after expiry)
        mockTime.currentTime = firstOtp.validUntilMillis + 1000
        val secondOtp = generator.generateOtp(testSecret)

        // The expired code should not match the new valid code
        assertNotEquals("Expired OTP should differ from new period OTP",
            firstOtp.code, secondOtp.code)
    }

    @Test
    fun `OTP with custom time step expires correctly`() {
        val mockTime = MockTimeProvider()
        val generator = TotpGenerator(timeStepSeconds = 60, timeProvider = mockTime) // 60s step

        mockTime.currentTime = 200000L * 1000
        val otpResult = generator.generateOtp(testSecret)

        // Valid within the 60-second window
        val midPeriod = mockTime.currentTime + 30000 // 30 seconds later
        assertFalse(otpResult.isExpiredAt(midPeriod))

        // Invalid after the 60-second window
        val afterPeriod = otpResult.validUntilMillis + 1
        assertTrue(otpResult.isExpiredAt(afterPeriod))
    }

    @Test
    fun `validation rejects OTP from previous period`() {
        val mockTime = MockTimeProvider()
        val generator = TotpGenerator(timeStepSeconds = 30, timeProvider = mockTime)

        // Generate in period N
        mockTime.currentTime = 90000L * 1000
        val periodNOtp = generator.generateOtp(testSecret)

        // Move to period N+1
        mockTime.currentTime = periodNOtp.validUntilMillis + 5000

        // Period N code should no longer validate
        assertFalse("Previous period OTP should not validate in current period",
            generator.validateOtp(testSecret, periodNOtp.code))
    }
}
