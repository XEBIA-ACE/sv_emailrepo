package com.xebia.otpgenerator.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.xebia.otpgenerator.model.OtpResult
import com.xebia.otpgenerator.service.SecretKeyManager
import com.xebia.otpgenerator.service.TotpGenerator
import java.util.Timer
import java.util.TimerTask

/**
 * ViewModel managing OTP generation lifecycle and countdown timer.
 */
class OtpViewModel(application: Application) : AndroidViewModel(application) {

    private val totpGenerator = TotpGenerator()
    private val secretKeyManager = SecretKeyManager(application.applicationContext)

    private val _otpResult = MutableLiveData<OtpResult>()
    val otpResult: LiveData<OtpResult> = _otpResult

    private val _remainingSeconds = MutableLiveData<Int>()
    val remainingSeconds: LiveData<Int> = _remainingSeconds

    private val _isExpired = MutableLiveData<Boolean>()
    val isExpired: LiveData<Boolean> = _isExpired

    private var timer: Timer? = null
    private var currentSecretKey: ByteArray? = null

    init {
        initializeSecret()
        startOtpGeneration()
    }

    private fun initializeSecret() {
        currentSecretKey = if (secretKeyManager.hasStoredSecret()) {
            secretKeyManager.retrieveSecret()
        } else {
            secretKeyManager.generateAndStoreSecret()
        }
    }

    /**
     * Starts periodic OTP generation and countdown.
     */
    fun startOtpGeneration() {
        stopTimer()
        generateNewOtp()
        startCountdownTimer()
    }

    /**
     * Generates a fresh OTP using the current secret key.
     */
    fun generateNewOtp() {
        val secret = currentSecretKey ?: return
        val result = totpGenerator.generateOtp(secret)
        _otpResult.postValue(result)
        _isExpired.postValue(false)
        _remainingSeconds.postValue(result.remainingSeconds())
    }

    /**
     * Resets the secret key and generates a new OTP.
     */
    fun resetSecret() {
        currentSecretKey = secretKeyManager.generateAndStoreSecret()
        generateNewOtp()
    }

    private fun startCountdownTimer() {
        timer = Timer().apply {
            scheduleAtFixedRate(object : TimerTask() {
                override fun run() {
                    val remaining = totpGenerator.getRemainingSeconds()
                    _remainingSeconds.postValue(remaining)

                    if (remaining <= 0) {
                        _isExpired.postValue(true)
                        generateNewOtp()
                    }

                    val currentOtp = _otpResult.value
                    if (currentOtp != null && currentOtp.isExpired()) {
                        _isExpired.postValue(true)
                        generateNewOtp()
                    }
                }
            }, 0L, 1000L)
        }
    }

    private fun stopTimer() {
        timer?.cancel()
        timer = null
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
    }
}
