package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

data class CountryDialCode(
    val iso: String,
    val name: String,
    val dialCode: String,
    val minDigits: Int,
    val maxDigits: Int
)

val SUPPORTED_COUNTRY_CODES = listOf(
    CountryDialCode("IN", "India", "+91", 10, 10),
    CountryDialCode("AE", "UAE", "+971", 9, 9),
    CountryDialCode("SA", "Saudi Arabia", "+966", 9, 9),
    CountryDialCode("US", "United States", "+1", 10, 10),
    CountryDialCode("GB", "United Kingdom", "+44", 10, 10),
    CountryDialCode("SG", "Singapore", "+65", 8, 8),
    CountryDialCode("BD", "Bangladesh", "+880", 10, 10),
    CountryDialCode("PK", "Pakistan", "+92", 10, 10)
)

sealed interface PhoneOtpStep {
    data object Idle : PhoneOtpStep
    data object SendingCode : PhoneOtpStep
    data class CodeSent(
        val formattedPhone: String,
        val verificationId: String,
        val secondsRemaining: Int
    ) : PhoneOtpStep
    data object Verifying : PhoneOtpStep
}

data class AuthUiState(
    val isGoogleLoading: Boolean = false,
    val phoneStep: PhoneOtpStep = PhoneOtpStep.Idle,
    val selectedCountry: CountryDialCode = SUPPORTED_COUNTRY_CODES.first(),
    val phoneInput: String = "",
    val otpInput: String = "",
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
