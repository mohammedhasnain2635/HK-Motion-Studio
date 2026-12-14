package com.example.auth

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesRepository
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val prefsRepository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null

    fun selectCountry(country: CountryDialCode) {
        _uiState.value = _uiState.value.copy(selectedCountry = country, errorMessage = null)
    }

    fun updatePhoneInput(input: String) {
        val digitsOnly = input.filter { it.isDigit() }.take(_uiState.value.selectedCountry.maxDigits)
        _uiState.value = _uiState.value.copy(phoneInput = digitsOnly, errorMessage = null)
    }

    fun updateOtpInput(input: String) {
        val digitsOnly = input.filter { it.isDigit() }.take(6)
        _uiState.value = _uiState.value.copy(otpInput = digitsOnly, errorMessage = null)
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, statusMessage = null)
    }

    fun resetPhoneStep() {
        countdownJob?.cancel()
        _uiState.value = _uiState.value.copy(
            phoneStep = PhoneOtpStep.Idle,
            otpInput = "",
            errorMessage = null
        )
    }

    fun trySilentAutoSignIn(context: Context, onComplete: () -> Unit) {
        viewModelScope.launch {
            val signedIn = authRepository.attemptAutoSignIn(context)
            if (signedIn) {
                prefsRepository.setLocalGuestMode(false)
                onComplete()
            }
        }
    }

    fun onGoogleSignIn(
        context: Context,
        linkToExisting: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isGoogleLoading) return
        _uiState.value = _uiState.value.copy(isGoogleLoading = true, errorMessage = null, statusMessage = null)

        viewModelScope.launch {
            val lang = prefsRepository.preferencesFlow.first().languageCode
            val result = authRepository.signInWithGoogle(context, lang, linkToExisting)
            result.onSuccess {
                prefsRepository.setLocalGuestMode(false)
                _uiState.value = _uiState.value.copy(
                    isGoogleLoading = false,
                    statusMessage = if (linkToExisting) "Google account linked successfully" else null
                )
                onSuccess()
            }.onFailure { err ->
                if (err is GetCredentialCancellationException) {
                    _uiState.value = _uiState.value.copy(isGoogleLoading = false)
                } else {
                    _uiState.value = _uiState.value.copy(
                        isGoogleLoading = false,
                        errorMessage = err.localizedMessage ?: "Google Sign-In failed"
                    )
                }
            }
        }
    }

    fun sendPhoneOtp(
        context: Context,
        isResend: Boolean = false,
        linkOrUpdateExisting: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        val state = _uiState.value
        val country = state.selectedCountry
        val digits = state.phoneInput.trim()

        if (digits.length < country.minDigits || digits.length > country.maxDigits) {
            _uiState.value = state.copy(
                errorMessage = "Enter a valid ${country.minDigits}-digit ${country.name} mobile number."
            )
            return
        }
        if (country.dialCode == "+91" && digits.firstOrNull() !in listOf('6', '7', '8', '9')) {
            _uiState.value = state.copy(
                errorMessage = "Indian mobile numbers must start with 6, 7, 8, or 9."
            )
            return
        }

        val activity = context.findActivity()
        if (activity == null) {
            _uiState.value = state.copy(errorMessage = "Activity context unavailable for SMS verification.")
            return
        }

        val formattedE164 = "${country.dialCode}$digits"
        _uiState.value = state.copy(phoneStep = PhoneOtpStep.SendingCode, errorMessage = null, statusMessage = null)

        authRepository.startPhoneVerification(
            activity = activity,
            e164Phone = formattedE164,
            isResend = isResend,
            onCodeSent = { verificationId ->
                startCountdown(formattedE164, verificationId)
            },
            onAutoVerified = { credential ->
                completePhoneCredential(credential, linkOrUpdateExisting, onSuccess)
            },
            onFailed = { message ->
                countdownJob?.cancel()
                _uiState.value = _uiState.value.copy(
                    phoneStep = PhoneOtpStep.Idle,
                    errorMessage = message
                )
            }
        )
    }

    fun verifyEnteredOtp(linkOrUpdateExisting: Boolean = false, onSuccess: () -> Unit = {}) {
        val step = _uiState.value.phoneStep
        if (step !is PhoneOtpStep.CodeSent) return
        val otp = _uiState.value.otpInput.trim()
        if (otp.length != 6) {
            _uiState.value = _uiState.value.copy(errorMessage = "Enter the 6-digit SMS OTP code.")
            return
        }
        val credential = PhoneAuthProvider.getCredential(step.verificationId, otp)
        completePhoneCredential(credential, linkOrUpdateExisting, onSuccess)
    }

    private fun completePhoneCredential(
        credential: PhoneAuthCredential,
        linkOrUpdateExisting: Boolean,
        onSuccess: () -> Unit
    ) {
        _uiState.value = _uiState.value.copy(phoneStep = PhoneOtpStep.Verifying, errorMessage = null)
        viewModelScope.launch {
            val lang = prefsRepository.preferencesFlow.first().languageCode
            val result = authRepository.verifyPhoneOtpCredential(credential, lang, linkOrUpdateExisting)
            result.onSuccess {
                countdownJob?.cancel()
                prefsRepository.setLocalGuestMode(false)
                _uiState.value = _uiState.value.copy(
                    phoneStep = PhoneOtpStep.Idle,
                    otpInput = "",
                    statusMessage = if (linkOrUpdateExisting) "Phone number updated & verified" else null
                )
                onSuccess()
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    phoneStep = PhoneOtpStep.Idle,
                    errorMessage = err.localizedMessage ?: "OTP verification failed"
                )
            }
        }
    }

    private fun startCountdown(formattedPhone: String, verificationId: String) {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (sec in 60 downTo 0) {
                val currentStep = _uiState.value.phoneStep
                if (currentStep is PhoneOtpStep.Verifying) break
                _uiState.value = _uiState.value.copy(
                    phoneStep = PhoneOtpStep.CodeSent(formattedPhone, verificationId, sec)
                )
                if (sec > 0) delay(1000L)
            }
        }
    }

    fun skipToLocalMode(onSkipped: () -> Unit) {
        viewModelScope.launch {
            prefsRepository.setLocalGuestMode(true)
            onSkipped()
        }
    }
}
