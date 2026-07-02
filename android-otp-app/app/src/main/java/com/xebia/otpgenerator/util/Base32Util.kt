package com.xebia.otpgenerator.util

import org.apache.commons.codec.binary.Base32

/**
 * Utility for Base32 encoding/decoding of TOTP secret keys.
 * TOTP secrets are commonly distributed in Base32 format (e.g., QR codes).
 */
object Base32Util {

    private val base32 = Base32()

    /**
     * Decodes a Base32-encoded string to raw bytes.
     * Used when importing secrets from QR codes or manual entry.
     */
    fun decode(encoded: String): ByteArray {
        val cleanedInput = encoded.uppercase().replace(" ", "").replace("-", "")
        return base32.decode(cleanedInput)
    }

    /**
     * Encodes raw bytes to a Base32 string.
     * Used when displaying or exporting secret keys.
     */
    fun encode(data: ByteArray): String {
        return base32.encodeToString(data).replace("=", "")
    }
}
