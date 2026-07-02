# OTP Generator - Android App

## Overview
A secure Time-based One-Time Password (TOTP) generator app for Android, implementing RFC 6238. Generates 6-digit OTPs that automatically expire after a 30-second time window, providing multi-factor authentication capability.

## Features
- **TOTP Generation**: Implements RFC 6238 compliant time-based OTP generation
- **Auto-Expiration**: OTPs become invalid when the 30-second time period expires
- **Secure Key Storage**: Secret keys are encrypted using Android Keystore (AES-256-GCM)
- **Countdown Timer**: Visual countdown showing remaining validity time
- **Auto-Refresh**: Automatically generates new OTP when current one expires

## Architecture
```
com.xebia.otpgenerator/
├── model/
│   └── OtpResult.kt          # OTP data model with expiration logic
├── service/
│   ├── TotpGenerator.kt      # Core TOTP algorithm (RFC 6238)
│   ├── TimeProvider.kt       # Time abstraction for testability
│   └── SecretKeyManager.kt   # Secure key storage via Android Keystore
├── ui/
│   ├── MainActivity.kt       # Main OTP display activity
│   └── OtpViewModel.kt       # ViewModel with lifecycle-aware OTP management
└── util/
    └── Base32Util.kt         # Base32 encoding/decoding for secret keys
```

## Acceptance Criteria Verification
> Given the OTP is generated, When the time period expires, Then the OTP should become invalid.

This is implemented and verified through:
1. `TotpGenerator.generateOtp()` creates an OTP tied to a specific 30-second time window
2. `OtpResult.isExpired()` returns `true` once the time window boundary is crossed
3. `TotpGenerator.validateOtp()` rejects codes from expired time windows
4. Unit tests in `OtpExpirationTest.kt` explicitly validate this acceptance criteria

## Building
```bash
cd android-otp-app
./gradlew assembleDebug
```

## Testing
```bash
cd android-otp-app
./gradlew test
```

## Dependencies
- AndroidX Core KTX 1.12.0
- Material Components 1.11.0
- AndroidX Lifecycle (ViewModel + LiveData) 2.7.0
- Apache Commons Codec 1.16.0 (Base32)
- JUnit 4.13.2 (testing)
- Mockito 5.8.0 (testing)

## Integration
This app integrates with the Multi-factor Authentication Service (EP-002) for backend OTP validation. The TOTP algorithm uses shared secrets that are also known to the backend validation service.

## Security Considerations
- Secret keys are stored encrypted using Android Keystore
- No secrets are logged or exposed in UI beyond the generated OTP code
- ProGuard rules protect crypto and service classes in release builds
- App backup is disabled to prevent secret key extraction
