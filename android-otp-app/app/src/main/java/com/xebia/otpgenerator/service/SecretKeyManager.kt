package com.xebia.otpgenerator.service

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Manages secure storage and retrieval of TOTP secret keys using Android Keystore.
 */
class SecretKeyManager(context: Context) {

    companion object {
        private const val KEYSTORE_ALIAS = "otp_key_encryption"
        private const val PREFS_NAME = "otp_secrets"
        private const val KEY_SECRET = "encrypted_secret"
        private const val KEY_IV = "encryption_iv"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH = 128
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Generates a new random TOTP secret key (20 bytes / 160 bits) and stores it securely.
     *
     * @return The generated secret key bytes.
     */
    fun generateAndStoreSecret(): ByteArray {
        val secret = ByteArray(20)
        SecureRandom().nextBytes(secret)
        storeSecret(secret)
        return secret
    }

    /**
     * Stores the given secret key securely using Android Keystore encryption.
     */
    fun storeSecret(secret: ByteArray) {
        val encryptionKey = getOrCreateEncryptionKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, encryptionKey)

        val encryptedBytes = cipher.doFinal(secret)
        val iv = cipher.iv

        prefs.edit()
            .putString(KEY_SECRET, Base64.encodeToString(encryptedBytes, Base64.NO_WRAP))
            .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            .apply()
    }

    /**
     * Retrieves the stored secret key, decrypting it from secure storage.
     *
     * @return The decrypted secret key bytes, or null if no key is stored.
     */
    fun retrieveSecret(): ByteArray? {
        val encryptedBase64 = prefs.getString(KEY_SECRET, null) ?: return null
        val ivBase64 = prefs.getString(KEY_IV, null) ?: return null

        val encryptedBytes = Base64.decode(encryptedBase64, Base64.NO_WRAP)
        val iv = Base64.decode(ivBase64, Base64.NO_WRAP)

        val encryptionKey = getOrCreateEncryptionKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.DECRYPT_MODE, encryptionKey, spec)

        return cipher.doFinal(encryptedBytes)
    }

    /**
     * Checks whether a secret key has been stored.
     */
    fun hasStoredSecret(): Boolean = prefs.contains(KEY_SECRET)

    /**
     * Deletes the stored secret key.
     */
    fun deleteSecret() {
        prefs.edit().clear().apply()
    }

    private fun getOrCreateEncryptionKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE)
        keyStore.load(null)

        if (keyStore.containsAlias(KEYSTORE_ALIAS)) {
            val entry = keyStore.getEntry(KEYSTORE_ALIAS, null) as KeyStore.SecretKeyEntry
            return entry.secretKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return keyGenerator.generateKey()
    }
}
