package com.xebia.otpgenerator.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.xebia.otpgenerator.databinding.ActivityMainBinding

/**
 * Main activity displaying the generated OTP with a countdown timer.
 * The OTP auto-refreshes when the time period expires.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: OtpViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this)[OtpViewModel::class.java]

        setupObservers()
        setupClickListeners()
    }

    private fun setupObservers() {
        viewModel.otpResult.observe(this) { otpResult ->
            binding.tvOtpCode.text = formatOtpCode(otpResult.code)
        }

        viewModel.remainingSeconds.observe(this) { remaining ->
            binding.tvCountdown.text = getString(
                com.xebia.otpgenerator.R.string.expires_in_format,
                remaining
            )
            binding.progressCountdown.progress = remaining
        }

        viewModel.isExpired.observe(this) { isExpired ->
            if (isExpired) {
                binding.tvStatus.text = getString(com.xebia.otpgenerator.R.string.status_expired)
                binding.tvStatus.setTextColor(getColor(com.xebia.otpgenerator.R.color.expired_red))
            } else {
                binding.tvStatus.text = getString(com.xebia.otpgenerator.R.string.status_valid)
                binding.tvStatus.setTextColor(getColor(com.xebia.otpgenerator.R.color.valid_green))
            }
        }
    }

    private fun setupClickListeners() {
        binding.btnRefresh.setOnClickListener {
            viewModel.resetSecret()
        }
    }

    private fun formatOtpCode(code: String): String {
        return if (code.length == 6) {
            "${code.substring(0, 3)} ${code.substring(3)}"
        } else {
            code
        }
    }
}
