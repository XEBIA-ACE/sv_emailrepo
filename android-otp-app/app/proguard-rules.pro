# OTP Generator ProGuard Rules

# Keep TOTP service classes
-keep class com.xebia.otpgenerator.service.** { *; }
-keep class com.xebia.otpgenerator.model.** { *; }

# Keep javax.crypto classes
-keep class javax.crypto.** { *; }
-keep class javax.crypto.spec.** { *; }
