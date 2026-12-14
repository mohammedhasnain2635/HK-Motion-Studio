package com.example.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.AuthViewModel
import com.example.auth.PhoneOtpStep
import com.example.auth.SUPPORTED_COUNTRY_CODES
import com.example.ui.components.AnimatedHKLogoMark
import com.example.ui.components.AnimatedHKWordmark
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StudioBlueBright
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldBright
import com.example.ui.theme.StudioRoyalBlue

@Composable
fun WelcomeAuthScreen(
    authViewModel: AuthViewModel,
    currentLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onAuthenticated: () -> Unit,
    onSkipLocal: () -> Unit
) {
    val context = LocalContext.current
    val state by authViewModel.uiState.collectAsStateWithLifecycle()
    var showPhoneSheet by remember { mutableStateOf(false) }
    var showLegalDialog by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        authViewModel.trySilentAutoSignIn(context, onAuthenticated)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Image(
            painter = painterResource(id = R.drawable.hk_royal_welcome_1797219292050),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.75f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBlack.copy(alpha = 0.72f),
                            ObsidianBlack.copy(alpha = 0.45f),
                            ObsidianBlack.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Language Switcher Row (EN | हिं | اردو)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("en" to "EN", "hi" to "हिं", "ur" to "اردو").forEach { (code, label) ->
                            val selected = currentLanguage == code
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) StudioRoyalBlue else Color.Transparent,
                                modifier = Modifier
                                    .testTag("lang_chip_$code")
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onLanguageSelected(code) }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = StudioGoldBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.no_watermark_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Animated HK Motion Studio Emblem + Kinetic Gold/Blue/White Wordmark
            AnimatedHKLogoMark(size = 102.dp, ringWidth = 3.5.dp)

            Spacer(modifier = Modifier.height(14.dp))
            AnimatedHKWordmark(fontSize = 21.sp)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.welcome_title),
                style = MaterialTheme.typography.displaySmall,
                color = PureWhite,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.welcome_desc),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Error or status banner
            AnimatedVisibility(visible = state.errorMessage != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = StudioGoldContainerCompat,
                    border = BorderStroke(1.dp, StudioGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                ) {
                    Text(
                        text = state.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = StudioGoldBright,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Primary Auth Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = ObsidianElevated.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Continue with Phone Number (India +91 OTP)
                    Button(
                        onClick = { showPhoneSheet = !showPhoneSheet },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioRoyalBlue,
                            contentColor = PureWhite
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("continue_phone_button")
                    ) {
                        Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = StudioGoldBright)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.continue_with_phone),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    // Expandable Phone OTP Flow
                    AnimatedVisibility(visible = showPhoneSheet || state.phoneStep !is PhoneOtpStep.Idle) {
                        PhoneOtpPanel(
                            authViewModel = authViewModel,
                            onVerified = onAuthenticated
                        )
                    }

                    // Continue with Google (Credential Manager)
                    OutlinedButton(
                        onClick = {
                            authViewModel.onGoogleSignIn(context, linkToExisting = false, onSuccess = onAuthenticated)
                        },
                        enabled = !state.isGoogleLoading,
                        border = BorderStroke(1.dp, StudioGold.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianSurface,
                            contentColor = PureWhite
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("continue_google_button")
                    ) {
                        if (state.isGoogleLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = StudioGoldBright,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(R.string.signing_in))
                        } else {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = StudioGoldBright)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.continue_with_google),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }

                    // Skip & Edit Locally
                    TextButton(
                        onClick = { authViewModel.skipToLocalMode(onSkipLocal) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("skip_login_button")
                    ) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = null,
                            tint = StudioGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.skip_edit_locally),
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = StudioBlueBright,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.local_mode_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { showLegalDialog = "privacy" },
                    modifier = Modifier.testTag("privacy_policy_link")
                ) {
                    Text(stringResource(R.string.privacy_policy), color = StudioGoldBright)
                }
                Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(
                    onClick = { showLegalDialog = "terms" },
                    modifier = Modifier.testTag("terms_of_service_link")
                ) {
                    Text(stringResource(R.string.terms_of_service), color = StudioGoldBright)
                }
            }
        }
    }

    if (showLegalDialog != null) {
        LegalInfoDialog(
            type = showLegalDialog!!,
            onDismiss = { showLegalDialog = null }
        )
    }
}

@Composable
fun PhoneOtpPanel(
    authViewModel: AuthViewModel,
    linkOrUpdateExisting: Boolean = false,
    onVerified: () -> Unit
) {
    val context = LocalContext.current
    val state by authViewModel.uiState.collectAsStateWithLifecycle()
    var countryMenuOpen by remember { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        AnimatedContent(
            targetState = state.phoneStep is PhoneOtpStep.CodeSent || state.phoneStep is PhoneOtpStep.Verifying,
            label = "otp_step"
        ) { inOtpMode ->
            if (!inOtpMode) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            OutlinedButton(
                                onClick = { countryMenuOpen = true },
                                border = BorderStroke(1.dp, ObsidianBorder),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier
                                    .height(56.dp)
                                    .testTag("country_code_selector")
                            ) {
                                Text(
                                    text = "${state.selectedCountry.iso} ${state.selectedCountry.dialCode}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Icon(Icons.Filled.ArrowDropDown, contentDescription = stringResource(R.string.country_code))
                            }
                            DropdownMenu(
                                expanded = countryMenuOpen,
                                onDismissRequest = { countryMenuOpen = false }
                            ) {
                                SUPPORTED_COUNTRY_CODES.forEach { country ->
                                    DropdownMenuItem(
                                        text = { Text("${country.name} (${country.dialCode})") },
                                        onClick = {
                                            authViewModel.selectCountry(country)
                                            countryMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = state.phoneInput,
                            onValueChange = authViewModel::updatePhoneInput,
                            label = { Text(stringResource(R.string.phone_number_label)) },
                            placeholder = { Text(stringResource(R.string.phone_number_hint)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = StudioRoyalBlue,
                                unfocusedBorderColor = ObsidianBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("phone_number_input")
                        )
                    }

                    Button(
                        onClick = {
                            authViewModel.sendPhoneOtp(
                                context = context,
                                isResend = false,
                                linkOrUpdateExisting = linkOrUpdateExisting,
                                onSuccess = onVerified
                            )
                        },
                        enabled = state.phoneStep !is PhoneOtpStep.SendingCode,
                        colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("send_otp_button")
                    ) {
                        if (state.phoneStep is PhoneOtpStep.SendingCode) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = PureWhite, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.sending_otp))
                        } else {
                            Text(stringResource(R.string.send_otp))
                        }
                    }
                }
            } else {
                val codeSent = state.phoneStep as? PhoneOtpStep.CodeSent
                val isVerifying = state.phoneStep is PhoneOtpStep.Verifying
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.enter_otp_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (codeSent != null) {
                        Text(
                            text = stringResource(R.string.enter_otp_desc, codeSent.formattedPhone),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = state.otpInput,
                        onValueChange = authViewModel::updateOtpInput,
                        label = { Text(stringResource(R.string.otp_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = StudioRoyalBlue,
                            unfocusedBorderColor = ObsidianBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("otp_code_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { authViewModel.resetPhoneStep() }) {
                            Text(stringResource(R.string.change_number), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        val sec = codeSent?.secondsRemaining ?: 0
                        TextButton(
                            onClick = {
                                authViewModel.sendPhoneOtp(
                                    context = context,
                                    isResend = true,
                                    linkOrUpdateExisting = linkOrUpdateExisting,
                                    onSuccess = onVerified
                                )
                            },
                            enabled = sec == 0 && !isVerifying,
                            modifier = Modifier.testTag("resend_otp_button")
                        ) {
                            Text(
                                text = if (sec > 0) stringResource(R.string.resend_in_seconds, sec)
                                else stringResource(R.string.resend_otp),
                                color = if (sec == 0) StudioGoldBright else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = {
                            authViewModel.verifyEnteredOtp(
                                linkOrUpdateExisting = linkOrUpdateExisting,
                                onSuccess = onVerified
                            )
                        },
                        enabled = !isVerifying && state.otpInput.length == 6,
                        colors = ButtonDefaults.buttonColors(containerColor = StudioRoyalBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("verify_otp_button")
                    ) {
                        if (isVerifying) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = PureWhite, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = StudioGoldBright)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.verify_otp))
                        }
                    }
                }
            }
        }
    }
}

private val StudioGoldContainerCompat = Color(0xFF3A2D0C)

@Composable
fun LegalInfoDialog(type: String, onDismiss: () -> Unit) {
    val isPrivacy = type == "privacy"
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Text(
                text = if (isPrivacy) stringResource(R.string.privacy_policy) else stringResource(R.string.terms_of_service),
                style = MaterialTheme.typography.titleLarge,
                color = StudioGoldBright
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isPrivacy) {
                    Text(
                        "• Local-First Media Privacy: HK Motion Studio processes and exports your videos locally on-device using Android Media3. Your personal videos, photos, and audio clips are never uploaded to any server without your explicit action.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "• Authentication & Tokens: Google OAuth and SMS OTP are handled securely via Jetpack Credential Manager and Firebase Authentication. OTP codes and tokens are never stored in plain text.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "• Cloud Metadata Backups: When signed in, only project timelines and profile metadata you choose to back up are stored in your private user-isolated Firestore path (/users/{uid}).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Text(
                        "• Ownership & Licensing: All exports created in HK Motion Studio belong 100% to you with no forced watermark and no mandatory paid subscription.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "• Honest Cloud Quotas: Local editing and MP4 export are unlimited and free. Cloud profile sync and timeline backup rely on Firebase quotas; future raw video cloud storage in Phase 4 will disclose metered hosting costs transparently.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close), color = StudioGoldBright)
            }
        }
    )
}
